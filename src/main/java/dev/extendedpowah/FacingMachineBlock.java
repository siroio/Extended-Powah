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

import java.util.EnumMap;
import java.util.Map;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

final class FacingMachineBlock extends MachineBlock {
    private static final Map<String, Map<Direction, VoxelShape>> HOUSINGS = Map.of(
            "electric_smelter", rotations(Shapes.or(box(0, 0, 0, 16, 3, 16), box(1, 3, 1, 15, 13, 15),
                    box(3, 4, 0, 13, 12, 1), box(3, 13, 3, 13, 16, 13))),
            "impact_crusher", rotations(Shapes.or(box(0, 0, 0, 16, 4, 16), box(0, 4, 3, 3, 13, 14),
                    box(13, 4, 3, 16, 13, 14), box(3, 8, 2, 13, 13, 13), box(0, 13, 2, 16, 16, 14))),
            "rolling_mill", rotations(Shapes.or(box(0, 0, 0, 16, 3, 16), box(0, 3, 3, 16, 13, 13),
                    box(3, 7, 0, 13, 8, 3), box(4, 13, 6, 12, 16, 12))),
            "centrifuge", rotations(Shapes.or(box(1, 0, 1, 15, 4, 15), box(0, 4, 3, 16, 13, 13),
                    box(3, 4, 0, 13, 13, 16), box(4, 13, 4, 12, 16, 12))),
            "laser_etcher", rotations(Shapes.or(box(0, 0, 0, 16, 4, 16), box(3, 4, 11, 13, 16, 16),
                    box(4, 13, 3, 12, 16, 11), box(5, 10, 3, 11, 13, 9))));

    FacingMachineBlock(Properties properties, Technology.Spec spec) {
        super(properties, spec);
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(LIT, false));
    }

    private static Map<Direction, VoxelShape> rotations(VoxelShape shape) {
        var result = new EnumMap<Direction, VoxelShape>(Direction.class);
        for (var side : java.util.List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            result.put(side, shape);
            var next = Shapes.empty();
            for (var part : shape.toAabbs()) {
                next = Shapes.or(next, Shapes.box(1 - part.maxZ, part.minY, part.minX, 1 - part.minZ, part.maxY, part.maxX));
            }
            shape = next;
        }
        return result;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        var housing = HOUSINGS.get(spec.family());
        return housing == null ? super.getShape(state, level, pos, context) : housing.get(state.getValue(HORIZONTAL_FACING));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
    }
}
