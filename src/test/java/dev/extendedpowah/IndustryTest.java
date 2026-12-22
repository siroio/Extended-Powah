package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import static java.math.BigInteger.*;
import static org.junit.jupiter.api.Assertions.*;

class IndustryTest {
    @Test
    void workingFactoriesExistAtAllSevenPowahRanksBeforePhoton() {
        var ranks = java.util.List.of("starter", "basic", "hardened", "blazing", "niotic", "spirited", "nitro");
        for (var family : java.util.List.of("electric_smelter", "impact_crusher", "rolling_mill", "centrifuge", "laser_etcher")) {
            long limit = 1;
            for (var rank : ranks) {
                var id = family + "_" + rank;
                var spec = Technology.byId(id);
                assertNotNull(spec, id);
                assertEquals("factory", spec.kind());
                assertFalse(Technology.ASSEMBLY.contains(spec));
                assertEquals(limit, Industry.batches(spec, TEN.pow(25), 1, Long.MAX_VALUE, Long.MAX_VALUE), id);
                assertEquals(0, Industry.batches(spec, Industry.fee(family).subtract(ONE), 1, 1, 1), id);
                limit *= 4;
            }
            var photon = Technology.byId(family + "_photon");
            assertSame(photon, Technology.upgrade("extendedpowah:" + family + "_nitro"));
            assertSame(photon, Technology.upgrade(photon.line().start()));
            assertEquals(1_000_000, Industry.batches(photon, TEN.pow(25), 1, Long.MAX_VALUE, Long.MAX_VALUE));
        }
    }

    @Test
    void allIndustrialMaterialsCanBeMadeBeforeAnyBulkJobWithOrWithoutMekanism() {
        var lines = Technology.ALL.stream().filter(s -> s.kind().equals("factory")).toList();
        assertEquals(85, lines.size());
        assertEquals(6, Industry.PRODUCTS.size());
        for (var spec : lines) {
            assertEquals(spec.tier() > 1, spec.manufactured());
            assertTrue(Industry.RECIPES.stream().anyMatch(r -> r.machine().equals(spec.family())));
        }
        var reachable = new java.util.HashSet<String>();
        for (int step = 0; step < Industry.PRODUCTS.size(); step++) {
            for (var recipe : Industry.RECIPES) {
                if (recipe.input().startsWith("minecraft:") || reachable.contains(recipe.input())) reachable.add(recipe.output());
            }
        }
        for (var product : Industry.PRODUCTS) {
            var id = "extendedpowah:" + product.id();
            assertTrue(reachable.contains(id), id);
            assertTrue(Industry.RECIPES.stream().anyMatch(r -> id.equals(r.input()))
                    || Technology.ALL.stream().anyMatch(s -> id.equals(s.line().component())), id);
        }
        for (var r : Industry.RECIPES) {
            assertSame(r, Industry.recipe(r.machine(), r.input()));
            assertTrue(r.count() > 0 && r.count() <= 64);
            assertNotEquals(r.input(), r.output());
        }
    }

    @Test
    void factoriesNeedRealInputsPowerAndWholeOutputSpaceEvenAtMaximumSpeed() {
        var spec = Technology.byId("impact_crusher_graviton");
        var energy = TEN.pow(180);
        assertEquals(0, Industry.batches(spec, energy, 2, 0, 64));
        assertEquals(0, Industry.batches(spec, energy, 2, 10, 1));
        assertEquals(0, Industry.batches(spec, valueOf(3999), 2, 64, 64));
        assertEquals(3, Industry.batches(spec, valueOf(12000), 2, 64, 64));
        assertEquals(31, Industry.batches(spec, energy, 2, 100, 63));
        assertEquals(Long.MAX_VALUE / 64, Industry.batches(spec, energy, 64, Long.MAX_VALUE, Long.MAX_VALUE));
        var expected = TEN.pow(6);
        for (var stage : Technology.STAGES) {
            assertEquals(expected.min(valueOf(Long.MAX_VALUE)).longValueExact(), Industry.limit(Technology.byId("impact_crusher_" + stage.id())));
            expected = expected.multiply(valueOf(1000));
        }
    }
}
