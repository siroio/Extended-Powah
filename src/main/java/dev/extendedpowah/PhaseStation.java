package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

final class PhaseStation {
    private static final List<Direction> SIDES = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
    private static final Map<Technology.Spec, List<Layer>> PROGRAMS = Technology.ASSEMBLY.stream()
            .filter(spec -> spec.manufactured() && spec.tier() >= 3)
            .collect(Collectors.toUnmodifiableMap(spec -> spec, spec -> PhaseControl.program(spec, MachineEntity::hasItem)
                    .stream().map(layer -> new Layer(MachineEntity.item(layer.item()), layer.target())).toList()));

    private record Layer(Item item, PhaseControl.Signal target) {}

    private static int dial(BarrelBlockEntity barrel, int slot, Item item) {
        if (barrel == null) return -1;
        var stack = barrel.getItem(slot);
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
        var barrels = new BarrelBlockEntity[4];
        for (int i = 0; i < 4; i++) {
            var pos = center.relative(SIDES.get(i), 2);
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) barrels[i] = barrel;
            else if (observer == null) return false;
        }
        if (observer != null) observer.sendSystemMessage(Component.translatable("message.extendedpowah.phase_ports"));
        boolean matched = true;
        var previous = PhaseControl.Signal.ZERO;
        for (int slot = 0; slot < program.size(); slot++) {
            var layer = program.get(slot);
            var raw = new PhaseControl.Signal(dial(barrels[0], slot, layer.item()), dial(barrels[1], slot, layer.item()),
                    dial(barrels[2], slot, layer.item()), dial(barrels[3], slot, layer.item()));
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
