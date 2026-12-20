package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.EXTENDED;

final class TransmitterBlock extends NeighborMachine {
    TransmitterBlock(Properties properties, Technology.Spec spec) {
        super(properties, spec);
        registerDefaultState(defaultBlockState().setValue(EXTENDED, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EXTENDED);
    }

    @Override
    BlockState connect(BlockState state, Direction side, BlockState other, LevelReader level, BlockPos pos) {
        return side == Direction.UP ? state.setValue(EXTENDED, other.isAir()) : state;
    }
}
