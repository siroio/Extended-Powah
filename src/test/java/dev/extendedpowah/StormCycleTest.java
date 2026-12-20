package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StormCycleTest {
    @Test
    void theLastFiveSecondsAreAnnouncedOnceEachBeforeEveryStrike() {
        for (long cycle : new long[]{0, 600, 60_000_000_000L}) {
            for (int tick = 1; tick < 600; tick++) {
                int expected = tick >= 500 && tick % 20 == 0 ? (600 - tick) / 20 : 0;
                assertEquals(expected, StormCycle.warning(cycle + tick));
                assertFalse(StormCycle.strikes(cycle + tick));
            }
            assertTrue(StormCycle.strikes(cycle + 600));
            assertEquals(0, StormCycle.warning(cycle + 600));
        }
    }

    @Test
    void aRoofOrArrivalProtectionPreventsLightningDamage() {
        assertFalse(StormCycle.exposed(600, 601, true));
        assertFalse(StormCycle.exposed(600, 0, false));
        assertFalse(StormCycle.exposed(601, 0, true));
        assertTrue(StormCycle.exposed(600, 600, true));
    }
}
