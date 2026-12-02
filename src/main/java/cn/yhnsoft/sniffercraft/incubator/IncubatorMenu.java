package cn.yhnsoft.sniffercraft.incubator;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

public final class IncubatorMenu extends AbstractContainerMenu {
    static final int WIDTH = 176;
    static final int HEIGHT = 184;
    static final int SLOT_STEP = 18;
    static final int PLAYER_X = 8;
    static final int PLAYER_Y = 103;
    static final int HOTBAR_Y = 161;
    private static final int PLAYER_COLUMNS = 9;
    private static final int UPGRADE_X = PLAYER_X + (PLAYER_COLUMNS - SnifferIncubator.UPGRADE_SLOTS) / 2 * SLOT_STEP;
    private static final int UPGRADE_Y = 64;

    private static final int PLAYER_START = SnifferIncubator.UPGRADE_SLOTS;
    private static final int HOTBAR_START = PLAYER_START + 3 * PLAYER_COLUMNS;
    private static final int END = HOTBAR_START + PLAYER_COLUMNS;

    @Nullable
    private final IncubatorBlockEntity machine;
    private final DataSlot energy;

    IncubatorMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, null);
    }

    IncubatorMenu(int containerId, Inventory inventory, @Nullable IncubatorBlockEntity machine) {
        super(SnifferIncubator.MENU.get(), containerId);
        this.machine = machine;
        ItemStackHandler upgrades = machine == null ? IncubatorBlockEntity.createUpgradeHandler(() -> {}) : machine.getUpgrades();
        for (int index = 0; index < SnifferIncubator.UPGRADE_SLOTS; ++index) {
            addSlot(new SlotItemHandler(upgrades, index, UPGRADE_X + index * SLOT_STEP, UPGRADE_Y));
        }
        for (int row = 0; row < 3; ++row) {
            for (int column = 0; column < PLAYER_COLUMNS; ++column) {
                addSlot(new Slot(inventory, column + (row + 1) * PLAYER_COLUMNS,
                        PLAYER_X + column * SLOT_STEP, PLAYER_Y + row * SLOT_STEP));
            }
        }
        for (int column = 0; column < PLAYER_COLUMNS; ++column) {
            addSlot(new Slot(inventory, column, PLAYER_X + column * SLOT_STEP, HOTBAR_Y));
        }

        // Container data packets use a signed short; the 32,000 FE capacity fits in one slot.
        energy = machine == null ? DataSlot.standalone() : new DataSlot() {
            @Override
            public int get() {
                return machine.getEnergyStored();
            }

            @Override
            public void set(int value) {}
        };
        addDataSlot(energy);
    }

    public int getEnergyStored() {
        return energy.get();
    }

    @Override
    public boolean stillValid(Player player) {
        if (machine == null) {
            return true;
        }
        var pos = machine.getBlockPos();
        return player.level().getBlockEntity(pos) == machine
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.is(SnifferIncubator.UPGRADES)) {
            if (!moveItemStackTo(stack, 0, PLAYER_START, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index < HOTBAR_START) {
            if (!moveItemStackTo(stack, HOTBAR_START, END, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }
}
