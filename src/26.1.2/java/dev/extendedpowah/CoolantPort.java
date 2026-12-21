package dev.extendedpowah;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

final class CoolantPort extends SnapshotJournal<CoolantTank> implements ResourceHandler<FluidResource> {
    private final MachineEntity machine;

    CoolantPort(MachineEntity machine) {
        this.machine = machine;
    }

    static BlockBehaviour.Properties liquid(BlockBehaviour.Properties properties) {
        return properties.noCollision();
    }

    @Override protected CoolantTank createSnapshot() { return machine.tank; }
    @Override protected void revertToSnapshot(CoolantTank original) { machine.tank = original; }
    @Override protected void onRootCommit(CoolantTank original) { machine.setChanged(); }
    @Override public int size() { return 1; }
    @Override public long getAmountAsLong(int index) { return index == 0 && !machine.isRemoved() ? machine.tank.amount() : 0; }

    @Override
    public long getCapacityAsLong(int index, FluidResource fluid) {
        if (machine.isRemoved() || index != 0) return 0;
        return fluid.isEmpty() || isValid(index, fluid) ? CoolantTank.CAPACITY : 0;
    }

    @Override
    public FluidResource getResource(int index) {
        if (machine.isRemoved() || index != 0) return FluidResource.EMPTY;
        var tank = machine.tank;
        return tank.amount() == 0 ? FluidResource.EMPTY : FluidResource.of(QuantumCoolant.fluid(tank.tier()));
    }

    @Override
    public boolean isValid(int index, FluidResource fluid) {
        int tier = QuantumCoolant.tier(fluid.getFluid());
        return !machine.isRemoved() && index == 0 && fluid.getComponentsPatch().isEmpty() && tier != 0
                && (machine.station() != Beamline.Station.CRYOSTAT || tier >= Technology.GRAVITON);
    }

    @Override
    public int insert(int index, FluidResource fluid, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(fluid, amount);
        if (!isValid(index, fluid)) return 0;
        return change(machine.tank.fill(QuantumCoolant.tier(fluid.getFluid()), amount), transaction);
    }

    @Override
    public int extract(int index, FluidResource fluid, int amount, TransactionContext transaction) {
        TransferPreconditions.checkNonEmptyNonNegative(fluid, amount);
        if (index != 0 || !fluid.equals(getResource(index))) return 0;
        return change(machine.tank.drain(amount), transaction);
    }

    private int change(CoolantTank next, TransactionContext transaction) {
        int moved = Math.abs(next.amount() - machine.tank.amount());
        if (moved > 0) {
            updateSnapshots(transaction);
            machine.tank = next;
        }
        return moved;
    }
}
