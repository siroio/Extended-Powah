package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PhotonCycleTest {
    @Test
    void theLastFiveSecondsAreAnnouncedOnceEachBeforeEveryStrike() {
        for (long cycle : new long[]{0, 600, 60_000_000_000L}) {
            for (int tick = 1; tick < 600; tick++) {
                int expected = tick >= 500 && tick % 20 == 0 ? (600 - tick) / 20 : 0;
                assertEquals(expected, PhotonCycle.warning(cycle + tick));
                assertFalse(PhotonCycle.strikes(cycle + tick));
            }
            assertTrue(PhotonCycle.strikes(cycle + 600));
            assertEquals(0, PhotonCycle.warning(cycle + 600));
        }
    }

    @Test
    void aRoofOrArrivalProtectionPreventsPulseDamage() {
        assertFalse(PhotonCycle.exposed(600, 601, true));
        assertFalse(PhotonCycle.exposed(600, 0, false));
        assertFalse(PhotonCycle.exposed(601, 0, true));
        assertTrue(PhotonCycle.exposed(600, 600, true));
    }
}
