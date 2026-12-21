package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

final class FieldProbe extends Block {
    FieldProbe(Properties properties) {
        super(properties.noOcclusion().strength(5, 12).requiresCorrectToolForDrops().lightLevel(state -> 11));
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, net.minecraft.core.Direction direction) {
        return CosmicRig.feedback(level, pos);
    }
}
