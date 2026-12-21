package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

import java.util.HashSet;

import static dev.extendedpowah.TechnologyChecks.place;
import static java.math.BigInteger.ONE;
import static java.math.BigInteger.TEN;

final class HarvestChecks {
    static void verify(GameTestHelper helper) {
        for (var id : Extraction.ITEMS) helper.assertTrue(MachineEntity.hasItem(id), "Registered material " + id);
        for (var rank : Extraction.RANKS.subList(1, Extraction.MAX + 1))
            helper.assertTrue(BulkStock.ALLOWED.contains(rank.feed()), "Vault accepts " + rank.feed());
        for (var recipe : java.util.List.of("vacuum_extractor", "ore_amplifier"))
            helper.assertTrue(GameTests.hasRecipeId(helper, recipe), "Craftable " + recipe);

        var world = helper.getLevel();
        var pos = new BlockPos(2, 185, 2);
        for (int i = -1; i <= 3; i++) world.setBlock(pos.east(i), Blocks.AIR.defaultBlockState(), 2);
        var extractor = place(world, pos, "vacuum_extractor");
        var cost = Extraction.power(0);
        extractor.grid.credit(cost);
        helper.assertTrue(LineOperations.run(world, extractor, true).status().equals("missing_vault")
                && extractor.grid.stored().equals(cost), "Disconnection preserves both power channels");
        var vault = place(world, pos.east(), "resource_vault").vault;
        var amplifier = place(world, pos.east(2), "ore_amplifier");
        amplifier.grid.credit(cost);
        helper.assertTrue(LineOperations.run(world, amplifier, true).status().equals("no_ore")
                && amplifier.grid.stored().equals(cost), "Amplification requires an ore");
        helper.assertTrue(LineOperations.run(world, extractor, false).status().equals("ready")
                && extractor.harvest.used == 0 && extractor.grid.stored().equals(cost), "Preview is free and keeps the draw order");
        var results = new HashSet<String>();
        long size = Extraction.POOL.stream().filter(s -> s.min() == 0).count();
        for (int i = 0; i < size; i++) {
            if (i > 0) extractor.grid.credit(cost);
            helper.assertTrue(LineOperations.run(world, extractor, true).status().equals("success")
                    && extractor.grid.stored().equals(Flux.EMPTY), "One draw costs one charge");
            var item = extractor.harvest.lastOutput.getFirst();
            helper.assertTrue(results.add(item) && vault.count(item).equals(TEN.pow(9)), "Every starting resource occurs once");
        }
        String ore = "minecraft:raw_iron";
        String iron = "minecraft:iron_ingot";
        var machine = amplifier.harvest;
        helper.assertTrue(machine.prioritize(ore) && !machine.prioritize(iron), "Only raw feed may be locked");
        vault.store(iron, BulkStock.LIMIT.subtract(ONE), false);
        helper.assertTrue(LineOperations.run(world, amplifier, true).status().equals("full")
                && vault.count(ore).equals(TEN.pow(9)) && amplifier.grid.stored().equals(cost),
                "A partial lot cannot consume ore or power");
        vault.take(iron, BulkStock.LIMIT);
        helper.assertTrue(LineOperations.run(world, amplifier, true).status().equals("success")
                && vault.count(iron).equals(TEN.pow(6)) && vault.count(ore).equals(TEN.pow(9).subtract(ONE))
                && amplifier.grid.stored().equals(Flux.EMPTY), "One extracted ore becomes one million ingots");
        machine.configure();
        amplifier.grid.credit(cost);
        helper.assertTrue(LineOperations.run(world, amplifier, true).status().equals("success")
                && vault.count("extendedpowah:iron_dust").equals(TEN.pow(6)), "Dust mode supplies the factory");
        var snapshot = amplifier.contents();
        machine.prioritize("");
        machine.configure();
        amplifier.loadState(snapshot);
        helper.assertTrue(machine.powder && machine.focus.equals(ore), "Amplifier selection survives reload");

        var cosmos = world.getServer().getLevel(QuantumTravel.COSMOS);
        var center = new BlockPos(0, 110, 0);
        for (int i = 0; i <= 1; i++) cosmos.setBlock(center.east(i), Blocks.AIR.defaultBlockState(), 2);
        var cosmic = place(cosmos, center, "vacuum_extractor");
        var stock = place(cosmos, center.east(), "resource_vault").vault;
        cosmic.harvest.installed = Extraction.MAX;
        cosmic.harvest.setLevel(Extraction.MAX);
        cosmic.harvest.prioritize(ore);
        cosmic.grid.credit(Extraction.power(Extraction.MAX));
        helper.assertTrue(LineOperations.run(cosmos, cosmic, true).status().equals("success")
                && new HashSet<>(cosmic.harvest.lastOutput).size() == 16
                && stock.count(ore).equals(TEN.pow(36).shiftLeft(4)), "The artificial universe multiplies all sixteen lanes");
    }
}
