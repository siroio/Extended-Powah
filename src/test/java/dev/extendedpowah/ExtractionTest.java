package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;

import static java.math.BigInteger.*;
import static org.junit.jupiter.api.Assertions.*;

class ExtractionTest {
    @Test
    void onlyRawMaterialsAndCrystalsCanAppearAndEveryUpgradeHasAnEarlierSupplyRoute() {
        assertEquals(Technology.STAGES.size(), Extraction.MAX);
        var products = new HashSet<String>();
        for (var sample : Extraction.POOL) {
            assertTrue(products.add(sample.item()));
            assertTrue(BulkStock.ALLOWED.contains(sample.item()));
            assertTrue(sample.band() > 0 && sample.band() < Extraction.BANDS.size());
            assertFalse(sample.item().startsWith("extendedpowah:") && !sample.item().equals("extendedpowah:quantum_ore"));
            assertFalse(sample.item().contains("processor"));
        }
        var source = new HashSet<String>();
        for (var route : Extraction.ROUTES) {
            assertTrue(source.add(route.input()), route.input());
            assertTrue(BulkStock.ALLOWED.contains(route.input()));
            for (var powder : new boolean[]{true,false}) {
                var output = route.mineral().product(powder);
                assertTrue(BulkStock.ALLOWED.contains(output));
                assertTrue(Extraction.ROUTES.stream().noneMatch(other -> other.input().equals(output)));
            }
        }
        for (int i=1; i<=Extraction.MAX; i++) {
            int earlier = i-1;
            var rank = Extraction.RANKS.get(i);
            var available = new HashSet<String>();
            for (var entry : Extraction.POOL) if (entry.min() <= earlier) available.add(entry.item());
            for (var route : Extraction.ROUTES) if (available.contains(route.input())) {
                available.add(route.mineral().result());
                if (route.mineral().dust() != null) available.add(route.mineral().dust());
            }
            for (var recipe : Industry.RECIPES) if (available.contains(recipe.input())) available.add(recipe.output());
            assertTrue(available.contains(rank.feed()), rank.feed());
            assertTrue(rank.roll() > Extraction.RANKS.get(earlier).roll());
            assertTrue(rank.factor() > Extraction.RANKS.get(earlier).factor());
            assertTrue(rank.lanes() > Extraction.RANKS.get(earlier).lanes());
            assertTrue(Extraction.power(i).covers(Extraction.power(earlier)));
        }
        assertEquals(TEN.pow(36), Extraction.amount(10, true, false));
        assertEquals(TEN.pow(36).shiftLeft(4), Extraction.amount(10, false, true));
    }

    @Test
    void aRandomCycleCoversEachEligibleMaterialOnceWithoutDrawingFromFullSlots() {
        var stock = new BulkStock();
        var amount = Extraction.amount(0, false, false);
        var random = new Random(31);
        stock.insert("minecraft:raw_iron", BulkStock.LIMIT.subtract(amount).add(ONE), false);
        var possible = Extraction.available(stock, 0, 0, amount);
        var expected = new HashSet<String>();
        for (var sample : Extraction.POOL)
            if (sample.min() == 0 && !sample.item().equals("minecraft:raw_iron")) expected.add(sample.item());
        var seen = new HashSet<String>();
        long used = 0;
        for (int i=0; i<expected.size(); i++) {
            var pick = Extraction.draw(possible, used, 1, "", random::nextInt);
            assertTrue(seen.add(pick.products().getFirst()));
            used = pick.used();
        }
        assertEquals(expected, seen);
        assertEquals(1, Extraction.draw(possible, used, 1, "", random::nextInt).products().size());
        assertTrue(Extraction.draw(0, used, 16, "", random::nextInt).products().isEmpty());
    }

    @Test
    void priorityTakesOneLaneAndParallelDrawsNeverDuplicateOrEscapeTheirBand() {
        var pool = Extraction.available(new BulkStock(), 10, 1, Extraction.amount(10, false, false));
        long used = 0;
        var random = new Random(9);
        for (int i=0; i<30; i++) {
            var batch = Extraction.draw(pool, used, 16, "minecraft:diamond_ore", random::nextInt);
            assertEquals("minecraft:diamond_ore", batch.products().getFirst());
            assertEquals(Math.min(16, Long.bitCount(pool)), new HashSet<>(batch.products()).size());
            assertEquals(batch.products().size(), new HashSet<>(batch.products()).size());
            assertTrue(batch.products().stream().allMatch(id -> Extraction.supports(id, 0, true)));
            used = batch.used();
        }
    }

    @Test
    void onlyAnActualOreWithRoomForTheEntireBatchIsEligible() {
        var stock = new BulkStock();
        var batch = TEN.pow(36);
        stock.insert("minecraft:raw_gold", ONE, false);
        stock.insert("minecraft:gold_ingot", BulkStock.LIMIT.subtract(batch).add(ONE), false);
        assertNull(Extraction.select(stock, 0, "", false, batch));
        assertNull(Extraction.select(stock, 0, "minecraft:diamond_ore", true, batch));
        assertEquals("extendedpowah:gold_dust", Extraction.select(stock, 0, "", true, batch).output());
        assertEquals(ONE, stock.count("minecraft:raw_gold"));
        assertEquals(ZERO, stock.count("extendedpowah:gold_dust"));
    }
}
