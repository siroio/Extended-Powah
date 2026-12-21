package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CollisionMeshTest {
    @Test
    void rotatingSpacetimeProjectionStaysFiniteAtAllThreeScales() {
        for (var program : CosmicProgram.ALL) for (int step = 0; step < 240; step += 3) {
            int[] count = {0};
            CollisionMesh.spacetime(step%60, step, program, 0, 1, 0, (x,y,z,color,alpha) -> {
                assertTrue(Double.isFinite(x+y+z) && alpha >= 0 && alpha <= 1);
                count[0]++;
            });
            assertTrue(count[0] > 200 && count[0] < 2500);
        }
    }

    @Test
    void allThreeLightPathsFollowThePrismsAndMeetAtTheReceiver() {
        var axes = new boolean[4];
        for (int tick = 0; tick < 16; tick++) {
            int[] count = {0};
            CollisionMesh.beamline(tick, 31, 3, 7, 11, 8, 3, 21, (x, y, z, color, alpha) -> {
                assertTrue(x >= -4 && x <= 12 && y >= -1 && y <= 8 && z >= -1 && z <= 32);
                assertTrue(alpha >= 0 && alpha <= 1);
                if (alpha > 0.1) {
                    if (Math.abs(x + 3) < 0.1 && z > 0 && z < 31) axes[0] = true;
                    if (Math.abs(y - 7) < 0.1 && z > 0 && z < 31) axes[1] = true;
                    if (Math.abs(x - 11) < 0.1 && z > 0 && z < 31) axes[2] = true;
                    if (Math.abs(x) < 0.1 && Math.abs(y) < 0.1 && Math.abs(z - 31) < 0.1) axes[3] = true;
                }
                count[0]++;
            });
            assertEquals(0, count[0] % 4);
            assertTrue(count[0] <= 4096);
        }
        assertArrayEquals(new boolean[]{true, true, true, true}, axes);
    }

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
