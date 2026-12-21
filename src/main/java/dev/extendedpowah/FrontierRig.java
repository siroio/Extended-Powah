package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

final class FrontierRig {
    record Check(String error, BlockPos fault, List<MachineEntity> cells) {}
    record Dial(int n, int e, int s, int w) {
        Frontier.Reading reading(Frontier line) { return line.measure(n, e, s, w); }
        Beamline.Process process(Frontier line) { return line.resolve(n, e, s, w); }
    }

    static Dial dial(Level level, BlockPos center) {
        return new Dial(signal(level, center.north(4)), signal(level, center.east(4)),
                signal(level, center.south(4)), signal(level, center.west(4)));
    }

    private static int signal(Level level, BlockPos pos) {
        for (var side : PhaseStation.SIDES)
            if (!level.isLoaded(pos.relative(side))) return 0;
        return level.getBestNeighborSignal(pos);
    }

    static Check inspect(Level level, BlockPos center, Frontier line) {
        return scan(level, center, line, false);
    }

    static boolean showHull(Level level, BlockPos center, Frontier line, boolean confirmed) {
        return scan(level, center, line, confirmed).error() == null;
    }

    private static Check scan(Level level, BlockPos center, Frontier line, boolean allowUnloaded) {
        var banks = new ArrayList<MachineEntity>(4);
        var pos = new BlockPos.MutableBlockPos();
        for (var part : line.frame.parts()) {
            var point = part.point();
            pos.set(center.getX() + point.x(), center.getY() + point.y(), center.getZ() + point.z());
            if (!level.isLoaded(pos)) {
                if (allowUnloaded) continue;
                return new Check("unloaded", pos.immutable(), List.of());
            }
            var state = level.getBlockState(pos);
            boolean ok = switch (part.kind()) {
                case IRON -> state.is(Blocks.IRON_BLOCK);
                case LAMP -> state.is(Blocks.REDSTONE_LAMP);
                case COIL -> matches(state, "magnetic_coil", line.tier - 1);
                case CELL -> matches(state, "energy_cell", line.tier - 1)
                        && level.getBlockEntity(pos) instanceof MachineEntity cell && banks.add(cell);
            };
            if (!ok) return new Check(part.kind().name().toLowerCase(java.util.Locale.ROOT), pos.immutable(), List.of());
        }
        return new Check(null, null, banks);
    }

    private static boolean matches(BlockState state, String family, int minimum) {
        var spec = ExtendedPowah.spec(state.getBlock());
        return spec != null && spec.family().equals(family) && spec.tier() >= minimum;
    }
}
