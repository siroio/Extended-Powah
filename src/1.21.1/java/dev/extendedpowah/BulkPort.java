package dev.extendedpowah;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

record BulkPort(MachineEntity machine) implements IFluidHandler {
    @Override public int getTanks() { return 1; }
    @Override public int getTankCapacity(int tank) { return machine.isRemoved() ? 0 : Integer.MAX_VALUE; }

    @Override
    public FluidStack getFluidInTank(int tank) {
        if (machine.isRemoved() || tank != 0) return FluidStack.EMPTY;
        var stock = machine.stock();
        return stock.amount() == 0 ? FluidStack.EMPTY : new FluidStack(FluidMachine.fluid(stock.kind()), stock.offeredInt());
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return !machine.isRemoved() && tank == 0 && stack.getComponentsPatch().isEmpty()
                && FluidMachine.kind(stack.getFluid()) != BulkLiquid.Kind.NONE;
    }

    @Override
    public int fill(FluidStack stack, FluidAction action) {
        if (!FluidMachine.isTank(machine) || !isFluidValid(0, stack)) return 0;
        var stock = machine.stock();
        var next = stock.add(FluidMachine.kind(stack.getFluid()), stack.getAmount());
        if (next == stock) return 0;
        if (action.execute()) {
            machine.updateStock(next);
            machine.setChanged();
        }
        return Math.toIntExact(next.amount() - stock.amount());
    }

    @Override
    public FluidStack drain(FluidStack stack, FluidAction action) {
        if (!isFluidValid(0, stack) || FluidMachine.kind(stack.getFluid()) != machine.stock().kind()) return FluidStack.EMPTY;
        return drain(stack.getAmount(), action);
    }

    @Override
    public FluidStack drain(int limit, FluidAction action) {
        if (machine.isRemoved()) return FluidStack.EMPTY;
        var stock = machine.stock();
        int taken = Math.min(limit, stock.offeredInt());
        if (taken <= 0) return FluidStack.EMPTY;
        if (action.execute()) {
            machine.updateStock(stock.remove(taken));
            if (FluidMachine.isTank(machine)) machine.setChanged();
        }
        return new FluidStack(FluidMachine.fluid(stock.kind()), taken);
    }
}
