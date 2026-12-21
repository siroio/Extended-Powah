package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

import static dev.extendedpowah.TechnologyChecks.place;

final class FlowChecks {
    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 270, 3));
        var chamber = BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 2, 1));
        for (var at : chamber) level.setBlockAndUpdate(at, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        for (var source : List.of(pos.north(), pos.above())) {
            for (var fluid : List.of(Blocks.WATER, Blocks.LAVA)) {
                level.setBlockAndUpdate(source, fluid.defaultBlockState());
                GameTests.tickFluid(helper, source);
                helper.assertTrue(level.getBlockState(pos).is(fluid), "Open test channel carries " + fluid);
                level.setBlockAndUpdate(source, Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }

        place(level, pos.west(), "universal_pipe_graviton");
        place(level, pos.east(), "universal_pipe_graviton");
        var receiver = place(level, pos.east(2), "energy_cell_graviton");
        for (var spec : Technology.ALL) {
            if (!spec.kind().equals("pipe")) continue;
            var cable = place(level, pos, spec.id());
            cable.tick(level);
            var connected = cable.getBlockState();
            helper.assertTrue(connected.getValue(BlockStateProperties.WEST) && connected.getValue(BlockStateProperties.EAST),
                    "Both ends connected before exposure " + spec.id());
            for (var source : List.of(pos.north(), pos.above())) {
                for (var fluid : List.of(Blocks.WATER, Blocks.LAVA)) {
                    level.setBlockAndUpdate(source, fluid.defaultBlockState());
                    GameTests.tickFluid(helper, source);
                    helper.assertTrue(level.getBlockEntity(pos) == cable && !cable.isRemoved()
                            && level.getBlockState(pos).equals(connected),
                            spec.id() + " survives " + fluid + (source.equals(pos.above()) ? " from above" : " from the side"));
                    level.setBlockAndUpdate(source, Blocks.STONE.defaultBlockState());
                }
            }
            if (spec.carries(Technology.Medium.POWER)) {
                var before = receiver.grid.stored().energy();
                helper.assertTrue(EnergyProbe.insert(level, pos.west(), Direction.WEST, 64, false) == 64
                        && receiver.grid.stored().energy().subtract(before).intValueExact() == 64,
                        spec.id() + " still carries FE after exposure");
            }
        }
        for (var at : chamber) level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
    }
}
