package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static dev.extendedpowah.AcceleratorLayout.*;
import static org.junit.jupiter.api.Assertions.*;

class AcceleratorShellTest {
    @Test
    void breakingTheOuterRingLeavesTheInnerShellIntact() {
        var built = new HashSet<>(PARTS);
        assertEquals(1, stage(built::contains));
        built.addAll(GIANT);
        assertEquals(2, stage(built::contains));
        built.remove(new Part(52, 0, -52, Kind.TACHYON));
        assertEquals(1, stage(built::contains));
        built.remove(new Part(0, 0, 2, Kind.PIPE));
        assertEquals(0, stage(built::contains));
    }

    @Test
    void prebuiltHousingCoversBothRingsAndIncludesContinuousLights() {
        for (var shell : new AcceleratorShell[]{AcceleratorShell.INNER, AcceleratorShell.OUTER}) {
            boolean outer = shell == AcceleratorShell.OUTER;
            double width = outer ? 64 : 10;
            double height = outer ? 24 : 4;
            var hull = shell.vertices();
            assertEquals(0, hull.size() % 4);
            assertTrue(hull.size() < 40000);
            assertTrue(hull.stream().anyMatch(v -> v.y() < -height - 0.5 && v.z() > width));
            assertTrue(hull.stream().anyMatch(v -> v.y() > height + 0.5 && v.x() < -width));
            assertTrue(hull.stream().anyMatch(v -> v.color() == AcceleratorShell.LIGHT));
            assertTrue(hull.stream().allMatch(v -> Math.abs(v.x()) < width + 6 && Math.abs(v.z()) < width + 6));
        }
    }
}
