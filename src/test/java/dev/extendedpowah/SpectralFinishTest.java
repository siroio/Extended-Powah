package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class SpectralFinishTest {
    @Test
    void everyStageHasItsOwnMovingHueAndRespectsTheOriginalOpacity() {
        var colors = new HashSet<Integer>();
        for (int tier = 1; tier <= Technology.STAGES.size(); tier++) {
            var finish = new SpectralFinish(tier, "item/crystal_niotic");
            var cycle = new HashSet<Integer>();
            for (int step = 0; step < SpectralFinish.PERIOD; step++) {
                double t = (double) step / SpectralFinish.PERIOD;
                assertEquals(0x00112233, finish.shade(0x00112233, 0.3, 0.7, t));
                int shade = finish.shade(0x9f00a4bd, 0.3, 0.7, t);
                assertEquals(0x9f, shade >>> 24);
                assertEquals(shade, finish.shade(0x9f00a4bd, 0.3, 0.7, t + 1));
                cycle.add(shade);
            }
            assertTrue(cycle.size() >= 4, "tier " + tier);
            colors.add(finish.shade(0xff00a4bd, 0.5, 0.5, 0.5));
        }
        assertEquals(10, colors.size());
    }

    @Test
    void highResolutionPacksReduceFrameCountWithoutExtendingTheCycle() {
        assertEquals(16, SpectralFinish.frames(16, 16));
        assertEquals(16, SpectralFinish.frames(64, 64));
        assertEquals(4, SpectralFinish.frames(128, 128));
        assertEquals(1, SpectralFinish.frames(256, 256));
        assertEquals(1, SpectralFinish.frames(512, 512));
    }
}
