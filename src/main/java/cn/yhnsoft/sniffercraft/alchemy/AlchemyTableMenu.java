package cn.yhnsoft.sniffercraft.alchemy;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import cn.yhnsoft.sniffercraft.SnifferMilk;
import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import java.util.function.IntSupplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

final class AlchemyTableMenu extends AbstractContainerMenu {
    static final int WIDTH = 176;
    static final int HEIGHT = 184;
    static final int FIRST_SLOT_X = 22;
    static final int INPUT_STEP = 29;
    static final int TOP_SLOT_Y = 31;
    static final int BOTTOM_SLOT_Y = 63;
    static final int OUTPUT_SLOT_X = 148;
    static final int EMPTY_BUCKET_SLOT_Y = TOP_SLOT_Y;
    static final int OUTPUT_SLOT_Y = BOTTOM_SLOT_Y;
    static final int CATALYST_SLOT_X = 90;
    static final int CATALYST_SLOT_Y = 85;
    static final int CRAFT_BUTTON = 0;
    private static final int PLAYER_START = AlchemyTableBlockEntity.SLOT_COUNT;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int END = HOTBAR_START + 9;

    @Nullable private final AlchemyTableBlockEntity table;
    private final DataSlot[] inputAmounts = new DataSlot[AlchemyRecipe.SIZE];
    private final DataSlot[] inputProductLow = new DataSlot[AlchemyRecipe.SIZE];
    private final DataSlot[] inputProductHigh = new DataSlot[AlchemyRecipe.SIZE];
    private final DataSlot outputAmount;
    private final DataSlot outputProductLow;
    private final DataSlot outputProductHigh;
    private final DataSlot outputFeedback;

    AlchemyTableMenu(int id, Inventory inventory, @Nullable AlchemyTableBlockEntity table) {
        super(AlchemyTable.MENU.get(), id);
        this.table = table;
        ItemStackHandler items = table == null ? new ItemStackHandler(AlchemyTableBlockEntity.SLOT_COUNT)
                : table.items();
        for (int i = 0; i < AlchemyRecipe.SIZE; i++) {
            int x = FIRST_SLOT_X + i * INPUT_STEP;
            addMachineSlot(items, AlchemyTableBlockEntity.bucketInput(i), x, TOP_SLOT_Y);
            addMachineSlot(items, AlchemyTableBlockEntity.bucketReturn(i), x, BOTTOM_SLOT_Y);
            int tank = i;
            inputAmounts[i] = sync(table == null ? null : () -> table.inputAmount(tank));
            inputProductLow[i] = sync(table == null ? null : () -> SnifferProducts.productCode(table.inputProduct(tank)) & 0xFFFF);
            inputProductHigh[i] = sync(table == null ? null : () -> SnifferProducts.productCode(table.inputProduct(tank)) >>> Short.SIZE);
        }
        addMachineSlot(items, AlchemyTableBlockEntity.OUTPUT_SLOT, OUTPUT_SLOT_X, OUTPUT_SLOT_Y);
        addMachineSlot(items, AlchemyTableBlockEntity.CATALYST_SLOT, CATALYST_SLOT_X, CATALYST_SLOT_Y);
        addMachineSlot(items, AlchemyTableBlockEntity.EMPTY_BUCKET_SLOT, OUTPUT_SLOT_X, EMPTY_BUCKET_SLOT_Y);
        outputAmount = sync(table == null ? null : () -> table.outputFluid().getAmount());
        outputProductLow = sync(table == null ? null : () -> productCode(table) & 0xFFFF);
        outputProductHigh = sync(table == null ? null : () -> productCode(table) >>> Short.SIZE);
        outputFeedback = sync(table == null ? null : () -> packFeedback(SnifferMilk.getFeedback(table.outputFluid())));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, (row + 1) * 9 + col, 8 + col * 18, 103 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 161));
    }

    private void addMachineSlot(ItemStackHandler items, int slot, int x, int y) {
        addSlot(new SlotItemHandler(items, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) {
                return AlchemyTableBlockEntity.acceptsItem(slot, stack) && super.mayPlace(stack);
            }
            @Override public int getMaxStackSize() {
                return slot == AlchemyTableBlockEntity.OUTPUT_SLOT ? 1 : super.getMaxStackSize();
            }
        });
    }

    private DataSlot sync(@Nullable IntSupplier read) {
        return addDataSlot(read == null ? DataSlot.standalone() : new DataSlot() {
            @Override public int get() { return read.getAsInt(); }
            @Override public void set(int value) {}
        });
    }

    private static int packFeedback(@Nullable AlchemyFeedback feedback) {
        return feedback == null ? 0 : 1 + (feedback.red() | feedback.green() << 3 | feedback.blue() << 6);
    }

    private static int productCode(AlchemyTableBlockEntity table) {
        return SnifferProducts.productCode(SnifferMilk.getProduct(table.outputFluid()));
    }

    @Nullable AlchemyFeedback outputFeedback() {
        int value = outputFeedback.get() - 1;
        return value < 0 ? null : new AlchemyFeedback(value & 7, value >>> 3 & 7, value >>> 6 & 7);
    }

    int inputAmount(int tank) { return inputAmounts[tank].get(); }
    ResourceLocation inputProduct(int tank) {
        return decodeProduct(inputProductLow[tank], inputProductHigh[tank]);
    }
    int outputAmount() { return outputAmount.get(); }

    ResourceLocation outputProduct() {
        return decodeProduct(outputProductLow, outputProductHigh);
    }

    private static ResourceLocation decodeProduct(DataSlot low, DataSlot high) {
        int code = (high.get() & 0xFFFF) << Short.SIZE | (low.get() & 0xFFFF);
        return SnifferProducts.productFromCode(code);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        return id == CRAFT_BUTTON && GameplayConfig.ALCHEMY_BUTTON.get()
                && table != null && stillValid(player) && table.tryCraft();
    }

    @Override public boolean stillValid(Player player) {
        if (table == null) return true;
        var pos = table.getBlockPos();
        return player.level().getBlockEntity(pos) == table
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        boolean moved;
        if (index < PLAYER_START) {
            moved = moveItemStackTo(stack, PLAYER_START, END, true);
        } else if (AlchemyTableBlockEntity.acceptsItem(AlchemyTableBlockEntity.CATALYST_SLOT, stack)) {
            moved = moveToSlot(stack, AlchemyTableBlockEntity.CATALYST_SLOT);
        } else if (stack.is(Items.BUCKET)) {
            moved = moveToSlot(stack, AlchemyTableBlockEntity.EMPTY_BUCKET_SLOT);
        } else if (AlchemyTableBlockEntity.acceptsItem(AlchemyTableBlockEntity.bucketInput(0), stack)) {
            int destination = -1;
            int leastFilled = Integer.MAX_VALUE;
            for (int i = 0; i < AlchemyRecipe.SIZE; i++) {
                int slotIndex = AlchemyTableBlockEntity.bucketInput(i);
                if (!slots.get(slotIndex).hasItem() && (table == null || table.canQueueBucket(i, stack))
                        && inputAmount(i) < leastFilled) {
                    destination = slotIndex;
                    leastFilled = inputAmount(i);
                }
            }
            moved = destination >= 0 && moveToSlot(stack, destination);
        } else if (index < HOTBAR_START) {
            moved = moveItemStackTo(stack, HOTBAR_START, END, false);
        } else {
            moved = moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false);
        }
        if (!moved || stack.getCount() == original.getCount()) return ItemStack.EMPTY;

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    private boolean moveToSlot(ItemStack stack, int index) {
        return moveItemStackTo(stack, index, index + 1, false);
    }
}
