package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static java.math.BigInteger.*;
import static org.junit.jupiter.api.Assertions.*;

class TechnologyTest {
    @Test
    void fiveUpgradesForEveryFamilyUseThePreviousStageAndAReachableCatalyst() {
        var seen = new HashSet<String>();
        var inputs = new HashSet<String>();
        for (var spec : Technology.ALL) {
            var key = spec.id();
            assertTrue(seen.add(key), key);
            assertTrue(inputs.add(spec.input()), spec.input());
            if (spec.tier() > 1)
                assertEquals("extendedpowah:" + spec.family() + "_" + Technology.STAGES.get(spec.tier() - 2).id(), spec.input());
            assertTrue(spec.cost().energy().signum() > 0 && spec.cost().particles().signum() > 0);
            assertNotEquals("extendedpowah:" + key, spec.catalyst());
            assertTrue(spec.count() > 0);
        }
        assertEquals(140, seen.size());
        assertEquals(5, Technology.STAGES.size());
    }

    @Test
    void eachPlasmaSourceUsesFourMatchingCrystalBlocksAndUpgradesThePreviousSource() {
        String input = "minecraft:magma_block";
        for (var stage : Technology.STAGES) {
            var source = Technology.upgrade(input);
            assertNotNull(source, input);
            assertEquals("plasma_source_" + stage.id(), source.id());
            assertEquals("extendedpowah:crystal_block_" + stage.id(), source.catalyst());
            assertEquals(4, source.catalystCount());
            assertEquals(1, source.count());
            input = "extendedpowah:" + source.id();
        }
    }

    @Test
    void upgradingOneWaterBucketThroughAllFiveCoolantsUsesFourMatchingCrystalsPerStep() {
        String input = "minecraft:water_bucket";
        for (var stage : Technology.STAGES) {
            var recipe = Technology.upgrade(input);
            assertNotNull(recipe, input);
            assertEquals("coolant_bucket_" + stage.id(), recipe.id());
            assertEquals("extendedpowah:crystal_" + stage.id(), recipe.catalyst());
            assertEquals(4, recipe.catalystCount());
            assertEquals(1, recipe.inputCount());
            assertEquals(1, recipe.count());
            input = "extendedpowah:" + recipe.id();
        }
    }

    @Test
    void allMediaCanUseTheUniversalConduitButSingleMediumPipesStayIsolated() {
        for (var medium : Technology.Medium.values()) {
            assertTrue(Technology.byId("universal_pipe_graviton").carries(medium));
            assertEquals(medium == Technology.Medium.POWER, Technology.byId("energy_cable_photon").carries(medium));
            assertEquals(medium == Technology.Medium.QUARKS, Technology.byId("quark_pipe_photon").carries(medium));
        }
    }

    @Test
    void topTransferMovesTheExactBalanceInOneCallWhileLowerPipesPreserveOverflow() {
        var amount = TEN.pow(320).add(ONE);
        var src = new PowerGrid(new Flux(amount, amount), ONE, 0);
        var dst = new PowerGrid();
        var limited = Technology.STAGES.getFirst().limit(amount);
        assertTrue(limited.compareTo(amount) < 0);
        src.transfer(dst, new Flux(limited, ZERO));
        assertEquals(new Flux(limited, ZERO), dst.stored());
        assertEquals(new Flux(amount.subtract(limited), amount), src.stored());
        var all = Technology.STAGES.getLast().limit(amount);
        assertEquals(amount, all);
        src.transfer(dst, new Flux(all, all));
        assertEquals(Flux.EMPTY, src.stored());
        assertEquals(new Flux(amount, amount), dst.stored());
        dst.transfer(dst, new Flux(all, all));
        assertEquals(new Flux(amount, amount), dst.stored());
    }
}
