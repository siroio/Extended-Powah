package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CollisionMeshTest {
    @Test
    void beamOpensOnImpactAndExtendsPastTheRings() {
        for (boolean giant : new boolean[]{false, true}) {
            var charge = mesh(60, giant);
            var strike = mesh(108, giant);
            assertTrue(charge.radius >= (giant ? 64 : 10));
            assertTrue(charge.top < strike.top * 0.65);
            assertTrue(strike.top >= (giant ? 180 : 90));
            assertTrue(strike.radius > (giant ? 64 : 10));
            assertEquals(0, mesh(QuantumShow.COLLISION.duration, giant).vertices);
        }
    }

    @Test
    void horizonStaysBlackAndFacesTheViewerFromEveryDirection() {
        for (double[] camera : new double[][]{{0, 5, 25}, {-20, 4, -8}, {0, 60, 0}, {0, -20, 0}, {0, 0, 0}}) {
            int[] shadow = {0};
            CollisionMesh.draw(83, false, camera[0], camera[1], camera[2], true, (x, y, z, color, alpha) -> {
                if (alpha == 1 && color == 0x010106) shadow[0]++;
                if (!Double.isFinite(x + y + z)) fail();
            });
            assertTrue(shadow[0] > 100);
        }
    }

    @Test
    void plasmaWrapsInFrontOfAndBehindTheHorizonInThreeDimensions() {
        var points = new int[2];
        CollisionMesh.draw(90, false, 0, 6, 25, false, (x, y, z, color, alpha) -> {
            if (Math.abs(z) > 1 && Math.abs(z) < 7 && alpha > 0.45) points[z > 0 ? 0 : 1]++;
        });
        assertTrue(points[0] > 100 && points[1] > 100);
    }

    @Test
    void lightFallsOffContinuouslyToTheOuterEdgeOfTheBeam() {
        int[] feathered = {0};
        CollisionMesh.draw(109.5, false, 1, 10, 25, false, (x, y, z, color, alpha) -> {
            if (alpha == 0) feathered[0]++;
        });
        assertTrue(feathered[0] > 300);
    }

    @Test
    void intermediateFramesHaveWholeQuadsAndAFixedGeometryBudget() {
        for (double t = 0.25; t < QuantumShow.COLLISION.duration; t += 0.5) {
            var m = mesh(t, true);
            assertTrue(m.vertices > 0 && m.vertices <= 24_000, "tick " + t + " vertices " + m.vertices);
            assertEquals(0, m.vertices % 4);
        }
    }

    private Counts mesh(double time, boolean giant) {
        var counts = new Counts();
        CollisionMesh.draw(time, giant, 3, 10, 25, false, (x, y, z, color, alpha) -> {
            if (!(Math.abs(x) < 170 && Math.abs(z) < 170 && Math.abs(y) < 300 && alpha >= 0 && alpha <= 1))
                fail("tick=" + time + " x=" + x + " y=" + y + " z=" + z + " alpha=" + alpha);
            counts.top = Math.max(counts.top, y);
            counts.radius = Math.max(counts.radius, Math.hypot(x, z));
            counts.vertices++;
        });
        return counts;
    }

    static class Counts {
        int vertices;
        double radius;
        double top;
    }
}
