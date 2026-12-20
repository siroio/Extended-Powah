package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CollisionMeshTest {
    @Test
    void twoBunchesCounterRotateBeforeMeetingAtTheInteractionPoint() {
        assertTrue(CollisionMesh.phase(20) < CollisionMesh.phase(30));
        assertTrue(CollisionMesh.phase(90) - CollisionMesh.phase(80) > CollisionMesh.phase(30) - CollisionMesh.phase(20));
        double y = CollisionMesh.focus(false);
        for (int sign : new int[]{-1, 1}) {
            var a = CollisionMesh.trajectory(0, sign, false);
            var b = CollisionMesh.trajectory(1, sign, false);
            assertEquals(10 * sign, a.x());
            assertEquals(0, b.x());
            assertEquals(y, b.y(), 0.00001);
            assertEquals(0, b.z(), 0.00001);
        }
    }

    @Test
    void distortionIsLocalAndPeaksOnlyAtCollision() {
        assertEquals(0, CollisionMesh.strength(-1));
        assertEquals(0, CollisionMesh.strength(QuantumShow.COLLISION.duration));
        assertTrue(CollisionMesh.strength(99) > CollisionMesh.strength(65));
        assertTrue(CollisionMesh.strength(100) > 0.95);
        assertTrue(CollisionMesh.strength(100) > CollisionMesh.strength(127));
    }

    @Test
    void noBlackOccluderOrEjectedParticlesAndGeometryStaysInsideTheMachine() {
        for (boolean giant : new boolean[]{false, true}) {
            for (double t = 0.25; t < QuantumShow.COLLISION.duration; t += 0.5) {
                int[] count = {0};
                CollisionMesh.draw(t, giant, 3, 10, 25, (x, y, z, color, alpha) -> {
                    if (!(Math.abs(x) < 75 && Math.abs(z) < 75 && Math.abs(y) < 35 && alpha >= 0 && alpha <= 1)) fail();
                    if (color < 0x101010) fail();
                    count[0]++;
                });
                assertTrue(count[0] > 0 && count[0] <= 24000);
                assertEquals(0, count[0] % 4);
            }
        }
    }
}
