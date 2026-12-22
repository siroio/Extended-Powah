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
            int before = bank.stored(FieldBank.Channel.DEGENERACY).intValueExact();
            if (recipe == CosmicProgram.CASIMIR) {
                bank.receive(NEGATIVE, FieldBank.CELL_LIMIT - 3);
                helper.assertTrue(LineOperations.run(level, device, true).status().equals("negative_full")
                        && bank.stored(FieldBank.Channel.DEGENERACY).intValueExact() == before && !input.isEmpty(),
                        "Extraction needs room for all four negative units");
                bank.debit(NEGATIVE, bank.stored(NEGATIVE).intValueExact());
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
            helper.assertTrue(LineOperations.run(level, device, true).status().equals("full") && bank.stored(FieldBank.Channel.DEGENERACY).intValueExact() == before
                    && device.grid.stored().equals(recipe.cost) && !input.isEmpty(), "Output blockage is atomic across all resources");
            output.clearContent();
            helper.assertTrue(menu.clickMenuButton(player, 1) && menu.program() == recipe && menu.readings.get(18) == before
                    && menu.readings.get(15) == menu.readings.get(24) && menu.readings.get(16) == menu.readings.get(25)
                    && device.grid.stored().equals(recipe.cost), "The screen previews both live and target values without spending");
            helper.assertTrue(menu.clickMenuButton(player, 0) && input.isEmpty() && device.grid.stored().equals(Flux.EMPTY)
                    && ItemStack.matches(output.getItem(0), ItemBatch.stack(recipe.product))
                    && bank.stored(FieldBank.Channel.DEGENERACY).intValueExact() == before - recipe.required(FieldBank.Channel.DEGENERACY).intValueExact(),
                    "A matched program spends each input exactly once " + recipe);
            helper.assertTrue(bank.stored(NEGATIVE).intValueExact() == switch (recipe) { case CASIMIR -> 4; case STAR -> 3; case COSMOS -> 0; },
                    "Casimir extraction funds both higher programs");
        }
        var state = device.contents();
        device.program = CosmicProgram.CASIMIR;
        device.loadState(state);
        helper.assertTrue(device.program == CosmicProgram.COSMOS, "Program survives reload");
        player.setPos(home);
        verifyStar(helper, player);
    }

    private static void verifyStar(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player) {
        var center = new BlockPos(0, 154, 0);
        var world = helper.getLevel();
        var ordinary = place(world, center, "pulsar_core");
        ordinary.inventory.input.setItem(0, ItemBatch.stack(new Beamline.Part("stellar_nucleus")));
        helper.assertTrue(LineOperations.run(world, ordinary, true).status().equals("star_dimension")
                && !ordinary.inventory.input.isEmpty(), "An artificial star can only ignite inside the artificial universe");
        var cosmos = world.getServer().getLevel(QuantumTravel.COSMOS);
        for (var id : java.util.List.of("field_cell", "casimir_plate", "stellar_nucleus", "cosmic_anchor",
                "artificial_universe", "artificial_star"))
            helper.assertTrue(world.getServer().getAdvancements().get(ModIds.key("frontier/" + id)) != null,
                    "Server loads the " + id + " quest");
        QuantumTravel.useKey(player, true);
        var quests = world.getServer().getAdvancements();
        var travel = quests.get(ModIds.key("frontier/artificial_universe"));
        var ignition = quests.get(ModIds.key("frontier/artificial_star"));
        helper.assertTrue(player.level() == cosmos && player.getAdvancements().getOrStartProgress(travel).isDone(),
                "Entering the artificial universe completes the arrival quest");
        player.setPos(center.above().getCenter());
        for (var pos : java.util.List.of(center, center.below(), center.east(), center.east(2), center.east().north()))
            cosmos.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        var star = place(cosmos, center, "pulsar_core");
        var input = star.inventory.input;
        input.setItem(0, ItemBatch.stack(new Beamline.Part("stellar_nucleus")));
        input.setItem(1, ItemBatch.stack(new Beamline.Part("neutron_lamella", 8)));
        input.setItem(2, ItemBatch.stack(new Beamline.Part("quark_plasma", 8)));
        helper.assertTrue(LineOperations.run(cosmos, star, true).status().equals("need_field_cell"), "Star requires a cell");
        var bank = place(cosmos, center.below(), "field_cell").fields;
        for (var channel : ArtificialStar.FIELDS) bank.receive(channel, 4);
        for (int x : CosmicProgram.SIDES) for (int z : CosmicProgram.SIDES) {
            place(cosmos, center.offset(24 * x, -12, 24 * z), "neutron_reflector");
            place(cosmos, center.offset(24 * x, 12, 24 * z), "coherence_array");
        }
        var corner = center.offset(24, 12, 24);
        cosmos.setBlock(corner, Blocks.AIR.defaultBlockState(), 2);
        helper.assertTrue(corner.equals(LineOperations.run(cosmos, star, true).fault()), "The missing star corner is pinpointed");
        place(cosmos, corner, "coherence_array");
        bank.debit(FieldBank.Channel.GRAVITY, 1);
        helper.assertTrue(LineOperations.run(cosmos, star, true).status().equals("star_fields")
                && input.getItem(1).getCount() == 8, "A single missing field unit blocks ignition without consuming fuel");
        bank.receive(FieldBank.Channel.GRAVITY, 1);
        bank.receive(NEGATIVE, bank.capacity.subtract(java.math.BigInteger.valueOf(7)));
        helper.assertTrue(LineOperations.run(cosmos, star, true).status().equals("star_full"),
                "Ignition needs room for all eight units of negative energy");
        bank.debit(NEGATIVE, bank.stored(NEGATIVE).intValueExact());
        helper.assertTrue(LineOperations.run(cosmos, star, false).status().equals("ready")
                && star.grid.stored().equals(Flux.EMPTY) && bank.stored(NEGATIVE).intValueExact() == 0, "Inspection cannot ignite the star");
        helper.assertTrue(!player.getAdvancements().getOrStartProgress(ignition).isDone(),
                "Failed ignitions and preview checks do not complete the quest");
        helper.assertTrue(LineOperations.run(cosmos, star, true).status().equals("success")
                && star.grid.stored().equals(Beamline.flux(1200)) && bank.stored(NEGATIVE).intValueExact() == 8
                && input.isEmpty(), "One ignition produces the full FE, Q and negative energy output");
        for (var channel : ArtificialStar.FIELDS)
            helper.assertTrue(bank.stored(channel).intValueExact() == 0, "Ignition spends four units of " + channel);
        input.setItem(0, ItemBatch.stack(new Beamline.Part("stellar_nucleus")));
        helper.assertTrue(LineOperations.run(cosmos, star, true).status().equals("buffered")
                && !input.isEmpty(), "A second star cannot accumulate in the buffer");
        helper.assertTrue(player.getAdvancements().getOrStartProgress(ignition).isDone(),
                "Nearby observers complete the ignition quest");
        var loom = place(cosmos,center.east(),"star_loom");
        var seed = place(cosmos,center.east(2),"universe_seed");
        loom.inventory.input.setItem(0,ItemBatch.stack(new Beamline.Part("confluence_core")));
        loom.inventory.input.setItem(1,ItemBatch.stack(new Beamline.Part("stellar_nucleus")));
        loom.grid.credit(Beamline.flux(960));
        helper.assertTrue(LineOperations.run(cosmos,loom,true).status().equals("success") && seed.growth==1
                && loom.inventory.auxiliary.getItem(0).is(MachineEntity.item("extendedpowah:horizon_key")), "Star loom expands a seed");
        var vaultForCrown = place(cosmos,center.east().north(),"resource_vault").vault;
        loom.inventory.auxiliary.clearContent();
        loom.inventory.input.setItem(0,ItemBatch.stack(new Beamline.Part("confluence_core")));
        loom.inventory.input.setItem(1,ItemBatch.stack(new Beamline.Part("stellar_nucleus")));
        loom.inventory.input.setItem(2,ItemBatch.stack(new Beamline.Part("horizon_shard",32)));
        loom.grid.credit(Beamline.flux(1200));
        loom.research = 1024;
        helper.assertTrue(StarLoom.run(cosmos,loom,true).status().equals("locked"),"Crown requires mature neighbors");
        star.growth = 4;
        seed.growth = 3;
        SettlementChecks.verify(helper,cosmos,loom,vaultForCrown,BulkCharge.CROWN,"crown_stock");
        helper.assertTrue(StarLoom.run(cosmos,loom,true).status().equals("success")
                && loom.grid.stored().energy().equals(Beamline.flux(1200).energy().shiftRight(1))
                && loom.inventory.auxiliary.getItem(0).is(MachineEntity.item("extendedpowah:stellar_crown")), "Researched crown");
        SettlementChecks.empty(helper,vaultForCrown,BulkCharge.CROWN);
        AwakeningChecks.verify(helper,cosmos,player,loom,star,seed);
        QuantumTravel.useKey(player, true);
        QuantumTravel.travel(player, QuantumTravel.HORIZON);
        var sea = cosmos.getServer().getLevel(QuantumTravel.HORIZON);
        helper.assertTrue(sea != null && player.level() == sea && QuantumTravel.remote(sea), "Afterglow arrival");
        sea.setBlock(player.blockPosition().east(3),Blocks.AIR.defaultBlockState(),2);
        var remote = place(sea,player.blockPosition().east(3),"star_loom");
        remote.inventory.input.setItem(0,ItemBatch.stack(new Beamline.Part("casimir_plate",4)));
        remote.inventory.input.setItem(1,ItemBatch.stack(new Beamline.Part("ve_lens")));
        remote.grid.credit(Beamline.flux(256));
        helper.assertTrue(LineOperations.run(sea,remote,true).status().equals("success")
                && remote.inventory.auxiliary.getItem(0).getCount()==8,"Afterglow shards");
        AfterglowChecks.verify(helper,sea);
        QuantumTravel.useKey(player);
        helper.assertTrue(!QuantumTravel.remote(player.level()),"Afterglow return");
    }
}
