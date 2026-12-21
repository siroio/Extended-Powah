package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.ToIntFunction;

import static dev.extendedpowah.Technology.Medium;

final class StorageLink<H> {
    interface Lookup<H> {
        H find(ServerLevel level, BlockPos pos, Direction side);
    }

    interface Access<H, R> {
        R run(H handler, int slot, int limit);
    }

    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);
    private static long revision;
    private final MachineEntity cable;
    private final BlockPos caller;
    private final Medium medium;
    private final Lookup<H> lookup;
    private final ToIntFunction<H> size;
    private record Range(PipeNetwork.Port port, int start, int end) {}
    enum Action { INSPECT, INSERT, EXTRACT }
    private List<Range> ranges = List.of();
    private int slots;
    private long checkedAt = Long.MIN_VALUE;
    private long seenRevision;

    StorageLink(MachineEntity cable, Direction side, Medium medium, Lookup<H> lookup, ToIntFunction<H> size) {
        this.cable = cable;
        this.caller = side == null ? null : cable.getBlockPos().relative(side);
        this.medium = medium;
        this.lookup = lookup;
        this.size = size;
    }

    static void invalidate() { revision++; }

    private void refresh(ServerLevel level) {
        if (checkedAt == level.getGameTime() && seenRevision == revision) return;
        var found = new ArrayList<Range>();
        var seen = new HashSet<BlockPos>();
        int total = 0;
        for (var port : PipeNetwork.endpoints(level, cable.getBlockPos(), medium, true)) {
            if (port.pos().equals(caller) || seen.contains(port.pos())) continue;
            var handler = lookup.find(level, port.pos(), port.face());
            if (handler == null) continue;
            int length = Math.min(Integer.MAX_VALUE - total, size.applyAsInt(handler));
            if (length <= 0) continue;
            seen.add(port.pos());
            found.add(new Range(port, total, total + length));
            total += length;
        }
        slots = total;
        ranges = found;
        checkedAt = level.getGameTime();
        seenRevision = revision;
    }

    int slots() { return guarded(0, level -> slots); }

    <R> R at(int index, Action action, R fallback, Access<H, R> access) {
        if (index < 0) return fallback;
        return guarded(fallback, level -> {
            for (var range : ranges) {
                if (index >= range.end()) continue;
                var result = visit(level, range.port(), index - range.start(), action, access);
                return result == null ? fallback : result;
            }
            return fallback;
        });
    }

    <R> R first(Action action, R fallback, Access<H, R> access) {
        return guarded(fallback, level -> {
            for (var range : ranges) {
                var result = visit(level, range.port(), 0, action, access);
                if (result != null) return result;
            }
            return fallback;
        });
    }

    private <R> R visit(ServerLevel level, PipeNetwork.Port port, int index, Action action, Access<H, R> access) {
        if (!level.isLoaded(port.pos())) return null;
        if (action != Action.INSPECT && !(level.getBlockEntity(port.pos()) instanceof GridMachine)
                && level.hasNeighborSignal(port.pos().relative(port.face())) != (action == Action.EXTRACT)) return null;
        var handler = lookup.find(level, port.pos(), port.face());
        if (handler == null || index >= size.applyAsInt(handler)) return null;
        return access.run(handler, index, Technology.batch(medium, port.tier()));
    }

    private <R> R guarded(R fallback, java.util.function.Function<ServerLevel, R> operation) {
        if (!(cable.getLevel() instanceof ServerLevel level) || cable.isRemoved() || ACTIVE.get()) return fallback;
        ACTIVE.set(true);
        try {
            refresh(level);
            return operation.apply(level);
        } finally {
            ACTIVE.remove();
        }
    }
}
