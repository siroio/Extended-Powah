package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

final class MountedMachine extends MachineBlock {
    MountedMachine(Properties properties, Technology.Spec spec) {
        super(properties, spec);
        registerDefaultState(defaultBlockState().setValue(FACING, baseMounted() ? Direction.DOWN : Direction.NORTH));
    }

    private boolean baseMounted() {
        return spec.family().equals("energizing_orb") || spec.family().equals("energizing_rod");
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var facing = baseMounted() || spec.family().equals("ender_gate")
                ? context.getClickedFace().getOpposite() : context.getNearestLookingDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        var side = state.getValue(FACING);
        return switch (spec.family()) {
            case "energizing_orb" -> mount(side, 2.5, 14);
            case "energizing_rod" -> mount(side, 6, 9);
            case "ender_gate" -> mount(side, 5.75, 1.25);
            default -> Shapes.block();
        };
    }

    private static VoxelShape mount(Direction side, double inset, double height) {
        double end = 16 - inset;
        return switch (side) {
            case DOWN -> box(inset, 0, inset, end, height, end);
            case UP -> box(inset, 16 - height, inset, end, 16, end);
            case WEST -> box(0, inset, inset, height, end, end);
            case EAST -> box(16 - height, inset, inset, 16, end, end);
            case NORTH -> box(inset, inset, 0, end, end, height);
            case SOUTH -> box(inset, inset, 16 - height, end, end, 16);
        };
    }
}
