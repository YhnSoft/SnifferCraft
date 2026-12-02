package cn.yhnsoft.sniffercraft;

import java.util.function.IntSupplier;
import net.minecraft.util.Mth;
import net.minecraftforge.energy.EnergyStorage;

public final class MachineEnergyStorage extends EnergyStorage {
    private final IntSupplier capacityLimit;
    private final IntSupplier receiveLimit;
    private final Runnable onChange;

    public MachineEnergyStorage(IntSupplier capacityLimit, IntSupplier receiveLimit, Runnable onChange) {
        super(0, 0, 0);
        this.capacityLimit = capacityLimit;
        this.receiveLimit = receiveLimit;
        this.onChange = onChange;
    }

    @Override public int getMaxEnergyStored() { return capacityLimit.getAsInt(); }
    @Override public boolean canReceive() { return receiveLimit.getAsInt() > 0; }

    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        int room = Math.max(0, getMaxEnergyStored() - energy);
        int received = Math.min(Math.max(amount, 0), Math.min(room, receiveLimit.getAsInt()));
        if (received > 0 && !simulate) {
            energy += received;
            onChange.run();
        }
        return received;
    }

    public void spend(int amount) {
        if (amount <= 0) return;
        energy = Math.max(0, energy - amount);
        onChange.run();
    }

    public void load(int amount) {
        energy = Mth.clamp(amount, 0, Short.MAX_VALUE);
    }
}
