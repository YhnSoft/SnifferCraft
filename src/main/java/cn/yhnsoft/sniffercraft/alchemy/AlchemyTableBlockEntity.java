package cn.yhnsoft.sniffercraft.alchemy;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import cn.yhnsoft.sniffercraft.MachineFluidTank;
import cn.yhnsoft.sniffercraft.SnifferMilk;
import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

final class AlchemyTableBlockEntity extends BlockEntity implements MenuProvider {
    static final Direction[] INPUT_SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    static final int OUTPUT_SLOT = AlchemyRecipe.SIZE * 2;
    static final int CATALYST_SLOT = OUTPUT_SLOT + 1;
    static final int EMPTY_BUCKET_SLOT = CATALYST_SLOT + 1;
    static final int SLOT_COUNT = EMPTY_BUCKET_SLOT + 1;
    private static final int BUCKET = FluidType.BUCKET_VOLUME;

    private final FluidTank[] inputs = new FluidTank[AlchemyRecipe.SIZE];
    private final FluidTank output = createTank();
    private final ItemStackHandler items = new ItemStackHandler(SLOT_COUNT) {
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return acceptsItem(slot, stack);
        }

        @Override public int getSlotLimit(int slot) {
            return slot == OUTPUT_SLOT ? 1 : super.getSlotLimit(slot);
        }

