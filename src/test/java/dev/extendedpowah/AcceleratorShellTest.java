package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static dev.extendedpowah.AcceleratorLayout.*;
import static org.junit.jupiter.api.Assertions.*;

class AcceleratorShellTest {
    @Test
    void assemblyFrameIncludesAllFourPylonsAndTheFocusAppearsOnlyWhileCrafting() {
        var hull = AcceleratorShell.MATRIX.vertices();
        for (int x : new int[]{-3, 3}) for (int z : new int[]{-3, 3})
            assertTrue(hull.stream().anyMatch(v -> Math.abs(v.x() - 0.5 - x) < 1 && Math.abs(v.z() - 0.5 - z) < 1 && v.y() > 3));
        int[] count = {0};
        CollisionMesh.Vertex output = (x, y, z, color, alpha) -> {
            assertTrue(Double.isFinite(x + y + z) && alpha >= 0 && alpha <= 1);
            count[0]++;
        };
        CollisionMesh.assemble(40, 0, 0, 0, output);
        assertEquals(0, count[0]);
        CollisionMesh.assemble(25, 0, 6, 0, output);
        assertTrue(count[0] > 0);
    }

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
