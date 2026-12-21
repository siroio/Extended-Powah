package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BeamHullTest {
    @Test
    void spacetimeRailsReachEveryEmitterWithCheaperDistantGeometry() {
        for (var program : CosmicProgram.ALL) {
            var near = new BeamHull(program, false).vertices();
            var far = new BeamHull(program, true).vertices();
            assertTrue(near.size() < 20000 && far.size() < near.size() && far.size() < 2800);
            for (var mesh : java.util.List.of(near, far)) {
                assertEquals(0, mesh.size() % 4);
                assertTrue(mesh.stream().allMatch(v -> Float.isFinite(v.x() + v.y() + v.z())));
                for (int x : CosmicProgram.SIDES) for (int z : CosmicProgram.SIDES)
                    assertTrue(mesh.stream().anyMatch(v -> x * v.x() > program.radius && z * v.z() > program.radius));
            }
        }
    }

    @Test
    void bridgesReachTheActualBendsAndStayWithinTheDrawingBudget() {
        for (var size : new int[][]{{8, 2, 2, 2}, {12, 4, 4, 4}, {68, 24, 24, 24}, {128, 64, 32, 52}}) {
            var hull = new BeamHull(size[0], size[1], size[2], size[3], 2, 4, 6);
            var mesh = hull.vertices();
            assertFalse(mesh.isEmpty());
            assertEquals(0, mesh.size() % 4);
            assertTrue(mesh.size() < 110000, "Too many vertices " + mesh.size());
            assertTrue(mesh.stream().anyMatch(v -> v.x() < -size[1]));
            assertTrue(mesh.stream().anyMatch(v -> v.x() > size[3]));
            assertTrue(mesh.stream().anyMatch(v -> v.y() > size[2]));
            assertTrue(mesh.stream().anyMatch(v -> v.z() > size[0]));
            assertTrue(mesh.stream().allMatch(v -> Float.isFinite(v.x() + v.y() + v.z())));
            assertTrue(mesh.stream().map(AcceleratorShell.Vertex::color).distinct().count() >= 16);
        }
    }
}
