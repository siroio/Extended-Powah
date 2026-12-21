package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.UnaryOperator;

import static dev.extendedpowah.Technology.Medium.*;

final class ConduitBlock extends NeighborMachine {
    private static final TagKey<Block> ITEM_PIPES = connections("item");
    private static final TagKey<Block> FLUID_PIPES = connections("fluid");
    private static final TagKey<Block> POWER_CABLES = connections("power");
    private static final Direction[] SIDES = Direction.values();
    private static final VoxelShape[] SHAPES = shapes();

    private static TagKey<Block> connections(String medium) {
        return TagKey.create(Registries.BLOCK, ModIds.key("connects/" + medium));
    }

    ConduitBlock(Properties properties, Technology.Spec spec) {
        super(properties.forceSolidOn(), spec);
        var state = defaultBlockState();
        for (var side : SIDES) state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        for (var side : SIDES) builder.add(PipeBlock.PROPERTY_BY_DIRECTION.get(side));
    }

    @Override
    BlockState connect(BlockState state, Direction side, BlockState other, LevelReader level, BlockPos pos) {
        return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), joins(other, level, pos, side));
    }

    private boolean joins(BlockState other, LevelReader level, BlockPos pos, Direction side) {
        if (other.getBlock() instanceof ConduitBlock neighbor) {
            for (var medium : Technology.Medium.values())
                if (spec.carries(medium) && neighbor.spec.carries(medium)) return true;
            return false;
        }
        if (other.is(ExtendedPowah.PIPE.get())) return spec.carries(POWER) || spec.carries(QUARKS);
        if (other.getBlock() instanceof MachineBlock machine) {
            if (machine.spec != null && machine.spec.line().bulkFluid()) return spec.carries(FLUID);
            if (machine instanceof LineBlock line && (line.station == Beamline.Station.VAULT
                    || line.station == Beamline.Station.FIELD_CELL || line.station == Beamline.Station.PEDESTAL))
                return spec.carries(ITEM) && line.station != Beamline.Station.FIELD_CELL;
            if (spec.carries(POWER)) return true;
            if (spec.carries(ITEM) && hasPort(level, pos, side.getOpposite(), spec)) return true;
            if (spec.carries(FLUID) && (machine.spec != null && machine.spec.family().equals("thermo_generator")
                    || machine instanceof LineBlock line && line.station == Beamline.Station.CRYOSTAT)) return true;
            return spec.carries(QUARKS) && (machine.spec == null || machine.isCollector() || machine.isPress()
                    || machine.spec.kind().equals("storage") || machine.spec.family().equals("ender_gate"));
        }
        if (other.isAir()) return false;
        if (spec.carries(POWER) && other.is(owmii.powah.block.Blcks.ENERGIZING_ORB.get())) return true;
        var face = side.getOpposite();
        if (hasPort(level, pos, face, spec)) return true;
        var connected = PipeBlock.PROPERTY_BY_DIRECTION.get(face);
        if (other.hasProperty(connected) && !other.getValue(connected)) return false;
        return spec.carries(ITEM) && other.is(ITEM_PIPES)
                || spec.carries(FLUID) && other.is(FLUID_PIPES)
                || spec.carries(POWER) && other.is(POWER_CABLES);
    }

    private static VoxelShape[] shapes() {
        var shapes = new VoxelShape[64];
        for (int mask = 0; mask < shapes.length; mask++) {
            var shape = box(5.5,5.5,5.5,10.5,10.5,10.5);
            for (var side : SIDES) {
                if ((mask & 1 << side.ordinal()) == 0) continue;
                shape = Shapes.or(shape, box(side == Direction.WEST ? 0 : 6.5, side == Direction.DOWN ? 0 : 6.5,
                        side == Direction.NORTH ? 0 : 6.5, side == Direction.EAST ? 16 : 9.5,
                        side == Direction.UP ? 16 : 9.5, side == Direction.SOUTH ? 16 : 9.5));
            }
            shapes[mask] = shape;
        }
        return shapes;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int mask = 0;
        for (var side : SIDES) if (state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side))) mask |= 1 << side.ordinal();
        return SHAPES[mask];
    }

    private BlockState transform(BlockState state, UnaryOperator<Direction> change) {
        var next = state;
        var properties = PipeBlock.PROPERTY_BY_DIRECTION;
        for (var side : SIDES) next = next.setValue(properties.get(change.apply(side)), state.getValue(properties.get(side)));
        return next;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return transform(state, rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return transform(state, mirror::mirror);
    }
}
