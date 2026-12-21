package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static dev.extendedpowah.FieldBank.Channel.NEGATIVE;
import static dev.extendedpowah.TechnologyChecks.place;

final class CosmicChecks {
    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var center = new BlockPos(0, 230, 0);
        for (int y = 1; y < 32; y++) level.setBlock(center.above(y), Blocks.AIR.defaultBlockState(), 2);
        for (var part : CosmicProgram.ALL)
            for (int x : CosmicProgram.SIDES) for (int z : CosmicProgram.SIDES)
                level.setBlock(center.offset(x * part.radius, part.radius / 2, z * part.radius), Blocks.AIR.defaultBlockState(), 2);
        for (var pos : java.util.List.of(center, center.below(), center.above(32)))
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        var device = place(level, center, "spacetime_controller");
        var player = GameTests.player(helper);
        var home = player.position();
        player.setPos(center.getCenter().add(0, 1, 0));
        var menu = new ConsoleMenu(24, player.getInventory(), device);
        helper.assertTrue(menu.readings.get(13) == -1 && !menu.clickMenuButton(player, 3),
                "A missing cell points down and the controller rejects unknown actions");
        var cell = place(level, center.below(), "field_cell");
        var bank = cell.fields;
        for (var channel : FieldBank.CHANNELS) if (channel != NEGATIVE) bank.receive(channel, 24);
        for (int x : CosmicProgram.SIDES) place(level, center.offset(4 * x, 0, 0), "field_probe");
        for (var recipe : CosmicProgram.ALL) {
            if (recipe != CosmicProgram.CASIMIR) helper.assertTrue(menu.clickMenuButton(player, 2), "Select next program");
            helper.assertTrue(device.program == recipe && LineOperations.run(level, device, false).fault() != null,
                    "Each higher program requires an additional frame");
            String part = switch (recipe) {
                case CASIMIR -> "vacuum_cavity";
                case STAR -> "neutron_reflector";
                case COSMOS -> "coherence_array";
            };
            int radius = recipe.radius;
            for (int x : CosmicProgram.SIDES) for (int z : CosmicProgram.SIDES)
                place(level, center.offset(x * radius, radius / 2, z * radius), part);
            if (recipe == CosmicProgram.COSMOS) {
                helper.assertTrue(LineOperations.run(level, device, false).status().equals("need_seed"), "The seed must be present");
                place(level, center.above(32), "universe_seed");
            }
            var input = device.inventory.input;
            var output = device.inventory.auxiliary;
            output.clearContent();
            for (int i = 0; i < recipe.inputs.size(); i++) input.setItem(i, ItemBatch.stack(recipe.inputs.get(i)));
            int before = bank.stored(FieldBank.Channel.DEGENERACY);
            if (recipe == CosmicProgram.CASIMIR) {
                bank.receive(NEGATIVE, FieldBank.CELL_LIMIT - 3);
                helper.assertTrue(LineOperations.run(level, device, true).status().equals("negative_full")
                        && bank.stored(FieldBank.Channel.DEGENERACY) == before && !input.isEmpty(),
                        "Extraction needs room for all four negative units");
                bank.debit(NEGATIVE, bank.stored(NEGATIVE));
            }
            for (int side : CosmicProgram.SIDES) {
                var probe = CosmicRig.probe(center, side);
                level.setBlock(probe.north(2), Blocks.STONE.defaultBlockState(), 2);
                level.setBlock(probe.north(2).above(), Blocks.REDSTONE_WIRE.defaultBlockState(), 2);
            }
            helper.assertTrue(LineOperations.run(level, device, true).status().equals("feedback") && !input.isEmpty(),
                    "Mismatched signals do not consume ingredients");
            for (int side : CosmicProgram.SIDES) {
                var probe = CosmicRig.probe(center, side);
                int value = CosmicRig.feedback(level, probe);
                helper.assertTrue(value > 0 && value <= 15, "Probes emit comparator-safe signals");
                level.setBlock(probe.north(2).above(), Blocks.REDSTONE_WIRE.defaultBlockState()
                        .setValue(BlockStateProperties.POWER, value), 2);
            }
            var result = LineOperations.run(level, device, true);
            helper.assertTrue(result.status().equals("power"), "A valid rig still needs FE and Q " + recipe + " " + result
                    + " west " + CosmicRig.actual(level, center, -1) + "/" + recipe.target(bank,-1)
                    + " east " + CosmicRig.actual(level, center, 1) + "/" + recipe.target(bank,1));
            if (recipe == CosmicProgram.COSMOS) {
                var seed = (MachineEntity) level.getBlockEntity(center.above(32));
                for (int y = 1; y < 32; y++)
                    level.setBlock(center.above(y), ExtendedPowah.PIPE.get().defaultBlockState(), 2);
                LineOperations.run(level, seed, true);
                PipeNetwork.push(level, seed);
                PipeNetwork.push(level, seed);
                helper.assertTrue(device.grid.stored().equals(recipe.cost)
                        && seed.grid.stored().equals(Beamline.flux(1000).minus(recipe.cost)),
                        "The seed supplies exactly one operation and retains its unused FE and quarks");
            } else device.grid.credit(recipe.cost);
            for (int i = 0; i < output.getContainerSize(); i++) output.setItem(i, new ItemStack(Items.STONE, 64));
            helper.assertTrue(LineOperations.run(level, device, true).status().equals("full") && bank.stored(FieldBank.Channel.DEGENERACY) == before
                    && device.grid.stored().equals(recipe.cost) && !input.isEmpty(), "Output blockage is atomic across all resources");
            output.clearContent();
            helper.assertTrue(menu.clickMenuButton(player, 1) && menu.program() == recipe && menu.readings.get(18) == before
                    && menu.readings.get(15) == menu.readings.get(24) && menu.readings.get(16) == menu.readings.get(25)
                    && device.grid.stored().equals(recipe.cost), "The screen previews both live and target values without spending");
            helper.assertTrue(menu.clickMenuButton(player, 0) && input.isEmpty() && device.grid.stored().equals(Flux.EMPTY)
                    && ItemStack.matches(output.getItem(0), ItemBatch.stack(recipe.product))
                    && bank.stored(FieldBank.Channel.DEGENERACY) == before - recipe.required(FieldBank.Channel.DEGENERACY),
                    "A matched program spends each input exactly once " + recipe);
            helper.assertTrue(bank.stored(NEGATIVE) == switch (recipe) { case CASIMIR -> 4; case STAR -> 3; case COSMOS -> 0; },
                    "Casimir extraction funds both higher programs");
        }
        var state = device.contents();
        device.program = CosmicProgram.CASIMIR;
        device.loadState(state);
        helper.assertTrue(device.program == CosmicProgram.COSMOS, "Program survives reload");
        player.setPos(home);
    }
}
