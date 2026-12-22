package dev.extendedpowah;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

record VaultPort(MachineEntity machine) implements IItemHandler {
    @Override public int getSlots() { return 2; }
    @Override public int getSlotLimit(int slot) { return 64; }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot != 1 || machine.isRemoved() || machine.sample.isEmpty()) return ItemStack.EMPTY;
        var stack = MachineEntity.item(machine.sample).getDefaultInstance();
        return extractItem(slot, stack.getMaxStackSize(), true);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0 && BulkStock.ALLOWED.contains(ResourceVault.key(stack));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (machine.isRemoved() || !isItemValid(slot, stack)) return stack;
        int added = (int) machine.vault.insert(stack, stack.getCount(), simulate);
        return stack.copyWithCount(stack.getCount() - added);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot != 1 || amount <= 0 || machine.isRemoved() || machine.sample.isEmpty()) return ItemStack.EMPTY;
        var stack = MachineEntity.item(machine.sample).getDefaultInstance();
        int offer = machine.vault.exportable().min(java.math.BigInteger.valueOf(Math.min(amount, stack.getMaxStackSize()))).intValueExact();
        int taken = (int) machine.vault.extract(stack, offer, simulate);
        return stack.copyWithCount(taken);
    }
}
