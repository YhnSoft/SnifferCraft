package cn.yhnsoft.separator;

import cn.yhnsoft.SnifferMilk;
import cn.yhnsoft.sniffer.SnifferProducts;
import cn.yhnsoft.sniffer.SnifferStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public final class MilkSeparatorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int TANK_CAPACITY = 8_000;
    static final int ENERGY_CAPACITY = 32_000;
    static final int ENERGY_PER_TICK = 16;
    static final int PROCESS_TICKS = 100;
    private static final int BUCKET_VOLUME = 1_000;

    private int processTicks;
    private final SeparatorEnergy energy = new SeparatorEnergy();
    private LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(() -> energy);
    private final ItemStackHandler items = new ItemStackHandler(5) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case 0 -> isCompoundBucket(stack);
                case 3 -> stack.is(Items.BUCKET);
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final FluidTank inputTank = new FluidTank(TANK_CAPACITY, MilkSeparatorBlockEntity::isSnifferMilk) {
        @Override protected void onContentsChanged() { setChanged(); }
    };
    private final FluidTank outputTank = new FluidTank(TANK_CAPACITY, MilkSeparatorBlockEntity::isSnifferMilk) {
        @Override protected void onContentsChanged() { setChanged(); }
    };
    private ResourceLocation product = SnifferStats.DEFAULT_PRODUCT;
    private LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> items);

    private final IFluidHandler fluidHandler = new IFluidHandler() {
        @Override public int getTanks() { return 2; }
        @Override public FluidStack getFluidInTank(int tank) {
            return tank == 0 ? inputTank.getFluid() : tank == 1 ? outputTank.getFluid() : FluidStack.EMPTY;
        }
        @Override public int getTankCapacity(int tank) { return tank == 0 || tank == 1 ? TANK_CAPACITY : 0; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 && isSnifferMilk(stack) && isCompound(SnifferMilk.getProduct(stack));
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (!isSnifferMilk(resource)) return 0;
            return fillInput(SnifferMilk.getProduct(resource), resource.getAmount(), action);
        }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) {
            return outputTank.drain(resource, action);
        }
        @Override public FluidStack drain(int maxDrain, FluidAction action) {
            return outputTank.drain(maxDrain, action);
        }
    };
    private LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(() -> fluidHandler);

    MilkSeparatorBlockEntity(BlockPos pos, BlockState state) {
        super(MilkSeparator.BLOCK_ENTITY.get(), pos, state);
    }

    private static boolean isSnifferMilk(FluidStack stack) {
        return !stack.isEmpty() && stack.getFluid() == SnifferMilk.FLUID.get();
    }

    static boolean isCompoundBucket(ItemStack stack) {
        return stack.is(SnifferMilk.BUCKET.get()) && isCompound(SnifferMilk.getProduct(stack));
    }

    private static boolean isCompound(ResourceLocation product) {
        return !SnifferStats.DEFAULT_PRODUCT.equals(product);
    }

    private int fillInput(ResourceLocation incoming, int amount, IFluidHandler.FluidAction action) {
        if (!isCompound(incoming) || (!inputTank.isEmpty() && !incoming.equals(product))) return 0;
        int filled = inputTank.fill(SnifferMilk.createFluid(incoming, amount), action);
        if (filled > 0 && action.execute()) product = incoming;
        return filled;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, MilkSeparatorBlockEntity machine) {
        if (level.isClientSide) return;
        machine.acceptFilledBuckets();
        machine.processBucket();
        machine.fillMilkBuckets();
    }

    private void acceptFilledBuckets() {
        ItemStack input = items.getStackInSlot(0);
        if (!isCompoundBucket(input)) return;
        ResourceLocation incoming = SnifferMilk.getProduct(input);
        ItemStack emptyBucket = new ItemStack(Items.BUCKET);
        if (!canOutput(1, emptyBucket)) return;
        if (fillInput(incoming, BUCKET_VOLUME, IFluidHandler.FluidAction.SIMULATE) < BUCKET_VOLUME) return;
        fillInput(incoming, BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE);
        input.shrink(1);
        putOutput(1, emptyBucket);
        setChanged();
    }

    private void processBucket() {
        if (inputTank.getFluidAmount() < BUCKET_VOLUME
                || energy.getEnergyStored() < ENERGY_PER_TICK
                || outputTank.getFluidAmount() + BUCKET_VOLUME > TANK_CAPACITY) return;
        ItemStack solid = new ItemStack(SnifferProducts.separationItem(product));
        if (!solid.isEmpty() && !canOutput(2, solid)) return;

        energy.spendTick();
        processTicks++;
        setChanged();
        if (processTicks < PROCESS_TICKS) return;

        processTicks = 0;
        inputTank.drain(BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE);
        outputTank.fill(new FluidStack(SnifferMilk.FLUID.get(), BUCKET_VOLUME), IFluidHandler.FluidAction.EXECUTE);
        if (!solid.isEmpty()) putOutput(2, solid);
        if (inputTank.isEmpty()) product = SnifferStats.DEFAULT_PRODUCT;
        setChanged();
    }

    private void fillMilkBuckets() {
        ItemStack empty = items.getStackInSlot(3);
        if (empty.isEmpty() || !empty.is(Items.BUCKET)
                || outputTank.getFluidAmount() < BUCKET_VOLUME
                || !canOutput(4, SnifferMilk.BUCKET.get().getDefaultInstance())) return;
        outputTank.drain(BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE);
        empty.shrink(1);
        putOutput(4, SnifferMilk.BUCKET.get().getDefaultInstance());
        setChanged();
    }

    private boolean canOutput(int slot, ItemStack stack) {
        ItemStack current = items.getStackInSlot(slot);
        return current.isEmpty() || ItemStack.isSameItemSameTags(current, stack)
                && current.getCount() + stack.getCount() <= Math.min(items.getSlotLimit(slot), stack.getMaxStackSize());
    }

    private void putOutput(int slot, ItemStack stack) {
        ItemStack current = items.getStackInSlot(slot);
        if (current.isEmpty()) items.setStackInSlot(slot, stack.copy());
        else {
            current.grow(stack.getCount());
            items.setStackInSlot(slot, current);
        }
    }

    public ItemStackHandler getItems() { return items; }
    public int getInputAmount() { return inputTank.getFluidAmount(); }
    ResourceLocation getInputProduct() { return product; }
    public int getOutputAmount() { return outputTank.getFluidAmount(); }
    int getEnergyStored() { return energy.getEnergyStored(); }
    int getProcessTicks() { return processTicks; }

    @Override public Component getDisplayName() { return MilkSeparator.BLOCK.get().getName(); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MilkSeparatorMenu(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.put("InputTank", inputTank.writeToNBT(new CompoundTag()));
        tag.put("OutputTank", outputTank.writeToNBT(new CompoundTag()));
        tag.putString("Product", product.toString());
        tag.putInt("Energy", getEnergyStored());
        tag.putInt("ProcessTicks", processTicks);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        inputTank.readFromNBT(tag.getCompound("InputTank"));
        outputTank.readFromNBT(tag.getCompound("OutputTank"));
        ResourceLocation saved = ResourceLocation.tryParse(tag.getString("Product"));
        product = inputTank.isEmpty() ? SnifferStats.DEFAULT_PRODUCT : SnifferProducts.normalize(saved);
        if (!inputTank.isEmpty()) {
            inputTank.setFluid(SnifferMilk.createFluid(product, inputTank.getFluidAmount()));
        }
        energy.loadEnergy(tag.getInt("Energy"));
        processTicks = inputTank.getFluidAmount() < BUCKET_VOLUME
                ? 0 : Mth.clamp(tag.getInt("ProcessTicks"), 0, PROCESS_TICKS - 1);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!isRemoved() && capability == ForgeCapabilities.ENERGY) return energyCapability.cast();
        if (!isRemoved() && capability == ForgeCapabilities.ITEM_HANDLER) return itemCapability.cast();
        if (!isRemoved() && capability == ForgeCapabilities.FLUID_HANDLER) return fluidCapability.cast();
        return super.getCapability(capability, side);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        itemCapability.invalidate();
        fluidCapability.invalidate();
        energyCapability.invalidate();
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        itemCapability = LazyOptional.of(() -> items);
        fluidCapability = LazyOptional.of(() -> fluidHandler);
        energyCapability = LazyOptional.of(() -> energy);
    }

    private final class SeparatorEnergy extends EnergyStorage {
        SeparatorEnergy() {
            super(ENERGY_CAPACITY, ENERGY_CAPACITY, 0);
        }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int received = super.receiveEnergy(Math.max(0, amount), simulate);
            if (received > 0 && !simulate) setChanged();
            return received;
        }

        void spendTick() {
            energy -= ENERGY_PER_TICK;
        }

        void loadEnergy(int stored) {
            energy = Mth.clamp(stored, 0, ENERGY_CAPACITY);
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }
}
