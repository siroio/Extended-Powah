package dev.extendedpowah;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.math.BigInteger;
import static java.math.BigInteger.*;

final class Transfer extends SnapshotJournal<BigInteger> implements EnergyHandler {
    private final MachineEntity machine;
    private final ItemAccess access;

    private Transfer(MachineEntity machine, ItemAccess access) {
        this.machine = machine;
        this.access = access;
    }

    static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, ExtendedPowah.MACHINE.get(),
                (entity, side) -> {
                    if (entity.vault != null) return new VaultPort(entity);
                    if (entity.isPipe() && entity.spec().carries(Technology.Medium.ITEM))
                        return new ResourceConduitPort<>(entity, side, Technology.Medium.ITEM, Capabilities.Item.BLOCK, ItemResource.EMPTY);
                    return entity.inventory == null ? null : new net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper(
                            entity.inventory, side == null ? net.minecraft.core.Direction.UP : side);
                });
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, ExtendedPowah.MACHINE.get(),
                (entity, side) -> {
                    if (entity.station() == Beamline.Station.CRYOSTAT) return new CoolantPort(entity);
                    if (entity.spec() == null) return null;
                    if (entity.isPipe() && entity.spec().carries(Technology.Medium.FLUID))
                        return new ResourceConduitPort<>(entity, side, Technology.Medium.FLUID, Capabilities.Fluid.BLOCK, FluidResource.EMPTY);
                    if (entity.spec().line().bulkFluid()) return new BulkPort(entity);
                    return entity.spec().family().equals("thermo_generator") ? new CoolantPort(entity) : null;
                });
        event.registerBlock(Capabilities.Energy.BLOCK,
                (level, pos, state, entity, side) -> new CablePort(new PowerLink(level, pos.immutable(), side)),
                ExtendedPowah.PIPE.get());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ExtendedPowah.MACHINE.get(), (entity, side) -> {
            if (!entity.hasPowerPort()) return null;
            if (entity.isPipe()) return new CablePort(new PowerLink(entity.getLevel(), entity.getBlockPos(), side));
            return new Transfer(entity, null);
        });
        for (var spec : Technology.ALL) if (spec.kind().equals("portable"))
            event.registerItem(Capabilities.Energy.ITEM, (stack, context) -> new Transfer(null, context),
                    MachineEntity.item("extendedpowah:" + spec.id()));
    }

    private BigInteger balance() {
        return machine == null ? Battery.read(access.getResource().toStack()) : machine.grid.stored().energy();
    }

    @Override protected BigInteger createSnapshot() { return balance(); }
    @Override protected void revertToSnapshot(BigInteger snapshot) { machine.grid.setEnergy(snapshot); }
    @Override protected void onRootCommit(BigInteger originalState) { machine.setChanged(); }
    @Override public long getAmountAsLong() { return balance().min(valueOf(Long.MAX_VALUE)).longValue(); }
    @Override public long getCapacityAsLong() { return Long.MAX_VALUE; }

    private boolean set(BigInteger amount, TransactionContext tx) {
        if (machine == null) {
            var item = access.getResource();
            return access.exchange(item.with(DataComponents.CUSTOM_DATA, Battery.write(item.toStack(), amount)), 1, tx) == 1;
        }
        updateSnapshots(tx);
        machine.grid.setEnergy(amount);
        return true;
    }

    @Override
    public int insert(int amount, TransactionContext tx) {
        int accepted = machine == null ? amount : machine.acceptedPower(amount);
        return accepted > 0 && set(balance().add(valueOf(accepted)), tx) ? accepted : 0;
    }

    @Override
    public int extract(int amount, TransactionContext tx) {
        if (amount <= 0 || machine != null && (machine.isRemoved() || !machine.emitting())) return 0;
        int used = (int) Math.min(getAmountAsLong(), amount);
        return used > 0 && set(balance().subtract(valueOf(used)), tx) ? used : 0;
    }

    static int exchange(ItemStack stack, boolean discharge, int limit) {
        if (stack.isEmpty() || limit == 0) return 0;
        var item = ItemAccess.forStack(stack).getCapability(Capabilities.Energy.ITEM);
        if (item == null) return 0;
        try (var tx = Transaction.openRoot()) {
            int moved = discharge ? item.extract(limit, tx) : item.insert(limit, tx);
            tx.commit();
            return moved;
        }
    }

    static boolean hasFluidPort(ServerLevel level, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction face) {
        return level.getCapability(Capabilities.Fluid.BLOCK, pos, face) != null;
    }

    static int move(ServerLevel level, PipeNetwork.Port from, PipeNetwork.Port to, Technology.Medium medium, int amount) {
        return switch (medium) {
            case ITEM -> ResourceHandlerUtil.move(level.getCapability(Capabilities.Item.BLOCK, from.pos(), from.face()),
                    level.getCapability(Capabilities.Item.BLOCK, to.pos(), to.face()), any -> true, amount, null);
            case FLUID -> ResourceHandlerUtil.move(level.getCapability(Capabilities.Fluid.BLOCK, from.pos(), from.face()),
                    level.getCapability(Capabilities.Fluid.BLOCK, to.pos(), to.face()), any -> true, amount, null);
            case POWER -> {
                var source = level.getCapability(Capabilities.Energy.BLOCK, from.pos(), from.face());
                var dest = level.getCapability(Capabilities.Energy.BLOCK, to.pos(), to.face());
                yield source == null || dest == null || source == dest ? 0 : EnergyHandlerUtil.move(source, dest, amount, null);
            }
            case QUARKS -> 0;
        };
    }
}
