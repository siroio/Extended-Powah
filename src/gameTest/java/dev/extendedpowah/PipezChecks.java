package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import static dev.extendedpowah.TechnologyChecks.place;
import static java.math.BigInteger.*;

final class PipezChecks {
    static void verify(GameTestHelper helper) {
        if (!net.neoforged.fml.ModList.get().isLoaded("pipez")) return;
        var level = helper.getLevel();
        var iron = helper.absolutePos(new BlockPos(2, 315, 2));
        var water = iron.south(3);
        var power = iron.south(6);
        for (var pos : BlockPos.betweenClosed(iron.offset(-1, -1, -1), power.offset(5, 1, 1)))
            if (!level.getBlockState(pos).isAir()) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());

        String id = "minecraft:raw_iron";
        var vault = place(level, iron, "resource_vault");
        vault.vault.store(id, ONE, false);
        vault.sample = id;
        var stock = place(level, iron.east(4), "resource_vault");
        bridge(level, iron, "item_pipe");

        var tank = place(level, water, "quantum_fluid_tank");
        TransportProbe.fluid(level, water, Fluids.WATER, 100, false, false);
        var output = place(level, water.east(4), "quantum_fluid_tank");
        bridge(level, water, "fluid_pipe");

        var source = place(level, power, "energy_cell_graviton");
        level.setBlockAndUpdate(power.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        var sink = place(level, power.east(4), "energy_cell_graviton");
        source.grid.credit(new Flux(valueOf(50), ZERO));
        bridge(level, power, "energy_pipe");

        helper.runAfterDelay(28, () -> {
            helper.assertTrue(stock.vault.count(id).equals(ONE) && vault.vault.count(id).equals(ZERO),
                    "Pipez can pull and deliver iron through two separate item networks");
            helper.assertTrue(output.stock().amount() == 100 && tank.stock().amount() == 0,
                    "Pipez can pull and deliver water through two separate fluid networks");
            helper.assertTrue(sink.grid.stored().energy().equals(valueOf(50)) && source.grid.stored().energy().equals(ZERO),
                    "Pipez can pull and deliver FE through two separate power networks");
            for (var start : java.util.List.of(iron, water, power)) {
                TransportChecks.connected(helper, start.east(), Direction.EAST);
                TransportChecks.connected(helper, start.east(3), Direction.WEST);
            }
            System.out.println("Pipez item, fluid and energy transfers passed");
        });
    }

    private static void bridge(ServerLevel level, BlockPos start, String type) {
        var at = start.east(2);
        var pipe = ((BlockItem) MachineEntity.item("pipez:" + type)).getBlock();
        level.setBlockAndUpdate(at, pipe.defaultBlockState());
        place(level, at.west(), type.equals("energy_pipe") ? "energy_cable_graviton" : type + "_graviton");
        place(level, at.east(), "universal_pipe_graviton");
        try {
            pipe.getClass().getMethod("setExtracting", Level.class, BlockPos.class, Direction.class, boolean.class)
                    .invoke(pipe, level, at, Direction.WEST, true);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Cannot enable Pipez extraction", error);
        }
    }
}
