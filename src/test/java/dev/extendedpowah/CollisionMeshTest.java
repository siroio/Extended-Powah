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
            assertTrue(charge.top < 65);
            assertTrue(strike.top >= (giant ? 180 : 90));
            assertTrue(strike.radius > charge.radius);
            assertEquals(0, mesh(QuantumShow.COLLISION.duration, giant).vertices);
        }
    }

    @Test
    void intermediateFramesHaveWholeQuadsAndAFixedGeometryBudget() {
        for (double t = 0.25; t < QuantumShow.COLLISION.duration; t += 0.5) {
            var m = mesh(t, true);
            assertTrue(m.vertices > 0 && m.vertices <= 48_000, "tick " + t + " vertices " + m.vertices);
            assertEquals(0, m.vertices % 4);
        }
    }

    private Counts mesh(double time, boolean giant) {
        var counts = new Counts();
        CollisionMesh.draw(time, giant, (x, y, z, color, alpha) -> {
            if (!(Math.abs(x) < 170 && Math.abs(z) < 170 && Math.abs(y) < 300 && alpha >= 0 && alpha <= 1)) fail();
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
