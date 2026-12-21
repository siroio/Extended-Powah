package dev.extendedpowah;

import dev.extendedpowah.Beamline.Process;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static dev.extendedpowah.TechnologyChecks.place;

final class TraceChecks {
    static void verify(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        helper.assertTrue(GameTests.hasRecipe(helper, "particle_recombiner"), "Recombiner must have a Powah orb recipe");
        var machine = place(level, pos, "particle_recombiner");
        var input = machine.inventory.input;
        var output = machine.inventory.auxiliary;
        for (var recipe : LineUpgrade.ROUTES) {
            int i = 0;
            for (var part : recipe.inputs) input.setItem(i++, ItemBatch.stack(part));
            helper.assertTrue(LineOperations.run(level, machine, true).status().equals("power") && !input.isEmpty(),
                    "No unpowered recovery " + recipe);
            machine.grid.credit(recipe.cost);
            var preview = LineOperations.run(level, machine, false);
            helper.assertTrue(preview.status().equals("ready") && preview.process() == recipe && output.isEmpty()
                    && !input.isEmpty() && machine.grid.stored().equals(recipe.cost), "Inspect " + recipe);
            for (int j = recipe.outputs.size() - 1; j < output.getContainerSize(); j++)
                output.setItem(j, ItemBatch.stack(new Beamline.Part("quantum_alloy", 64)));
            helper.assertTrue(LineOperations.run(level, machine, true).status().equals("full")
                    && machine.grid.stored().equals(recipe.cost) && !input.isEmpty(), "All co-products must fit " + recipe);
            output.clearContent();
            var result = LineOperations.run(level, machine, true);
            helper.assertTrue(result.status().equals("success") && input.isEmpty()
                    && machine.grid.stored().equals(Flux.EMPTY), "Exact bill " + recipe);
            for (int j = 0; j < recipe.outputs.size(); j++) {
                var product = recipe.outputs.get(j);
                helper.assertTrue(output.getItem(j).is(ItemBatch.stack(product).getItem())
                        && output.getItem(j).getCount() == product.count(), "Product " + product.id());
            }
            output.clearContent();
        }

        int i = 0;
        for (var part : Process.REFRACT.inputs) input.setItem(i++, ItemBatch.stack(part));
        for (var part : Process.RESOLVE.inputs) input.setItem(i++, ItemBatch.stack(part));
        var total = Process.REFRACT.cost.plus(Process.RESOLVE.cost);
        machine.grid.credit(total);
        helper.assertTrue(LineOperations.run(level, machine, true).status().equals("ambiguous")
                && output.isEmpty() && machine.grid.stored().equals(total), "Automatic selection must preserve mixed stock");
        level.setBlock(pos.above(), Blocks.REDSTONE_WIRE.defaultBlockState(), 2);
        level.setBlock(pos.above(), Blocks.REDSTONE_WIRE.defaultBlockState().setValue(BlockStateProperties.POWER, 2), 2);
        helper.assertTrue(level.getBestNeighborSignal(pos) == 2, "Signal 2 must reach the controller");
        var second = LineOperations.run(level, machine, true);
        helper.assertTrue(second.process() == Process.RESOLVE
                && output.getItem(2).getCount() == 2 && machine.grid.stored().equals(Process.REFRACT.cost),
                "Signal 2 must select spectra " + second);
        helper.assertTrue(LineOperations.run(level, machine, true).status().equals("ingredients")
                && !input.isEmpty(), "A locked route must never fall back to a different recipe");
        output.clearContent();
        place(level, pos.above(), "vacuum_cavity");
        level.setBlockAndUpdate(pos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        var ticker = machine.block().getTicker(level, machine.getBlockState(), ExtendedPowah.MACHINE.get());
        ticker.tick(level, pos, machine.getBlockState(), machine);
        helper.assertTrue(input.isEmpty() && output.getItem(0).getCount() == 8 && output.getItem(1).getCount() == 4
                && machine.grid.stored().equals(Flux.EMPTY), "Automatic recovery with a vacuum cavity");
        var saved = machine.inventory.snapshot();
        machine.inventory.clearContent();
        machine.inventory.restore(saved);
        helper.assertTrue(output.getItem(1).getCount() == 4, "Recovered products must survive inventory reload");
        output.clearContent();
        i = 0;
        for (var part : Process.CAVITY.inputs) input.setItem(i++, ItemBatch.stack(part));
        machine.grid.credit(Process.CAVITY.cost);
        LineOperations.run(level, machine, true);
        helper.assertTrue(output.getItem(0).getCount() == 1, "No upgrade may amplify its own manufacture");
        level.setBlockAndUpdate(pos.west(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        var separator = place(level, pos, "pair_separator");
        place(level, pos.above(), "pair_trap");
        i = 0;
        for (var part : Process.SEPARATE.inputs) separator.inventory.input.setItem(i++, ItemBatch.stack(part));
        separator.grid.credit(Process.SEPARATE.cost);
        LineOperations.run(level, separator, true);
        var pairs = separator.inventory.auxiliary;
        helper.assertTrue(pairs.getItem(0).getCount() == 48 && pairs.getItem(1).getCount() == 48
                && pairs.getItem(2).getCount() == 1, "Pair recovery must not duplicate cartridges");
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }
}
