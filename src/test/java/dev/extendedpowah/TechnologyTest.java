package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static java.math.BigInteger.*;
import static org.junit.jupiter.api.Assertions.*;

class TechnologyTest {
    @Test
    void assemblyInputsAreUniqueAndTieredMachinesUpgradeFromTheirPreviousStage() {
        var seen = new HashSet<String>();
        var inputs = new HashSet<String>();
        for (var spec : Technology.ASSEMBLY) {
            var key = spec.id();
            assertTrue(seen.add(key), key);
            assertTrue(inputs.add(spec.input()), spec.input());
            if (spec.tier() > 1 && !spec.kind().equals("bulk_fluid"))
                assertEquals("extendedpowah:" + spec.family() + "_" + Technology.STAGES.get(spec.tier() - 2).id(), spec.input());
            assertTrue(spec.cost().energy().signum() > 0 && spec.cost().particles().signum() > 0);
            assertNotEquals("extendedpowah:" + key, spec.catalyst());
            assertTrue(spec.count() > 0);
        }
        assertEquals(441, seen.size());
        assertEquals(555, Technology.ALL.size());
        assertEquals(10, Technology.STAGES.size());
    }

    @Test
    void eachStageAfterGravitonRequiresAProductOfTheParticleLineAndRetainsFullBandwidth() {
        var cores = java.util.List.of("axion_condensate",
                "neutralino_relic",
                "gravitino_residue",
                "inflaton_mode",
                "planck_metric");
        var transfer = TEN.pow(640);
        for (int tier = 5; tier <= 10; tier++) {
            var stage = Technology.STAGES.get(tier - 1);
            if (tier > 5) {
                var crystal = Technology.byId("crystal_" + stage.id());
                assertTrue(Components.ITEMS.get(crystal.catalyst()).inputs().contains("extendedpowah:" + cores.get(tier - 6)));
                assertEquals(1, crystal.catalystCount());
                assertTrue(stage.power() > Technology.STAGES.get(tier - 2).power());
                assertTrue(stage.exponent() > Technology.STAGES.get(tier - 2).exponent());
            }
            assertEquals(transfer, stage.limit(transfer));
            var pipe = Technology.byId("universal_pipe_" + stage.id());
            for (var medium : Technology.Medium.values()) assertEquals(Integer.MAX_VALUE, pipe.batch(medium));
        }
    }

    @Test
    void generatorsNeedNoAssemblyResourcesAndLeaveWaterBucketUpgradesForCoolant() {
        for (var fluid : java.util.List.of("water", "lava")) {
            var spec = Technology.byId("infinite_" + fluid + "_generator");
            assertEquals("minecraft:" + fluid + "_bucket", spec.input());
            assertEquals("minecraft:cobblestone", spec.catalyst());
            assertEquals(3, spec.catalystCount());
            assertEquals(Flux.EMPTY, spec.cost());
        }
        assertNull(Technology.upgrade("extendedpowah:coolant_bucket_planck"));
        assertNull(Technology.upgrade("extendedpowah:plasma_source_planck"));
        assertEquals("coolant_bucket_photon", Technology.upgrade("minecraft:water_bucket").id());
    }

    @Test
    void theQuantumTankStillNeedsEightGravitonFluidPipesAndTheFullAssemblyCost() {
        var spec = Technology.upgrade("minecraft:cauldron");
        assertEquals("quantum_fluid_tank", spec.id());
        assertEquals(5, spec.tier());
        assertEquals("extendedpowah:fluid_pipe_graviton", spec.catalyst());
        assertEquals(8, spec.catalystCount());
        assertEquals(new Flux(TEN.pow(64), TEN.pow(60)), spec.cost());
    }

    @Test
    void eachPlasmaSourceUsesFourMatchingCrystalBlocksAndUpgradesThePreviousSource() {
        String input = "minecraft:magma_block";
        for (var stage : Technology.STAGES) {
            var source = Technology.upgrade(input);
            assertNotNull(source, input);
            assertEquals("plasma_source_" + stage.id(), source.id());
            assertTrue(Components.ITEMS.get(source.catalyst()).inputs().contains("extendedpowah:crystal_block_" + stage.id()));
            assertEquals(4, source.catalystCount());
            assertEquals(1, source.count());
            input = "extendedpowah:" + source.id();
        }
    }

    @Test
    void upgradingOneWaterBucketThroughAllTenCoolantsUsesFourMatchingCrystalsPerStep() {
        String input = "minecraft:water_bucket";
        for (var stage : Technology.STAGES) {
            var recipe = Technology.upgrade(input);
            assertNotNull(recipe, input);
            assertEquals("coolant_bucket_" + stage.id(), recipe.id());
            assertTrue(Components.ITEMS.get(recipe.catalyst()).inputs().contains("extendedpowah:crystal_" + stage.id()));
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
