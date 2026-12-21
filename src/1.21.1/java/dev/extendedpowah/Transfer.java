package dev.extendedpowah;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.math.BigInteger;
import static java.math.BigInteger.*;

final class Transfer implements IEnergyStorage {
    private final MachineEntity machine;
    private final ItemStack stack;

    private Transfer(MachineEntity machine, ItemStack stack) {
        this.machine = machine;
        this.stack = stack;
    }

    static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ExtendedPowah.MACHINE.get(),
                (entity, side) -> {
                    if (entity.vault != null) return new VaultPort(entity);
                    if (entity.isPipe() && entity.spec().carries(Technology.Medium.ITEM))
                        return new ItemConduitPort(entity, side);
                    return entity.inventory == null ? null : new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(
                            entity.inventory, side == null ? net.minecraft.core.Direction.UP : side);
                });
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ExtendedPowah.MACHINE.get(),
                (entity, side) -> {
                    if (entity.station() == Beamline.Station.CRYOSTAT) return new CoolantPort(entity);
                    if (entity.spec() == null) return null;
                    if (entity.isPipe() && entity.spec().carries(Technology.Medium.FLUID))
                        return new FluidConduitPort(entity, side);
                    if (entity.spec().line().bulkFluid()) return new BulkPort(entity);
                    return entity.spec().family().equals("thermo_generator") ? new CoolantPort(entity) : null;
                });
        event.registerBlock(Capabilities.EnergyStorage.BLOCK,
                (level, pos, state, entity, side) -> new CablePort(new PowerLink(level, pos.immutable(), side)),
                ExtendedPowah.PIPE.get());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ExtendedPowah.MACHINE.get(), (entity, side) -> {
            if (!entity.hasPowerPort()) return null;
            if (entity.isPipe()) return new CablePort(new PowerLink(entity.getLevel(), entity.getBlockPos(), side));
            return new Transfer(entity, null);
        });
        for (var spec : Technology.ALL) if (spec.kind().equals("portable"))
            event.registerItem(Capabilities.EnergyStorage.ITEM, (stack, context) -> new Transfer(null, stack),
                    MachineEntity.item("extendedpowah:" + spec.id()));
    }

    private BigInteger balance() {
        return machine == null ? Battery.read(stack) : machine.grid.stored().energy();
    }

    private void set(BigInteger amount) {
        if (machine == null) stack.set(DataComponents.CUSTOM_DATA, Battery.write(stack, amount));
        else {
            machine.grid.setEnergy(amount);
            machine.setChanged();
        }
    }

    @Override public int getEnergyStored() { return balance().min(valueOf(Integer.MAX_VALUE)).intValue(); }
    @Override public int getMaxEnergyStored() { return Integer.MAX_VALUE; }
    @Override public boolean canExtract() { return machine == null || !machine.isRemoved() && machine.emitting(); }
    @Override public boolean canReceive() { return machine == null || machine.acceptedPower(1) > 0; }

    @Override
    public int receiveEnergy(int amount, boolean simulate) {
        int accepted = machine == null ? amount : machine.acceptedPower(amount);
        if (accepted <= 0) return 0;
        if (!simulate) set(balance().add(valueOf(accepted)));
        return accepted;
    }

    @Override
    public int extractEnergy(int amount, boolean simulate) {
        if (amount <= 0 || !canExtract()) return 0;
        int used = Math.min(getEnergyStored(), amount);
        if (!simulate && used > 0) set(balance().subtract(valueOf(used)));
        return used;
    }

    static int exchange(ItemStack stack, boolean discharge, int limit) {
        if (stack.isEmpty() || limit == 0) return 0;
        var item = stack.getCapability(Capabilities.EnergyStorage.ITEM);
        if (item == null) return 0;
        return discharge ? item.extractEnergy(limit, false) : item.receiveEnergy(limit, false);
    }

    static boolean hasFluidPort(ServerLevel level, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction face) {
        return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, face) != null;
    }

    static int move(ServerLevel level, PipeNetwork.Port from, PipeNetwork.Port to, Technology.Medium medium, int amount) {
        if (medium == Technology.Medium.ITEM) {
            var source = level.getCapability(Capabilities.ItemHandler.BLOCK, from.pos(), from.face());
            var dest = level.getCapability(Capabilities.ItemHandler.BLOCK, to.pos(), to.face());
            if (source == null || dest == null || source == dest) return 0;
            int moved = 0;
            for (int slot = 0; slot < source.getSlots() && moved < amount; slot++) {
                var preview = source.extractItem(slot, amount - moved, true);
                if (preview.isEmpty()) continue;
                int accepted = preview.getCount() - ItemHandlerHelper.insertItemStacked(dest, preview, true).getCount();
                if (accepted == 0) continue;
                var actual = source.extractItem(slot, accepted, false);
                var rest = ItemHandlerHelper.insertItemStacked(dest, actual, false);
                moved += actual.getCount() - rest.getCount();
                if (!rest.isEmpty()) {
                    var leftover = source.insertItem(slot, rest, false);
                    if (!leftover.isEmpty()) net.minecraft.world.level.block.Block.popResource(level, from.pos(), leftover);
                }
            }
            return moved;
        }
        if (medium == Technology.Medium.FLUID) {
            var source = level.getCapability(Capabilities.FluidHandler.BLOCK, from.pos(), from.face());
            var dest = level.getCapability(Capabilities.FluidHandler.BLOCK, to.pos(), to.face());
            if (source == null || dest == null || source == dest) return 0;
            return FluidUtil.tryFluidTransfer(dest, source, amount, true).getAmount();
        }
        var source = level.getCapability(Capabilities.EnergyStorage.BLOCK, from.pos(), from.face());
        var dest = level.getCapability(Capabilities.EnergyStorage.BLOCK, to.pos(), to.face());
        if (source == null || dest == null || source == dest || !source.canExtract() || !dest.canReceive()) return 0;
        int available = Math.clamp(source.extractEnergy(amount, true), 0, amount);
        if (available == 0) return 0;
        int accepted = Math.clamp(dest.receiveEnergy(available, true), 0, available);
        if (accepted == 0) return 0;
        int sent = source.extractEnergy(accepted, false);
        int used = dest.receiveEnergy(sent, false);
        if (used < sent) source.receiveEnergy(sent - used, false);
        return used;
    }
}
