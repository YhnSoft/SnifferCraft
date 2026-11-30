package cn.yhnsoft.incubator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.ticks.LevelChunkTicks;
import net.minecraft.world.ticks.ScheduledTick;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public final class IncubatorBlockEntity extends BlockEntity implements MenuProvider {
    /** Far above the buffer size, so the machine never throttles what a cable is willing to push. */
    private static final int MAX_RECEIVE = 32_768;
    private static final int LEGACY_FOURTH_SLOT = 3;

    private final ItemStackHandler upgrades = createUpgradeHandler(this::setChanged);
    private ItemStack legacyUpgrade = ItemStack.EMPTY;
    private final IncubatorEnergy energy = new IncubatorEnergy();
    private LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energy);

    IncubatorBlockEntity(BlockPos pos, BlockState state) {
        super(SnifferIncubator.BLOCK_ENTITY.get(), pos, state);
    }

    static ItemStackHandler createUpgradeHandler(Runnable onChange) {
        return new ItemStackHandler(SnifferIncubator.UPGRADE_SLOTS) {
            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return stack.is(SnifferIncubator.UPGRADES);
            }

            @Override
            protected void onContentsChanged(int slot) {
                onChange.run();
            }
        };
    }

    static void tick(Level level, BlockPos pos, BlockState state, IncubatorBlockEntity incubator) {
        if (level instanceof ServerLevel server) {
            incubator.dropLegacyUpgrade(server, pos);
            if (incubator.energy.getEnergyStored() > 0) {
                // Advance and charge once per game tick. Batching this every N ticks made the buffer
                // visibly drop and refill in cycles, because the drain was bursty while cables feed
                // continuously. Spreading it keeps the gauge flat whenever the supply keeps up.
                incubator.accelerateEgg(server, pos.above());
            }
        }
    }

    /**
     * Cards installed in the upgrade slots. Each one doubles the speed and multiplies the draw by 4,
     * so a fully upgraded incubator hatches four times sooner for eight times the energy.
     */
    public int cardCount() {
        int cards = 0;
        for (int slot = 0; slot < upgrades.getSlots(); ++slot) {
            if (upgrades.getStackInSlot(slot).is(SnifferIncubator.SPEED_CARD.get())) {
                ++cards;
            }
        }
        return cards;
    }

    public static int speedMultiplier(int cards) {
        return SnifferIncubator.BASE_SPEED_MULTIPLIER << Math.min(cards, SnifferIncubator.UPGRADE_SLOTS);
    }

    public static int powerPerTick(int cards) {
        int power = SnifferIncubator.BASE_POWER_PER_TICK;
        for (int card = 0; card < Math.min(cards, SnifferIncubator.UPGRADE_SLOTS); ++card) {
            power = power * SnifferIncubator.POWER_PER_CARD_NUMERATOR
                    / SnifferIncubator.POWER_PER_CARD_DENOMINATOR;
        }
        return power;
    }

    private void accelerateEgg(ServerLevel level, BlockPos eggPos) {
        if (!level.getBlockState(eggPos).is(Blocks.SNIFFER_EGG)
                || !(level.getChunkAt(eggPos).getBlockTicks() instanceof LevelChunkTicks<Block> ticks)) {
            return;
        }

        if (!ticks.hasScheduledTick(eggPos, Blocks.SNIFFER_EGG)) {
            return;
        }
        ScheduledTick<Block> pending = ticks.getAll()
                .filter(tick -> tick.type() == Blocks.SNIFFER_EGG && tick.pos().equals(eggPos))
                .findFirst().orElse(null);
        if (pending == null) {
            return;
        }

        int cards = cardCount();
        int speed = speedMultiplier(cards);
        // Vanilla already advances one countdown tick per game tick, so only the surplus is removed.
        int removalPerTick = speed - 1;
        int power = powerPerTick(cards);
        long earliest = level.getGameTime() + 1;
        int affordable = (int) Math.min(removalPerTick,
                (long) energy.getEnergyStored() * removalPerTick / power);
        int savedTicks = (int) Math.min(affordable, pending.triggerTick() - earliest);
        if (savedTicks <= 0) {
            return;
        }

        // Move the existing tick instead of hatching manually or leaving a second tick queued.
        // Vanilla still owns the crack stages, sounds and eventual baby sniffer spawn.
        ticks.removeIf(pending::equals);
        level.getBlockTicks().schedule(new ScheduledTick<>(pending.type(), pending.pos(),
                pending.triggerTick() - savedTicks, pending.priority(), pending.subTickOrder()));
        // Charge by elapsed game ticks, so the FE cost tracks FE/t no matter how many cards are used.
        energy.spend(savedTicks * power / removalPerTick);
    }

    public ItemStackHandler getUpgrades() {
        return upgrades;
    }

    public int getEnergyStored() {
        return energy.getEnergyStored();
    }

    private void dropLegacyUpgrade(Level level, BlockPos pos) {
        if (!legacyUpgrade.isEmpty()) {
            ItemStack stack = legacyUpgrade;
            legacyUpgrade = ItemStack.EMPTY;
            Containers.dropItemStack(level, pos.getX(), pos.getY() + 1, pos.getZ(), stack);
            setChanged();
        }
    }

    void dropUpgrades(Level level, BlockPos pos) {
        dropLegacyUpgrade(level, pos);
        for (int slot = 0; slot < upgrades.getSlots(); ++slot) {
            ItemStack stack = upgrades.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                upgrades.setStackInSlot(slot, ItemStack.EMPTY);
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return SnifferIncubator.BLOCK.get().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new IncubatorMenu(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Energy", energy.getEnergyStored());
        tag.put("Upgrades", upgrades.serializeNBT());
        if (legacyUpgrade.isEmpty()) {
            tag.remove("LegacyUpgrade");
        } else {
            tag.put("LegacyUpgrade", legacyUpgrade.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        energy.loadEnergy(tag.getInt("Energy"));
        legacyUpgrade = tag.contains("LegacyUpgrade", Tag.TAG_COMPOUND)
                ? ItemStack.of(tag.getCompound("LegacyUpgrade")) : ItemStack.EMPTY;
        CompoundTag savedUpgrades = tag.getCompound("Upgrades");
        if (legacyUpgrade.isEmpty() && savedUpgrades.getInt("Size") > LEGACY_FOURTH_SLOT) {
            var items = savedUpgrades.getList("Items", Tag.TAG_COMPOUND);
            for (int index = 0; index < items.size(); ++index) {
                CompoundTag item = items.getCompound(index);
                if (item.getInt("Slot") == LEGACY_FOURTH_SLOT) {
                    legacyUpgrade = ItemStack.of(item);
                    break;
                }
            }
        }
        // Forge restores the saved handler size, so normalize old saves before loading.
        CompoundTag normalized = savedUpgrades.copy();
        normalized.putInt("Size", SnifferIncubator.UPGRADE_SLOTS);
        upgrades.deserializeNBT(normalized);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ENERGY && !isRemoved()) {
            return energyCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCapability.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        energyCapability = LazyOptional.of(() -> energy);
    }

    private final class IncubatorEnergy extends EnergyStorage {
        IncubatorEnergy() {
            super(SnifferIncubator.ENERGY_CAPACITY, MAX_RECEIVE, 0);
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int received = super.receiveEnergy(Math.max(0, amount), simulate);
            if (received > 0 && !simulate) {
                setChanged();
            }
            return received;
        }

        void spend(int amount) {
            energy -= amount;
            setChanged();
        }

        void loadEnergy(int value) {
            energy = Mth.clamp(value, 0, getMaxEnergyStored());
        }
    }
}
