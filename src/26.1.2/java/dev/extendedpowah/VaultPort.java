package dev.extendedpowah;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

final class VaultPort implements ResourceHandler<ItemResource> {
    private final MachineEntity machine;
    private final Map<String, Entry> entries = new HashMap<>();

    VaultPort(MachineEntity machine) { this.machine = machine; }

    @Override public int size() { return 2; }

    @Override
    public long getCapacityAsLong(int index, ItemResource resource) {
        if (machine.isRemoved() || index < 0 || index >= size()) return 0;
        return resource.isEmpty() || isValid(index, resource) ? Long.MAX_VALUE : 0;
    }

    @Override
    public long getAmountAsLong(int index) {
        if (index != 1 || machine.isRemoved()) return 0;
        return machine.vault.exportable().min(BigInteger.valueOf(Long.MAX_VALUE)).longValueExact();
    }

    @Override
    public ItemResource getResource(int index) {
        return getAmountAsLong(index) == 0 ? ItemResource.EMPTY : ItemResource.of(MachineEntity.item(machine.sample));
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        return !machine.isRemoved() && (index == 0 || index == 1) && !resource.isEmpty() && BulkStock.ALLOWED.contains(ResourceVault.key(resource.toStack()));
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (index != 0 || amount == 0 || !isValid(index, resource)) return 0;
        return entries.computeIfAbsent(ResourceVault.key(resource.toStack()), Entry::new).change(amount, false, tx);
    }

    @Override
    public int extract(int index, ItemResource resource, int amount, TransactionContext tx) {
        TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
        if (index != 1 || amount == 0 || !resource.equals(getResource(index))) return 0;
        int offer = (int) Math.min(amount, getAmountAsLong(index));
        return entries.computeIfAbsent(machine.sample, Entry::new).change(offer, true, tx);
    }

    private final class Entry extends SnapshotJournal<BigInteger> {
        private final String id;

        Entry(String id) { this.id = id; }

        @Override protected BigInteger createSnapshot() { return machine.vault.count(id); }
        @Override protected void onRootCommit(BigInteger original) { machine.setChanged(); }

        @Override
        protected void revertToSnapshot(BigInteger original) {
            machine.vault.adjustInTransaction(id, original.subtract(createSnapshot()));
        }

        int change(int amount, boolean extract, TransactionContext tx) {
            updateSnapshots(tx);
            return machine.vault.adjustInTransaction(id, BigInteger.valueOf(extract ? -amount : amount)).intValueExact();
        }
    }
}
