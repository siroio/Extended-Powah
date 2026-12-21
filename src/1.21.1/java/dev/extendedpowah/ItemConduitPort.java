package dev.extendedpowah;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

import static dev.extendedpowah.StorageLink.Action.*;

final class ItemConduitPort implements IItemHandler {
    private final StorageLink<IItemHandler> link;

    ItemConduitPort(MachineEntity machine, Direction side) {
        link = new StorageLink<>(machine, side, Technology.Medium.ITEM,
                (level, pos, face) -> level.getCapability(Capabilities.ItemHandler.BLOCK, pos, face), IItemHandler::getSlots);
    }

    @Override public int getSlots() { return link.slots(); }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return link.at(slot, INSPECT, ItemStack.EMPTY, (target, index, limit) -> target.getStackInSlot(index));
    }

    @Override
    public int getSlotLimit(int slot) {
        return link.at(slot, INSPECT, 0, (target, index, limit) -> target.getSlotLimit(index));
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return link.at(slot, INSERT, false, (target, index, limit) -> target.isItemValid(index, stack));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        return link.at(slot, INSERT, stack, (target, index, limit) -> {
            int offer = Math.min(stack.getCount(), limit);
            var rest = target.insertItem(index, stack.copyWithCount(offer), simulate);
            return stack.copyWithCount(stack.getCount() - offer + rest.getCount());
        });
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) return ItemStack.EMPTY;
        return link.at(slot, EXTRACT, ItemStack.EMPTY, (target, index, limit) ->
                target.extractItem(index, Math.min(amount, limit), simulate));
    }
}
