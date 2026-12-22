package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayDeque;
import java.util.HashSet;

import static dev.extendedpowah.Beamline.Station.*;
import static dev.extendedpowah.LineOperations.Result;
import static java.math.BigInteger.ZERO;

final class VacuumAmplifier {
    enum Mode { NORMAL, SOURCE, SINK }
    private static final Direction[] SIDES = Direction.values();
    private static final Beamline.Part SHARD = new Beamline.Part("horizon_shard");

    static Mode mode(ServerLevel level, MachineEntity loom) {
        if (loom.station() != STAR_LOOM || level.dimension() != QuantumTravel.COSMOS) return Mode.NORMAL;
        var cap = level.getBlockState(loom.getBlockPos().above());
        return cap.is(Blocks.LODESTONE) ? Mode.SOURCE : cap.is(Blocks.BEACON) ? Mode.SINK : Mode.NORMAL;
    }

    private static boolean compatible(GridMachine a, GridMachine b) {
        return (b.control.owner.isEmpty() || b.control.owner.equals(a.control.owner))
                && (b.owner.isEmpty() || b.owner.equals(a.owner));
    }

    static Result run(ServerLevel level, MachineEntity loom, Mode mode, boolean execute) {
        var pos = loom.getBlockPos();
        if (!level.getServer().isSameThread() || loom.isRemoved() || !level.isLoaded(pos)
                || level.getBlockEntity(pos) != loom) return new Result("unloaded");
        for (var side : SIDES) if (!level.isLoaded(pos.relative(side))) return new Result("unloaded");
        int signal = level.getBestNeighborSignal(pos);
        if (mode == Mode.SINK) return awaken(level,loom,signal,execute);
        if (signal == 14 || signal == 15 && loom.dense.full()) return transmit(level,loom,execute);
        if (signal != 15) return new Result("dense_signal");
        if (!(level.getBlockEntity(pos.west()) instanceof MachineEntity star)
                || star.station() != PULSAR || star.growth != 4) return new Result("dense_star");
        if (!(level.getBlockEntity(pos.east()) instanceof MachineEntity seed)
                || seed.station() != UNIVERSE || seed.growth != 4) return new Result("dense_seed");
        if (seed.awakened) return new Result("dense_done");
        var cell = CosmicRig.cell(level,pos);
        if (cell == null) return new Result("need_field_cell");
        if (!compatible(loom,cell) || !compatible(loom,star) || !compatible(loom,seed)) return new Result("dense_owner");
        var cost = loom.dense.stage() == 0 ? DenseFlux.START : Flux.EMPTY;
        if (!loom.grid.stored().covers(cost)) return new Result("dense_start");
        var unit = cell.fields.scale(1);
        var fields = new java.math.BigInteger[]{ZERO,unit,unit,unit,ZERO,ZERO};
        if (!cell.fields.exchange(fields,null,ZERO,false)) return new Result("dense_fields");
        var items = new ItemBatch(loom.inventory.input);
        if (!items.take(SHARD)) return new Result("dense_shard");
        if (!execute) return new Result("ready");
        var next = loom.dense.advance();
        cell.fields.exchange(fields,null,ZERO,true);
        loom.grid.spend(cost);
        loom.dense = next;
        items.commit();
        cell.setChanged();
        loom.setChanged();
        return new Result("success");
    }

    private static Result transmit(ServerLevel level, MachineEntity source, boolean execute) {
        var batch = source.dense.output();
        if (batch.coefficient() == 0) return new Result("dense_empty");
        var queue = new ArrayDeque<BlockPos>();
        var visited = new HashSet<BlockPos>();
        var origin = source.getBlockPos();
        queue.add(origin);
        visited.add(origin);
        String reason = "dense_pipe";
        while (!queue.isEmpty()) {
            var pos = queue.remove();
            for (var side : SIDES) {
                var next = pos.relative(side);
                if (visited.contains(next) || !level.isLoaded(next)) continue;
                if (!(level.getBlockEntity(next) instanceof MachineEntity node) || node.isRemoved()) continue;
                var spec = node.spec();
                if (spec != null && (spec.id().equals("phase_pipe_planck") || spec.id().equals("universal_pipe_planck"))) {
                    if (visited.size() <= 512 && visited.add(next)) queue.add(next);
                    continue;
                }
                if (pos.equals(origin) || node == source || mode(level,node) != Mode.SINK) continue;
                if (!compatible(source,node)) { reason = "dense_owner"; continue; }
                if (node.dense.funded() || !node.dense.fits(batch)) { reason = "dense_full"; continue; }
                var target = next.south();
                if (!level.isLoaded(target) || !(level.getBlockEntity(target) instanceof MachineEntity seed)
                        || seed.station() != UNIVERSE || seed.growth != 4 || seed.awakened || !compatible(node,seed)) {
                    reason = "dense_seed";
                    continue;
                }
                if (!execute) return new Result("dense_send");
                var after = node.dense.receive(batch);
                source.dense = source.dense.sent();
                node.dense = after;
                source.setChanged();
                node.setChanged();
                return new Result("success");
            }
        }
        return new Result(reason);
    }

    private static Result awaken(ServerLevel level, MachineEntity loom, int signal, boolean execute) {
        var pos = loom.getBlockPos();
        if (!(level.getBlockEntity(pos.south()) instanceof MachineEntity seed)
                || seed.station() != UNIVERSE || seed.growth != 4) return new Result("dense_seed");
        if (seed.awakened) return new Result("dense_done");
        if (!compatible(loom,seed)) return new Result("dense_owner");
        if (!loom.dense.funded()) return new Result("dense_low");
        if (signal != 15) return new Result("dense_signal");
        if (!execute) return new Result("dense_ready");
        loom.dense = loom.dense.pay();
        seed.awakened = true;
        seed.setChanged();
        loom.setChanged();
        var quest = level.getServer().getAdvancements().get(ModIds.key("frontier/awakening"));
        if (quest != null) for (var player : level.players())
            if (player.blockPosition().closerThan(pos,48)) player.getAdvancements().award(quest,"awaken");
        return new Result("success");
    }
}
