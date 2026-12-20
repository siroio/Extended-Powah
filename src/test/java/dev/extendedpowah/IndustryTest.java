package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import static java.math.BigInteger.*;
import static org.junit.jupiter.api.Assertions.*;

class IndustryTest {
    @Test
    void allIndustrialMaterialsCanBeMadeBeforeAnyBulkJobWithOrWithoutMekanism() {
        var lines = Technology.ALL.stream().filter(s -> s.kind().equals("factory")).toList();
        assertEquals(25, lines.size());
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
        var energy = TEN.pow(90);
        assertEquals(0, Industry.batches(spec, energy, 2, 0, 64));
        assertEquals(0, Industry.batches(spec, energy, 2, 10, 1));
        assertEquals(0, Industry.batches(spec, valueOf(3999), 2, 64, 64));
        assertEquals(3, Industry.batches(spec, valueOf(12000), 2, 64, 64));
        assertEquals(31, Industry.batches(spec, energy, 2, 100, 63));
        assertEquals(Long.MAX_VALUE / 64, Industry.batches(spec, energy, 64, Long.MAX_VALUE, Long.MAX_VALUE));
        for (int i = 2; i <= 5; i++) assertEquals(Industry.limit(i - 1) * 1000, Industry.limit(i));
    }
}
