package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import java.util.stream.IntStream;

final class ConsoleInventory extends SimpleContainer implements WorldlyContainer {
    enum Layout {
        MATRIX(9, 3), ARRAY(6, 6), FACTORY(6, 6), LINE(6, 6), SOURCE(3, 0), RECEIVER(3, 6),
        CORE(3, 1), PULSAR(3, 0), CONTROL(6, 6), PEDESTAL(1, 5);

        final int inputs;
        final int auxiliary;

        Layout(int inputs, int auxiliary) {
            this.inputs = inputs;
            this.auxiliary = auxiliary;
        }

        boolean settings() { return this == CORE || this == PEDESTAL; }

        static Layout of(GridMachine machine) {
            if (machine.crafter != null) return MATRIX;
            if (machine.factory != null) return FACTORY;
            if (machine.station() == null) return null;
            if (Frontier.of(machine.station()) != null) return ARRAY;
            return switch (machine.station()) {
                case PEDESTAL -> PEDESTAL;
                case CORE -> CORE;
                case CONTROL -> CONTROL;
                case PULSAR -> PULSAR;
                case SPLITTER -> SOURCE;
                case RECEIVER -> RECEIVER;
                case VAULT, DRILL, UNIVERSE, FIELD_CELL, EXTRACTOR, AMPLIFIER -> null;
                default -> LINE;
            };
        }
    }

    final Layout layout;
    final Container input;
    final Container auxiliary;
    private final GridMachine owner;
    private final int[] ports;
    ItemStack image = ItemStack.EMPTY;
    private ItemStack previous = ItemStack.EMPTY;
    Direction travel;
    long started;

    static ConsoleInventory create(GridMachine owner) {
        var layout = Layout.of(owner);
        return layout == null ? null : new ConsoleInventory(owner, layout);
    }

    ConsoleInventory(GridMachine owner, Layout layout) {
        super(layout.inputs + layout.auxiliary);
        this.owner = owner;
        this.layout = layout;
        input = new Range(0, layout.inputs);
        auxiliary = new Range(layout.inputs, layout.auxiliary);
        ports = IntStream.range(0, layout.settings() ? layout.inputs : getContainerSize()).toArray();
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (owner == null) return;
        owner.setChanged();
        if (layout == Layout.PEDESTAL && owner.getLevel() instanceof ServerLevel level)
            level.sendBlockUpdated(owner.getBlockPos(), owner.getBlockState(), owner.getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public boolean stillValid(Player player) {
        return owner == null || !owner.isRemoved() && owner.getLevel() == player.level()
                && player.level().getBlockEntity(owner.getBlockPos()) == owner
                && player.distanceToSqr(owner.getBlockPos().getCenter()) <= 64;
    }

    @Override
    public int[] getSlotsForFace(Direction side) { return ports; }

    static boolean unpacked(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).equals(ItemContainerContents.EMPTY);
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return (index < layout.inputs || layout.settings()) && unpacked(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction side) {
        return index < layout.inputs && canPlaceItem(index, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction side) {
        return index >= layout.inputs && !layout.settings();
    }

    Container feed(ServerLevel level) {
        if (!input.isEmpty()) return input;
        return attached(level, owner.getBlockPos().below(), input);
    }

    Container destination(ServerLevel level) {
        var pos = owner.getBlockPos();
        if (layout == Layout.CONTROL) return auxiliary;
        return attached(level, layout == Layout.RECEIVER ? pos.south() : pos.above(), auxiliary);
    }

    private static Container attached(ServerLevel level, BlockPos pos, Container fallback) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel ? barrel : fallback;
    }

    ItemContainerContents snapshot() { return ItemContainerContents.fromItems(getItems()); }

    void restore(ItemContainerContents stored) {
        if (layout == Layout.PEDESTAL && !getItem(0).isEmpty()) previous = getItem(0).copy();
        stored.copyInto(getItems());
    }

    void project(Direction direction, long time) {
        image = getItem(0).isEmpty() ? previous : getItem(0).copy();
        travel = direction;
        started = time;
    }

    private final class Range implements Container {
        private final int offset;
        private final int size;

        Range(int offset, int size) {
            this.offset = offset;
            this.size = size;
        }

        public int getContainerSize() { return size; }
        public ItemStack getItem(int slot) { return ConsoleInventory.this.getItem(offset + slot); }
        public ItemStack removeItem(int slot, int amount) { return ConsoleInventory.this.removeItem(offset + slot, amount); }
        public ItemStack removeItemNoUpdate(int slot) { return ConsoleInventory.this.removeItemNoUpdate(offset + slot); }
        public void setItem(int slot, ItemStack stack) { ConsoleInventory.this.setItem(offset + slot, stack); }
        public void setChanged() { ConsoleInventory.this.setChanged(); }
        public boolean stillValid(Player player) { return ConsoleInventory.this.stillValid(player); }

        public boolean isEmpty() {
            for (int i = 0; i < size; i++) if (!getItem(i).isEmpty()) return false;
            return true;
        }

        public void clearContent() {
            for (int i = 0; i < size; i++) removeItemNoUpdate(i);
            setChanged();
        }
    }
}
