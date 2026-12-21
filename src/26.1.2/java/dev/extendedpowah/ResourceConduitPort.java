package dev.extendedpowah;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.resource.Resource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import static dev.extendedpowah.StorageLink.Action.*;

final class ResourceConduitPort<T extends Resource> implements ResourceHandler<T> {
    private final StorageLink<ResourceHandler<T>> link;
    private final T empty;

    ResourceConduitPort(MachineEntity machine, Direction side, Technology.Medium medium,
                        BlockCapability<ResourceHandler<T>, Direction> capability, T empty) {
        link = new StorageLink<>(machine, side, medium,
                (level, pos, face) -> level.getCapability(capability, pos, face), ResourceHandler::size);
        this.empty = empty;
    }

    @Override public int size() { return link.slots(); }

    @Override
    public T getResource(int index) {
        return link.at(index, INSPECT, empty, (target, slot, limit) -> target.getResource(slot));
    }

    @Override
    public long getAmountAsLong(int index) {
        return link.at(index, INSPECT, 0L, (target, slot, limit) -> target.getAmountAsLong(slot));
    }

    @Override
    public long getCapacityAsLong(int index, T resource) {
        return link.at(index, INSPECT, 0L, (target, slot, limit) -> target.getCapacityAsLong(slot, resource));
    }

    @Override
    public boolean isValid(int index, T resource) {
        return link.at(index, INSERT, false, (target, slot, limit) -> target.isValid(slot, resource));
    }

    @Override
    public int insert(int index, T resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0) return 0;
        return link.at(index, INSERT, 0, (target, slot, limit) ->
                target.insert(slot, resource, Math.min(amount, limit), tx));
    }

    @Override
    public int extract(int index, T resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (amount == 0) return 0;
        return link.at(index, EXTRACT, 0, (target, slot, limit) ->
                target.extract(slot, resource, Math.min(amount, limit), tx));
    }
}
