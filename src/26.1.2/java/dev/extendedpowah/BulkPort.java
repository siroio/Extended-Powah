package dev.extendedpowah;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

final class BulkPort extends SnapshotJournal<BulkLiquid> implements ResourceHandler<FluidResource> {
    private final MachineEntity machine;

    BulkPort(MachineEntity machine) {
        this.machine = machine;
    }

    @Override protected BulkLiquid createSnapshot() { return machine.stock(); }
    @Override protected void revertToSnapshot(BulkLiquid original) { machine.updateStock(original); }
    @Override protected void onRootCommit(BulkLiquid original) { if (FluidMachine.isTank(machine)) machine.setChanged(); }
    @Override public int size() { return 1; }
    @Override public long getAmountAsLong(int index) { return machine.stock().amount(); }
    @Override public long getCapacityAsLong(int index, FluidResource fluid) { return Long.MAX_VALUE; }

    @Override
    public FluidResource getResource(int index) {
        var stock = machine.stock();
        return stock.amount() == 0 ? FluidResource.EMPTY : FluidResource.of(FluidMachine.fluid(stock.kind()));
    }

    @Override
    public boolean isValid(int index, FluidResource fluid) {
        return index == 0 && fluid.getComponentsPatch().isEmpty()
                && FluidMachine.kind(fluid.getFluid()) != BulkLiquid.Kind.NONE;
    }

    @Override
    public int insert(int index, FluidResource fluid, int amount, TransactionContext transaction) {
        if (!FluidMachine.isTank(machine) || !isValid(index, fluid)) return 0;
        var next = machine.stock().add(FluidMachine.kind(fluid.getFluid()), amount);
        return change(next, transaction);
    }

    @Override
    public int extract(int index, FluidResource fluid, int amount, TransactionContext transaction) {
        if (index != 0 || !fluid.equals(getResource(index))) return 0;
        return change(machine.stock().remove(amount), transaction);
    }

    private int change(BulkLiquid next, TransactionContext transaction) {
        var previous = machine.stock();
        if (previous == next) return 0;
        updateSnapshots(transaction);
        machine.updateStock(next);
        return Math.toIntExact(Math.abs(previous.amount() - next.amount()));
    }
}
