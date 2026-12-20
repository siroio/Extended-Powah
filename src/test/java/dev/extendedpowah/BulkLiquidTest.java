package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import static dev.extendedpowah.BulkLiquid.Kind.*;
import static org.junit.jupiter.api.Assertions.*;

class BulkLiquidTest {
    @Test
    void unclaimedProductionNeverAccumulatesAndAllFacesShareOneSignedLongPerTick() {
        for (var kind : java.util.List.of(WATER, LAVA)) {
            var supply = new BulkLiquid.Supply(kind);
            var full = supply.available(1);
            assertEquals(9223372036854775807L, full.amount());
            assertEquals(Integer.MAX_VALUE, full.offeredInt());
            for (int tick = 2; tick <= 100000; tick++) assertSame(full, supply.available(tick));
            supply.remaining = full.remove(1000);
            assertEquals(Long.MAX_VALUE - 1000, supply.available(100000).amount());
            supply.remaining = supply.remaining.remove(Long.MAX_VALUE);
            assertEquals(0, supply.available(100000).amount());
            assertSame(full, supply.available(100001));
        }
    }

    @Test
    void aReservoirStopsAtLongMaxWithoutOverflowAndOnlySwitchesFluidOnceEmpty() {
        var water = BulkLiquid.EMPTY.add(WATER, Long.MAX_VALUE - 1);
        assertSame(water, water.add(LAVA, 1));
        assertSame(water, water.add(WATER, -1));
        assertSame(water, water.remove(-1));
        var full = water.add(WATER, Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, full.amount());
        assertEquals(0, full.roomFor(WATER));
        assertEquals(water, full.remove(1));
        assertEquals(BulkLiquid.EMPTY, full.remove(Long.MAX_VALUE));
        assertEquals(LAVA, full.remove(full.amount()).add(LAVA, 1).kind());
    }

    @Test
    void gravitonRoutesMoveAWholeTickInOneOperationWhileLowerTiersRespectTheirLimits() {
        var stock = BulkLiquid.EMPTY.add(LAVA, Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, stock.offer(5));
        assertEquals(1000, stock.offer(1));
        assertEquals(4096000, stock.offer(4));
        assertEquals(1, stock.remove(Long.MAX_VALUE - 1).offer(4));
        assertEquals(stock, BulkLiquid.restore("LAVA", Long.MAX_VALUE));
        assertEquals(BulkLiquid.EMPTY, BulkLiquid.restore("unknown", Long.MAX_VALUE));
        assertEquals(BulkLiquid.EMPTY, BulkLiquid.restore("WATER", Long.MIN_VALUE));
    }
}
