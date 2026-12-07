package cn.yhnsoft.sniffercraft.separator;

import cn.yhnsoft.sniffercraft.GameplayConfig;
import cn.yhnsoft.sniffercraft.MachineEnergyStorage;
import cn.yhnsoft.sniffercraft.MachineFluidTank;
import cn.yhnsoft.sniffercraft.SnifferMilk;
import cn.yhnsoft.sniffercraft.sniffer.SnifferProducts;
import cn.yhnsoft.sniffercraft.sniffer.SnifferStats;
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
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public final class MilkSeparatorBlockEntity extends BlockEntity implements MenuProvider {
    private static final int BUCKET_VOLUME = 1_000;

    private int processTicks;
    private final MachineEnergyStorage energy = new MachineEnergyStorage(GameplayConfig.SEPARATOR_ENERGY::get,
            () -> GameplayConfig.SEPARATOR_ENABLED.get() ? GameplayConfig.SEPARATOR_RECEIVE.get() : 0, this::setChanged);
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
    private final FluidTank inputTank = new MachineFluidTank(GameplayConfig.SEPARATOR_TANK::get,
            MilkSeparatorBlockEntity::isSnifferMilk, this::setChanged);
    private final FluidTank outputTank = new MachineFluidTank(GameplayConfig.SEPARATOR_TANK::get,
            stack -> true, this::setChanged);
    private ResourceLocation product = SnifferStats.DEFAULT_PRODUCT;
    private LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> items);

    private final IFluidHandler fluidHandler = new IFluidHandler() {
        @Override public int getTanks() { return 2; }
        @Override public FluidStack getFluidInTank(int tank) {
            return tank == 0 ? inputTank.getFluid() : tank == 1 ? outputTank.getFluid() : FluidStack.EMPTY;
        }
        @Override public int getTankCapacity(int tank) {
            return tank == 0 || tank == 1 ? GameplayConfig.SEPARATOR_TANK.get() : 0;
        }
        @Override public boolean isFluidValid(int tank, FluidStack stack) {
            return GameplayConfig.SEPARATOR_ENABLED.get() && tank == 0 && isSnifferMilk(stack)
                    && SnifferMilk.getFeedback(stack) == null && canSeparate(SnifferMilk.getProduct(stack));
        }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (!isFluidValid(0, resource)) return 0;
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
        return GameplayConfig.SEPARATOR_ENABLED.get() && stack.is(SnifferMilk.BUCKET.get())
                && SnifferMilk.getFeedback(stack) == null && canSeparate(SnifferMilk.getProduct(stack));
    }

    private static boolean canSeparate(ResourceLocation product) {
        return SeparationRecipe.find(product) != null;
    }

    private int fillInput(ResourceLocation incoming, int amount, IFluidHandler.FluidAction action) {
        if (!canSeparate(incoming) || (!inputTank.isEmpty() && !incoming.equals(product))) return 0;
        int filled = inputTank.fill(SnifferMilk.createFluid(incoming, amount), action);
        if (filled > 0 && action.execute()) product = incoming;
        return filled;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, MilkSeparatorBlockEntity machine) {
        if (level.isClientSide) return;
        if (GameplayConfig.SEPARATOR_ENABLED.get()) {
            machine.acceptFilledBuckets();
            machine.processBucket();
        }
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
        if (inputTank.isEmpty()) return;
        if (SnifferProducts.directFluid(product) != null) {
            // Tanks saved before a product became direct can release the original volume without processing it.
            FluidStack output = SnifferMilk.createProductFluid(product, inputTank.getFluidAmount());
            int moved = outputTank.fill(output, IFluidHandler.FluidAction.EXECUTE);
            if (moved > 0) {
                inputTank.drain(moved, IFluidHandler.FluidAction.EXECUTE);
                processTicks = 0;
                if (inputTank.isEmpty()) product = SnifferStats.DEFAULT_PRODUCT;
                setChanged();
            }
            return;
        }
        SeparationRecipe recipe = SeparationRecipe.find(product);
        if (recipe == null || inputTank.getFluidAmount() < recipe.inputMb()
                || energy.getEnergyStored() < recipe.powerPerTick()) return;
        FluidStack output = recipe.fluid() == null || recipe.outputMb() == 0 ? FluidStack.EMPTY
                : SnifferMilk.createFluid(recipe.fluid(), recipe.outputMb());
        if (!output.isEmpty()
                && outputTank.fill(output, IFluidHandler.FluidAction.SIMULATE) != output.getAmount()) return;
        ItemStack solid = recipe.solidStack();
        if (!solid.isEmpty() && !canOutput(2, solid)) return;

        energy.spend(recipe.powerPerTick());
        processTicks++;
        setChanged();
        if (processTicks < recipe.processTicks()) return;

        processTicks = 0;
        inputTank.drain(recipe.inputMb(), IFluidHandler.FluidAction.EXECUTE);
        if (!output.isEmpty()) outputTank.fill(output, IFluidHandler.FluidAction.EXECUTE);
        if (!solid.isEmpty()) putOutput(2, solid);
        if (inputTank.isEmpty()) product = SnifferStats.DEFAULT_PRODUCT;
        setChanged();
    }

    private void fillMilkBuckets() {
        ItemStack empty = items.getStackInSlot(3);
        if (!empty.is(Items.BUCKET) || outputTank.getFluidAmount() < BUCKET_VOLUME) return;
        FluidStack milk = outputTank.drain(BUCKET_VOLUME, IFluidHandler.FluidAction.SIMULATE);
        ItemStack filled = FluidUtil.getFilledBucket(milk);
        if (filled.isEmpty() || !canOutput(4, filled)) return;
        outputTank.drain(BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE);
        empty.shrink(1);
        putOutput(4, filled);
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
    ResourceLocation getOutputProduct() { return SnifferMilk.getProduct(outputTank.getFluid()); }
    int getEnergyStored() { return energy.getEnergyStored(); }
    int getProcessTicks() { return processTicks; }
    int getProcessDuration() {
        SeparationRecipe recipe = inputTank.isEmpty() ? null : SeparationRecipe.find(product);
        return recipe == null ? GameplayConfig.SEPARATOR_TIME.get() : recipe.processTicks();
    }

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
        energy.load(tag.getInt("Energy"));
        processTicks = Mth.clamp(tag.getInt("ProcessTicks"), 0, Short.MAX_VALUE);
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

    public void dropContents(Level level, BlockPos pos) {
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
        }
    }
}
