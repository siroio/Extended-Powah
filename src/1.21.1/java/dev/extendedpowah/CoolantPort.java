package dev.extendedpowah;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

final class CoolantPort implements IFluidHandler {
    private final MachineEntity machine;

    CoolantPort(MachineEntity machine) {
        this.machine = machine;
    }

    static BlockBehaviour.Properties liquid(BlockBehaviour.Properties properties) {
        return properties.noCollission();
    }

    @Override public int getTanks() { return 1; }
    @Override public int getTankCapacity(int tank) { return machine.isRemoved() ? 0 : CoolantTank.CAPACITY; }

    @Override
    public FluidStack getFluidInTank(int tank) {
        if (machine.isRemoved() || tank != 0) return FluidStack.EMPTY;
        var stored = machine.tank;
        return stored.amount() == 0 ? FluidStack.EMPTY : new FluidStack(QuantumCoolant.fluid(stored.tier()), stored.amount());
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        int tier = QuantumCoolant.tier(stack.getFluid());
        return !machine.isRemoved() && tank == 0 && stack.getComponentsPatch().isEmpty() && tier != 0
                && (machine.station() != Beamline.Station.CRYOSTAT || tier >= Technology.GRAVITON);
    }

    @Override
    public int fill(FluidStack stack, FluidAction action) {
        if (!isFluidValid(0, stack)) return 0;
        return change(machine.tank.fill(QuantumCoolant.tier(stack.getFluid()), stack.getAmount()), action);
    }

    @Override
    public FluidStack drain(FluidStack stack, FluidAction action) {
        if (!isFluidValid(0, stack) || stack.getFluid() != QuantumCoolant.fluid(machine.tank.tier())) return FluidStack.EMPTY;
        return drain(stack.getAmount(), action);
    }

    @Override
    public FluidStack drain(int amount, FluidAction action) {
        if (machine.isRemoved()) return FluidStack.EMPTY;
        var tank = machine.tank;
        int taken = change(tank.drain(amount), action);
        return taken == 0 ? FluidStack.EMPTY : new FluidStack(QuantumCoolant.fluid(tank.tier()), taken);
    }

    private int change(CoolantTank next, FluidAction action) {
        int moved = Math.abs(next.amount() - machine.tank.amount());
        if (moved > 0 && action.execute()) {
            machine.tank = next;
            machine.setChanged();
        }
        return moved;
    }
}
