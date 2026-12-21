package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.math.BigInteger;
import java.util.ArrayList;

import static dev.extendedpowah.TechnologyChecks.place;

final class FrontierChecks {
    private static final int[][] INPUTS = {
            {8, 4, 3, 1},
            {1, 12, 9, 5},
            {9, 7, 10, 2},
            {8, 6, 5, 3},
            {5, 7, 13, 1},
            {14, 5, 1, 9},
            {10, 3, 9, 8},
            {4, 11, 7, 13},
            {14, 8, 7, 12},
            {8, 4, 2, 1},
            {1, 3, 6, 12},
            {12, 8, 5, 2},
            {3, 6, 7, 9},
            {8, 5, 14, 2},
            {9, 1, 11, 15},
            {15, 11, 13, 7}
    };

    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var center = new BlockPos(0, 194, 0);
        int route = 0;
        for (var line : Frontier.values()) {
            var machine = place(level, center, line.station.id);
            var vault = place(level, center.west(), "resource_vault").vault;
            var cells = new ArrayList<MachineEntity>();
            BlockPos sample = null;
            for (var part : line.frame.parts()) {
                var p = part.point();
                var pos = center.offset(p.x(), p.y(), p.z());
                switch (part.kind()) {
                    case IRON -> {
                        level.setBlock(pos, Blocks.IRON_BLOCK.defaultBlockState(), 2);
                        sample = pos;
                    }
                    case COIL -> place(level, pos, "magnetic_coil_" + line.previous());
                    case CELL -> cells.add(place(level, pos, "energy_cell_" + line.previous()));
                    case LAMP -> level.setBlock(pos, Blocks.REDSTONE_LAMP.defaultBlockState(), 2);
                }
            }
            helper.assertTrue(FrontierRig.showHull(level, center, line, false), "Complete facility has a casing " + line);
            boolean boosted = line.tier >= 8;
            if (boosted) place(level, center.above(), "coherence_array");
            for (var run : line.runs) {
                var recipe = run.recipe();
                var plan = Stellar.from(recipe);
                var source = machine.inventory.input;
                var output = machine.inventory.auxiliary;
                int i = 0;
                for (var input : recipe.inputs) source.setItem(i++, ItemBatch.stack(input));
                machine.grid.credit(recipe.cost);
                tune(level, center, new int[4]);
                helper.assertTrue(LineOperations.run(level, machine, true).status().equals("detuned"),
                        "Silence must not consume inputs for " + recipe);
                tune(level, center, INPUTS[route++]);
                level.setBlock(sample, Blocks.AIR.defaultBlockState(), 2);
                helper.assertTrue(!FrontierRig.showHull(level, center, line, true),
                        "A missing loaded rail hides even a previously completed facility " + line);
                var broken = LineOperations.run(level, machine, true);
                helper.assertTrue(sample.equals(broken.fault()) && broken.status().equals("iron"),
                        "A single missing rail needs an exact diagnostic for " + recipe + " " + broken);
                level.setBlock(sample, Blocks.IRON_BLOCK.defaultBlockState(), 2);
                for (var cell : cells.subList(0, 3)) cell.grid.credit(recipe.cost);
                helper.assertTrue(LineOperations.run(level, machine, true).status().equals("bank")
                        && machine.grid.stored().equals(recipe.cost) && !source.isEmpty(), "Only three charged banks " + recipe);
                cells.getLast().grid.credit(recipe.cost);
                for (i = 0; i < output.getContainerSize(); i++)
                    output.setItem(i, ItemBatch.stack(new Beamline.Part("quantum_alloy", 64)));
                helper.assertTrue(LineOperations.run(level, machine, true).status().equals("full"), "Full output " + recipe);
                output.clearContent();
                if (recipe.outputs.size() == 2) {
                    for (i = 1; i < output.getContainerSize(); i++)
                        output.setItem(i, ItemBatch.stack(new Beamline.Part("quantum_alloy", 64)));
                    helper.assertTrue(LineOperations.run(level, machine, true).status().equals("full")
                            && output.getItem(0).isEmpty() && machine.delivery.plan() == null && !source.isEmpty()
                            && cells.stream().allMatch(c -> c.grid.stored().equals(recipe.cost)),
                            "No partial payout when only the primary fits " + recipe);
                    output.clearContent();
                }
                if (plan != null) {
                    var first = plan.parts.getFirst();
                    vault.store(first.item(), BigInteger.ONE, false);
                    helper.assertTrue(LineOperations.run(level, machine, true).status().equals("awaiting"), "Await real stock");
                    var saved = machine.contents();
                    machine.delivery.clear();
                    machine.loadState(saved);
                    helper.assertTrue(machine.delivery.received(first).equals(BigInteger.ONE), "Persist partial shipment");
                    tune(level, center, INPUTS[(line.tier - 6) * 3]);
                    helper.assertTrue(LineOperations.run(level, machine, true).status().equals("locked"), "No recipe swapping");
                    tune(level, center, INPUTS[route - 1]);
                    for (var part : plan.parts) vault.store(part.item(), machine.delivery.missing(part), false);
                }
                LineOperations.run(level, machine, false);
                helper.assertTrue(output.isEmpty() && !source.isEmpty() && cells.stream().allMatch(c -> c.grid.stored().equals(recipe.cost)),
                        "Inspection must not debit " + recipe);
                var result = LineOperations.run(level, machine, true);
                var product = recipe.outputs.getFirst();
                int factor = boosted && recipe != Beamline.Process.GENESIS ? 2 : 1;
                if (recipe.outputs.size() == 2) {
                    var trace = recipe.outputs.getLast();
                    helper.assertTrue(output.getItem(1).is(ItemBatch.stack(trace).getItem())
                            && output.getItem(1).getCount() == 1, "Exactly one trace " + trace);
                }
                helper.assertTrue(result.status().equals("success") && source.isEmpty()
                        && output.getItem(0).is(ItemBatch.stack(product).getItem()) && output.getItem(0).getCount() == product.count() * factor
                        && machine.grid.stored().equals(Flux.EMPTY) && cells.stream().allMatch(c -> c.grid.stored().equals(Flux.EMPTY)),
                        "Expected exact inputs and five independent payments for " + recipe + " " + result);
                if (plan != null) for (var part : plan.parts)
                    helper.assertTrue(vault.take(part.item(), BigInteger.ONE).signum() == 0, "Bulk invoice is real");
                output.clearContent();
            }
            for (var part : line.frame.parts()) {
                var p = part.point();
                var pos = center.offset(p.x(), p.y(), p.z());
                if (part.kind() == Megastructure.Kind.LAMP) level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), 2);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
            if (boosted) level.setBlockAndUpdate(center.above(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(center.west(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
        }
        TraceChecks.verify(helper, center);
        FieldGearChecks.verify(helper);
        var seed = place(level, center, "universe_seed");
        for (int i = 0; i < 10; i++) LineOperations.run(level, seed, true);
        helper.assertTrue(seed.grid.stored().equals(Beamline.flux(1000)), "Idle seed carries at most one pulse");
        level.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
    }

    private static void tune(ServerLevel level, BlockPos center, int[] signals) {
        for (int i = 0; i < 4; i++) {
            var pos = center.relative(PhaseStation.SIDES.get(i), 4).above();
            level.setBlock(pos, Blocks.REDSTONE_WIRE.defaultBlockState().setValue(BlockStateProperties.POWER, signals[i]), 2);
        }
    }
}
