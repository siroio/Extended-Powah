package dev.extendedpowah;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import static dev.extendedpowah.StorageLink.Action.*;

final class FluidConduitPort implements IFluidHandler {
    private final StorageLink<IFluidHandler> link;

    FluidConduitPort(MachineEntity machine, Direction side) {
        link = new StorageLink<>(machine, side, Technology.Medium.FLUID,
                (level, pos, face) -> level.getCapability(Capabilities.FluidHandler.BLOCK, pos, face), IFluidHandler::getTanks);
    }

    @Override public int getTanks() { return link.slots(); }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return link.at(tank, INSPECT, FluidStack.EMPTY, (target, index, limit) -> target.getFluidInTank(index));
    }

    @Override
    public int getTankCapacity(int tank) {
        return link.at(tank, INSPECT, 0, (target, index, limit) -> target.getTankCapacity(index));
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return link.at(tank, INSERT, false, (target, index, limit) -> target.isFluidValid(index, stack));
    }

    @Override
    public int fill(FluidStack stack, FluidAction action) {
        if (stack.isEmpty()) return 0;
        return link.first(INSERT, 0, (target, index, limit) -> {
            int accepted = target.fill(stack.copyWithAmount(Math.min(limit, stack.getAmount())), action);
            return accepted == 0 ? null : accepted;
        });
    }

    @Override
    public FluidStack drain(FluidStack stack, FluidAction action) {
        if (stack.isEmpty()) return FluidStack.EMPTY;
        return link.first(EXTRACT, FluidStack.EMPTY, (target, index, limit) -> {
            var drained = target.drain(stack.copyWithAmount(Math.min(limit, stack.getAmount())), action);
            return drained.isEmpty() ? null : drained;
        });
    }

    @Override
    public FluidStack drain(int amount, FluidAction action) {
        if (amount <= 0) return FluidStack.EMPTY;
        return link.first(EXTRACT, FluidStack.EMPTY, (target, index, limit) -> {
            var drained = target.drain(Math.min(limit, amount), action);
            return drained.isEmpty() ? null : drained;
        });
    }
}
