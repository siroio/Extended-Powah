package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;

import static dev.extendedpowah.Beamline.Station.FIELD_CELL;

final class FieldNetwork {
    private static final Direction[] SIDES = Direction.values();
    private static final int MAX_CONDUITS = 4096;

    static LineOperations.Result collect(ServerLevel level, MachineEntity cell, boolean execute) {
        if (execute && cell.fields.full()) return new LineOperations.Result("field_idle");
        var queue = new ArrayDeque<BlockPos>();
        var visited = new HashSet<BlockPos>();
        var sources = new ArrayList<MachineEntity>();
        var origin = cell.getBlockPos();
        visited.add(origin);
        queue.add(origin);
        int conduits = 0;
        while (!queue.isEmpty()) {
            var current = queue.removeFirst();
            for (var face : SIDES) {
                var pos = current.relative(face);
                if (visited.contains(pos) || !level.isLoaded(pos)) continue;
                var state = level.getBlockState(pos);
                if (state.is(ExtendedPowah.FIELD_CONDUIT.get())) {
                    visited.add(pos);
                    if (++conduits > MAX_CONDUITS)
                        return new LineOperations.Result("field_limit", pos, null, null);
                    queue.addLast(pos);
                } else if (!current.equals(origin) && state.getBlock() instanceof LineBlock line && line.station != FIELD_CELL
                        && level.getBlockEntity(pos) instanceof MachineEntity source && source.fields != null) {
                    visited.add(pos);
                    sources.add(source);
                }
            }
        }
        if (sources.isEmpty()) return new LineOperations.Result("field_disconnected");
        boolean movedAny = false;
        for (var source : sources) {
            if (!execute) {
                for (var channel : FieldBank.CHANNELS)
                    if (source.fields.stored(channel).signum() > 0 && cell.fields.fits(channel, java.math.BigInteger.ONE))
                        return new LineOperations.Result("field_ready");
                continue;
            }
            if (source.fields.transferTo(cell.fields).signum() > 0) {
                source.setChanged();
                movedAny = true;
                if (cell.fields.full()) break;
            }
        }
        if (!movedAny) return new LineOperations.Result("field_idle");
        cell.setChanged();
        return new LineOperations.Result("success");
    }
}
