package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ScheduledTickAccess;

abstract class NeighborMachine extends MachineBlock {
    NeighborMachine(Properties properties, Technology.Spec spec) {
        super(properties, spec);
    }

    abstract BlockState connect(BlockState state, Direction side, BlockState other, LevelReader level, BlockPos pos);

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction side, BlockPos adjacent, BlockState other, RandomSource random) {
        return connect(state, side, other, level, adjacent);
    }

    static boolean hasPort(LevelReader reader, BlockPos pos, Direction face, Technology.Spec pipe) {
        if (!(reader instanceof Level level) || !level.isLoaded(pos)) return false;
        return pipe.carries(Technology.Medium.ITEM) && level.getCapability(Capabilities.Item.BLOCK, pos, face) != null
                || pipe.carries(Technology.Medium.FLUID) && level.getCapability(Capabilities.Fluid.BLOCK, pos, face) != null
                || pipe.carries(Technology.Medium.POWER) && level.getCapability(Capabilities.Energy.BLOCK, pos, face) != null;
    }
}
