package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import java.util.List;

final class BeamOptics {
    private static final List<Direction> ARMS = List.of(Direction.WEST, Direction.UP, Direction.EAST);
    static final int MAX_SPAN = 128;
    static final int MAX_OFFSET = 64;

    record Arm(int reach, int phase, int lens) {}
    record Layout(int span, Arm west, Arm up, Arm east) {
        Beamline.Process product() { return Beamline.tune(west.phase, up.phase, east.phase); }
    }
    record Scan(Layout layout, BlockPos fault, String problem) {
        Scan(BlockPos fault, String problem) { this(null, fault, problem); }
    }

    static Scan trace(Level level, BlockPos origin) {
        var arms = new Arm[3];
        int span = 0;
        for (int i = 0; i < arms.length; i++) {
            var axis = ARMS.get(i);
            int reach = 1;
            while (reach <= MAX_OFFSET) {
                var pos = origin.relative(axis, reach);
                if (!level.isLoaded(pos)) return new Scan(pos, "unloaded");
                if (!level.isEmptyBlock(pos)) break;
                reach++;
            }
            var near = origin.relative(axis, reach);
            if (reach < 2 || reach > MAX_OFFSET || !level.getBlockState(near).is(ExtendedPowah.PRISM.get()))
                return new Scan(near, "prism");
            int lens = 0, lensOffset = 0;
            int length = 1;
            for (; length <= MAX_SPAN; length++) {
                var pos = near.south(length);
                if (!level.isLoaded(pos)) return new Scan(pos, "unloaded");
                var state = level.getBlockState(pos);
                if (state.isAir()) continue;
                if (state.is(ExtendedPowah.PRISM.get())) break;
                var spec = ExtendedPowah.spec(state.getBlock());
                if (lens != 0 || spec == null || !spec.family().equals("crystal_block")) return new Scan(pos, "obstruction");
                lens = spec.tier();
                lensOffset = length;
            }
            var far = near.south(length);
            if (length < 8 || length > MAX_SPAN || (span != 0 && length != span)) return new Scan(far, "span");
            if (lens == 0) return new Scan(near, "lens");
            span = length;
            var end = origin.south(span);
            for (int n = 1; n < reach; n++) {
                var pos = end.relative(axis, n);
                if (!level.isLoaded(pos)) return new Scan(pos, "unloaded");
                if (!level.isEmptyBlock(pos)) return new Scan(pos, "obstruction");
            }
            arms[i] = new Arm(reach, Beamline.phase(span, reach, lens, level.hasNeighborSignal(near),
                    level.hasNeighborSignal(far)), lensOffset);
        }
        var target = origin.south(span);
        if (!level.isLoaded(target)) return new Scan(target, "unloaded");
        if (!(level.getBlockState(target).getBlock() instanceof LineBlock line)
                || line.station != Beamline.Station.RECEIVER) return new Scan(target, "receiver");
        return new Scan(new Layout(span, arms[0], arms[1], arms[2]), null, null);
    }
}
