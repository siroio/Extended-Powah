package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

final class PhaseStation {
    static final List<Direction> SIDES = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
    private static final Map<Technology.Spec, List<Layer>> PROGRAMS = Technology.ASSEMBLY.stream()
            .filter(spec -> spec.manufactured() && spec.tier() >= 3)
            .collect(Collectors.toUnmodifiableMap(spec -> spec, spec -> PhaseControl.program(spec, MachineEntity::hasItem)
                    .stream().map(layer -> new Layer(MachineEntity.item(layer.item()), layer.target())).toList()));

    private record Layer(Item item, PhaseControl.Signal target) {}

    static MachineEntity projector(ServerLevel level, BlockPos center, Direction side) {
        var pos = center.relative(side, 2);
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof MachineEntity machine
                && machine.station() == Beamline.Station.PEDESTAL ? machine : null;
    }

    static Container ingredients(ServerLevel level, MachineEntity machine) {
        Container local = machine.inventory.feed(level);
        if (machine.crafter != null && !local.getItem(0).isEmpty()) return local;
        var center = machine.getBlockPos();
        Container combined = local;
        for (int i = SIDES.size() - 1; i >= 0; i--) {
            var side = SIDES.get(i);
            var pedestal = projector(level, center, side);
            if (pedestal == null || pedestal.inventory.input.isEmpty()) {
                if (machine.crafter != null) {
                    if (i < 2) return local;
                    combined = new CompoundContainer(new SimpleContainer(1), combined);
                }
            } else combined = new Projection(pedestal, side, combined);
        }
        return combined;
    }

    private static final class Projection extends CompoundContainer {
        private final MachineEntity pedestal;
        private final Direction side;

        Projection(MachineEntity pedestal, Direction side, Container remaining) {
            super(pedestal.inventory.input, remaining);
            this.pedestal = pedestal;
            this.side = side;
        }

        private void converge() {
            var level = pedestal.getLevel();
            if (level.getGameTime() < pedestal.nextLineFlash) return;
            pedestal.nextLineFlash = level.getGameTime() + 12;
            level.blockEvent(pedestal.getBlockPos(), pedestal.block(), LineBlock.PROJECTION, SIDES.indexOf(side));
        }

        @Override
        public void setItem(int slot, ItemStack item) {
            if (slot == 0 && item.getCount() < getItem(0).getCount()) converge();
            super.setItem(slot, item);
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            if (slot == 0 && count > 0 && !getItem(0).isEmpty()) converge();
            return super.removeItem(slot, count);
        }
    }

    private static int dial(Container settings, int slot, Item item) {
        if (settings == null) return -1;
        var stack = settings.getItem(slot);
        if (!stack.is(item) || stack.getCount() < 1 || stack.getCount() > 16) return -1;
        return stack.getCount() - 1;
    }

    static boolean locked(ServerLevel level, BlockPos center, Technology.Spec spec, ServerPlayer observer) {
        var program = PROGRAMS.get(spec);
        return program == null || locked(level, center, program, observer);
    }

    static boolean resonance(ServerLevel level, BlockPos center, PhaseControl.Signal charge, ServerPlayer observer) {
        var program = PhaseControl.resonance(charge, MachineEntity::hasItem).stream()
                .map(layer -> new Layer(MachineEntity.item(layer.item()), layer.target())).toList();
        return locked(level, center, program, observer);
    }

    private static boolean locked(ServerLevel level, BlockPos center, List<Layer> program, ServerPlayer observer) {
        var controls = new Container[4];
        for (int i = 0; i < 4; i++) {
            var pos = center.relative(SIDES.get(i), 2);
            var pedestal = projector(level, center, SIDES.get(i));
            if (pedestal != null) controls[i] = pedestal.inventory.auxiliary;
            else if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) controls[i] = barrel;
            else if (observer == null) return false;
        }
        if (observer != null) observer.sendSystemMessage(Component.translatable("message.extendedpowah.phase_ports"));
        boolean matched = true;
        var previous = PhaseControl.Signal.ZERO;
        for (int slot = 0; slot < program.size(); slot++) {
            var layer = program.get(slot);
            var raw = new PhaseControl.Signal(dial(controls[0], slot, layer.item()), dial(controls[1], slot, layer.item()),
                    dial(controls[2], slot, layer.item()), dial(controls[3], slot, layer.item()));
            boolean valid = raw.north() >= 0 && raw.east() >= 0 && raw.south() >= 0 && raw.west() >= 0;
            var measured = !valid || previous == null ? null : raw.mix(previous);
            boolean ok = layer.target().equals(measured);
            if (!ok && observer == null) return false;
            if (observer != null) {
                observer.sendSystemMessage(Component.translatable("message.extendedpowah.phase_row", slot + 1,
                        layer.item().getDefaultInstance().getHoverName(), raw.toString().replace("-1", "×"),
                        measured == null ? "—" : measured.toString(), layer.target().toString())
                        .withStyle(ok ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.GOLD));
            }
            matched &= ok;
            previous = valid ? raw : null;
        }
        return matched;
    }
}
