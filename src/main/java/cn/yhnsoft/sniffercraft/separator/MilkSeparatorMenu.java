package cn.yhnsoft.sniffercraft.separator;

import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import java.util.function.IntSupplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

public final class MilkSeparatorMenu extends AbstractContainerMenu {
    public static final int WIDTH = 176;
    public static final int HEIGHT = 184;
    static final int PLAYER_X = 8;
    static final int PLAYER_Y = 103;
    static final int HOTBAR_Y = 161;
    static final int[][] MACHINE_POSITIONS = {
            {28, 32}, {28, 64}, {80, 63}, {147, 32}, {147, 64}
    };
    private static final int MACHINE_SLOTS = 5;
    private static final int PLAYER_START = MACHINE_SLOTS;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int END = HOTBAR_START + 9;
    @Nullable private final MilkSeparatorBlockEntity machine;
    private final DataSlot inputAmount;
    private final DataSlot outputAmount;
    private final DataSlot energy;
    private final DataSlot processTicks;
    private final DataSlot processDuration;
    private final DataSlot inputProductLow;
    private final DataSlot inputProductHigh;
    private final DataSlot outputProductLow;
    private final DataSlot outputProductHigh;

    MilkSeparatorMenu(int id, Inventory inventory) { this(id, inventory, null); }

    MilkSeparatorMenu(int id, Inventory inventory, @Nullable MilkSeparatorBlockEntity machine) {
        super(MilkSeparator.MENU.get(), id);
        this.machine = machine;
        ItemStackHandler handler = machine == null ? new ItemStackHandler(5) : machine.getItems();
        addSlot(new SlotItemHandler(handler, 0, MACHINE_POSITIONS[0][0], MACHINE_POSITIONS[0][1]) {
            @Override public boolean mayPlace(ItemStack stack) {
                return MilkSeparatorBlockEntity.isCompoundBucket(stack) && super.mayPlace(stack);
            }
        });
        addSlot(new SlotItemHandler(handler, 1, MACHINE_POSITIONS[1][0], MACHINE_POSITIONS[1][1]) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new SlotItemHandler(handler, 2, MACHINE_POSITIONS[2][0], MACHINE_POSITIONS[2][1]) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new SlotItemHandler(handler, 3, MACHINE_POSITIONS[3][0], MACHINE_POSITIONS[3][1]));
        addSlot(new SlotItemHandler(handler, 4, MACHINE_POSITIONS[4][0], MACHINE_POSITIONS[4][1]) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + (row + 1) * 9, PLAYER_X + col * 18, PLAYER_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, PLAYER_X + col * 18, HOTBAR_Y));
        inputAmount = addSyncedValue(machine == null ? null : machine::getInputAmount);
        outputAmount = addSyncedValue(machine == null ? null : machine::getOutputAmount);
        energy = addSyncedValue(machine == null ? null : machine::getEnergyStored);
        processTicks = addSyncedValue(machine == null ? null : machine::getProcessTicks);
        processDuration = addSyncedValue(machine == null ? null : machine::getProcessDuration);
        // Container data packets carry shorts, while modded item registry IDs can be wider.
        inputProductLow = addSyncedValue(machine == null ? null : () -> SnifferProducts.productCode(machine.getInputProduct()) & 0xFFFF);
        inputProductHigh = addSyncedValue(machine == null ? null : () -> SnifferProducts.productCode(machine.getInputProduct()) >>> Short.SIZE);
        outputProductLow = addSyncedValue(machine == null ? null : () -> SnifferProducts.productCode(machine.getOutputProduct()) & 0xFFFF);
        outputProductHigh = addSyncedValue(machine == null ? null : () -> SnifferProducts.productCode(machine.getOutputProduct()) >>> Short.SIZE);
    }

    private DataSlot addSyncedValue(@Nullable IntSupplier source) {
        return addDataSlot(source == null ? DataSlot.standalone() : new DataSlot() {
            @Override public int get() { return source.getAsInt(); }
            @Override public void set(int value) {}
        });
    }

    public int getInputAmount() { return inputAmount.get(); }
    ResourceLocation getInputProduct() {
        return decodeProduct(inputProductLow, inputProductHigh);
    }
    public int getOutputAmount() { return outputAmount.get(); }
    ResourceLocation getOutputProduct() {
        return decodeProduct(outputProductLow, outputProductHigh);
    }
    int getEnergyStored() { return energy.get(); }
    int getProcessTicks() { return processTicks.get(); }
    int getProcessDuration() { return Math.max(1, processDuration.get()); }

    private static ResourceLocation decodeProduct(DataSlot low, DataSlot high) {
        int code = (high.get() & 0xFFFF) << Short.SIZE | (low.get() & 0xFFFF);
        return SnifferProducts.productFromCode(code);
    }

    @Override public boolean stillValid(Player player) {
        if (machine == null) return true;
        var pos = machine.getBlockPos();
        return player.level().getBlockEntity(pos) == machine
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, END, true)) return ItemStack.EMPTY;
        } else if (index < HOTBAR_START) {
            if (!moveItemStackTo(stack, HOTBAR_START, END, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }
}
