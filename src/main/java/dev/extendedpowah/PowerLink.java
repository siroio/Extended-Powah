package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import static dev.extendedpowah.Technology.Medium.POWER;

record PowerLink(Level world, BlockPos cable, Direction side) {
    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

    interface Operation {
        int apply(ServerLevel level, PipeNetwork.Port port, int limit);
    }

    int relay(boolean extracting, int request, Operation operation) {
        if (request <= 0 || !(world instanceof ServerLevel level) || ACTIVE.get() || !level.isLoaded(cable)) return 0;
        int tier = PipeNetwork.rank(level.getBlockState(cable), POWER);
        if (tier == 0) return 0;
        ACTIVE.set(true);
        try {
            var caller = side == null ? null : cable.relative(side);
            int limit = Math.min(request, Technology.powerBatch(tier));
            int remaining = limit;
            var usedPositions = new java.util.HashSet<BlockPos>();
            for (var port : PipeNetwork.endpoints(level, cable, POWER, extracting)) {
                if (port.pos().equals(caller) || usedPositions.contains(port.pos())) continue;
                if (level.getBlockEntity(port.pos()) instanceof GridMachine machine) {
                    if (extracting ? !machine.emitting() : !machine.accepts(level, POWER)) continue;
                } else if (extracting && !level.hasNeighborSignal(port.pos().relative(port.face()))) continue;
                int offer = Math.min(remaining, Technology.powerBatch(port.tier()));
                int used = Math.clamp(operation.apply(level, port, offer), 0, offer);
                if (used == 0) continue;
                usedPositions.add(port.pos());
                remaining -= used;
                if (remaining == 0) break;
            }
            return limit - remaining;
        } finally {
            ACTIVE.remove();
        }
    }
}