        @Override protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final Map<Direction, LazyOptional<IFluidHandler>> sidedFluids = new EnumMap<>(Direction.class);
    private LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> items);
    private boolean powered;

    AlchemyTableBlockEntity(BlockPos pos, BlockState state) {
        super(AlchemyTable.BLOCK_ENTITY.get(), pos, state);
        for (int i = 0; i < inputs.length; i++) inputs[i] = createTank();
        createSidedFluids();
    }

    static boolean acceptsItem(int slot, ItemStack stack) {
        if (slot == CATALYST_SLOT) return GameplayConfig.ALCHEMY_ENABLED.get() && catalystProduct(stack) != null;
        if (slot == EMPTY_BUCKET_SLOT) return stack.is(Items.BUCKET);
        return slot < OUTPUT_SLOT && slot % 2 == 0
                && stack.is(SnifferMilk.BUCKET.get()) && SnifferMilk.getFeedback(stack) == null
                && AlchemyRecipe.acceptsInput(SnifferMilk.getProduct(stack));
    }

    @Nullable
    private static ResourceLocation catalystProduct(ItemStack stack) {
        if (stack.isEmpty()) return null;
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        ResourceLocation product = SnifferProducts.normalize(itemId);
        return SnifferProducts.canAlchemyProduce(product) && SnifferProducts.catalystItem(product) == stack.getItem()
                ? product : null;
    }

    static int bucketInput(int tank) { return tank * 2; }
    static int bucketReturn(int tank) { return bucketInput(tank) + 1; }

    private FluidTank createTank() {
        return new MachineFluidTank(GameplayConfig.ALCHEMY_TANK::get, stack -> true, this::setChanged);
    }

    private void createSidedFluids() {
        for (int i = 0; i < inputs.length; i++) {
            FluidTank tank = inputs[i];
            sidedFluids.put(INPUT_SIDES[i], LazyOptional.of(() -> new FluidPort(tank, true)));
        }
        sidedFluids.put(Direction.DOWN, LazyOptional.of(() -> new FluidPort(output, false)));
    }

    static void tick(Level level, BlockPos pos, BlockState state, AlchemyTableBlockEntity table) {
        table.transferBuckets();
        table.updatePower(level.hasNeighborSignal(pos));
    }

    void updatePower(boolean signal) {
        if (powered == signal) return;
        powered = signal;
        setChanged();
        if (signal && GameplayConfig.ALCHEMY_REDSTONE.get()) tryCraft();
    }

    boolean tryCraft() {
        if (!GameplayConfig.ALCHEMY_ENABLED.get() || !(level instanceof ServerLevel server)) return false;
        transferBuckets();
        ResourceLocation product = catalystProduct(items.getStackInSlot(CATALYST_SLOT));
        if (product == null) return false;
        List<ResourceLocation> expected = AlchemyRecipe.expected(server.getSeed(), product);
        if (expected == null) return false;

        int inputAmount = GameplayConfig.ALCHEMY_INPUT.get();
        int outputAmount = GameplayConfig.ALCHEMY_OUTPUT.get();
        ResourceLocation[] supplied = new ResourceLocation[inputs.length];
        for (int i = 0; i < inputs.length; i++) {
            if (inputs[i].getFluidAmount() < inputAmount || !isMilkInput(inputs[i].getFluid())) return false;
            supplied[i] = inputProduct(i);
        }

        AlchemyFeedback feedback = AlchemyRecipe.evaluate(expected, supplied);
        boolean correct = feedback.blue() == inputs.length;
        FluidStack result = correct ? SnifferMilk.createProductFluid(product, outputAmount)
                : GameplayConfig.ALCHEMY_FEEDBACK.get() ? SnifferMilk.createStrangeMilk(feedback, outputAmount)
                : FluidStack.EMPTY;
        if (!result.isEmpty() && output.fill(result, IFluidHandler.FluidAction.SIMULATE) != outputAmount) return false;

        for (FluidTank tank : inputs) tank.drain(inputAmount, IFluidHandler.FluidAction.EXECUTE);
        if (!result.isEmpty()) output.fill(result, IFluidHandler.FluidAction.EXECUTE);
        if (correct ? GameplayConfig.ALCHEMY_CONSUME_SUCCESS.get() : GameplayConfig.ALCHEMY_CONSUME_FAILURE.get()) {
            items.extractItem(CATALYST_SLOT, 1, false);
        }
        fillOutputBucket();
        return true;
    }

    private void transferBuckets() {
        for (int i = 0; i < inputs.length; i++) acceptBucket(i);
        fillOutputBucket();
    }

    private void acceptBucket(int tank) {
        int slot = bucketInput(tank);
        ItemStack stack = items.getStackInSlot(slot);
        if (!acceptsItem(slot, stack)) return;

        int returnSlot = bucketReturn(tank);
        ItemStack returned = items.getStackInSlot(returnSlot);
        if (!returned.isEmpty() && (!returned.is(Items.BUCKET) || returned.getCount() >= returned.getMaxStackSize())) {
            return;
        }
        FluidStack milk = SnifferMilk.createFluid(SnifferMilk.getProduct(stack), BUCKET);
        if (inputs[tank].fill(milk, IFluidHandler.FluidAction.SIMULATE) != BUCKET) return;

        inputs[tank].fill(milk, IFluidHandler.FluidAction.EXECUTE);
        items.extractItem(slot, 1, false);
        items.setStackInSlot(returnSlot, new ItemStack(Items.BUCKET, returned.getCount() + 1));
    }

    private void fillOutputBucket() {
        if (!items.getStackInSlot(EMPTY_BUCKET_SLOT).is(Items.BUCKET)
                || !items.getStackInSlot(OUTPUT_SLOT).isEmpty() || output.getFluidAmount() < BUCKET) return;
        FluidStack milk = output.drain(BUCKET, IFluidHandler.FluidAction.SIMULATE);
        ItemStack filled = FluidUtil.getFilledBucket(milk);
        if (filled.isEmpty()) return;

        output.drain(BUCKET, IFluidHandler.FluidAction.EXECUTE);
        items.extractItem(EMPTY_BUCKET_SLOT, 1, false);
        items.setStackInSlot(OUTPUT_SLOT, filled);
    }

    private static boolean isMilkInput(FluidStack stack) {
        return !stack.isEmpty() && stack.getFluid() == SnifferMilk.FLUID.get()
                && SnifferMilk.getFeedback(stack) == null && AlchemyRecipe.acceptsInput(SnifferMilk.getProduct(stack));
    }

    boolean canQueueBucket(int tank, ItemStack stack) {
        FluidTank input = inputs[tank];
        return input.getSpace() >= BUCKET
                && (input.isEmpty() || SnifferMilk.getProduct(input.getFluid()).equals(SnifferMilk.getProduct(stack)));
    }

    ItemStackHandler items() { return items; }
    int inputAmount(int tank) { return inputs[tank].getFluidAmount(); }
    ResourceLocation inputProduct(int tank) { return SnifferMilk.getProduct(inputs[tank].getFluid()); }
    FluidStack outputFluid() { return output.getFluid(); }

    @Override public Component getDisplayName() { return AlchemyTable.BLOCK.get().getName(); }

    @Override
    public AlchemyTableMenu createMenu(int id, Inventory inventory, Player player) {
        return new AlchemyTableMenu(id, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        for (int i = 0; i < inputs.length; i++) {
            tag.put("Input" + i, inputs[i].writeToNBT(new CompoundTag()));
        }
        tag.put("Output", output.writeToNBT(new CompoundTag()));
        tag.putBoolean("Powered", powered);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        CompoundTag inventory = tag.getCompound("Items").copy();
        boolean hadCombinedBucketSlot = inventory.getInt("Size") == EMPTY_BUCKET_SLOT;
        inventory.putInt("Size", SLOT_COUNT);
        items.deserializeNBT(inventory);
        if (hadCombinedBucketSlot && items.getStackInSlot(OUTPUT_SLOT).is(Items.BUCKET)) {
            items.setStackInSlot(EMPTY_BUCKET_SLOT, items.getStackInSlot(OUTPUT_SLOT));
            items.setStackInSlot(OUTPUT_SLOT, ItemStack.EMPTY);
        }
        for (int i = 0; i < inputs.length; i++) inputs[i].readFromNBT(tag.getCompound("Input" + i));
        output.readFromNBT(tag.getCompound("Output"));
        powered = tag.getBoolean("Powered");
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!isRemoved()) {
            if (capability == ForgeCapabilities.ITEM_HANDLER) return itemCapability.cast();
            if (capability == ForgeCapabilities.FLUID_HANDLER && side != null) {
                var port = sidedFluids.get(side);
                return port == null ? LazyOptional.empty() : port.cast();
            }
        }
        return super.getCapability(capability, side);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        itemCapability.invalidate();
        sidedFluids.values().forEach(LazyOptional::invalidate);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        itemCapability = LazyOptional.of(() -> items);
        createSidedFluids();
    }

    void dropContents(Level level, BlockPos pos) {
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }

    private record FluidPort(FluidTank tank, boolean input) implements IFluidHandler {
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int index) {
            return index == 0 ? tank.getFluid().copy() : FluidStack.EMPTY;
        }
        @Override public int getTankCapacity(int index) { return index == 0 ? tank.getCapacity() : 0; }
        @Override public boolean isFluidValid(int index, FluidStack stack) {
            return index == 0 && input && isMilkInput(stack);
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (!isFluidValid(0, resource)) return 0;
            return tank.fill(SnifferMilk.createFluid(SnifferMilk.getProduct(resource), resource.getAmount()), action);
        }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) {
            return input ? FluidStack.EMPTY : tank.drain(resource, action);
        }
        @Override public FluidStack drain(int maxDrain, FluidAction action) {
            return input ? FluidStack.EMPTY : tank.drain(maxDrain, action);
        }
    }
}
