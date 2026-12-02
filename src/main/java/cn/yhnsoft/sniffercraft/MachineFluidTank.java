package cn.yhnsoft.sniffercraft;

import java.util.function.IntSupplier;
import java.util.function.Predicate;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;

public final class MachineFluidTank extends FluidTank {
    private final IntSupplier capacityLimit;
    private final Runnable onChange;

    public MachineFluidTank(IntSupplier capacityLimit, Predicate<FluidStack> accepts, Runnable onChange) {
        super(capacityLimit.getAsInt(), accepts);
        this.capacityLimit = capacityLimit;
        this.onChange = onChange;
    }

    @Override public int getCapacity() { return capacityLimit.getAsInt(); }
    @Override public int getTankCapacity(int tank) { return tank == 0 ? getCapacity() : 0; }
    @Override public int getSpace() { return Math.max(0, getCapacity() - getFluidAmount()); }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        // A lower limit blocks new inserts while leaving existing fluid available to drain.
        setCapacity(Math.max(getCapacity(), getFluidAmount()));
        return super.fill(resource, action);
    }

    @Override protected void onContentsChanged() { onChange.run(); }
}
