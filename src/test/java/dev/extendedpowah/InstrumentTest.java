package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class InstrumentTest {
    @Test
    void everyCornerOfTheRotatingFourAndFiveCubesHasOneEdgePerDimension() {
        for (int n : new int[]{4, 5}) {
            var vertices = new HashSet<CollisionMesh.Point>();
            var edges = new HashSet<String>();
            int[] degrees = new int[1 << n];
            Hypercube.project(n, .37, 12, (i, j, a, b) -> {
                assertEquals(1, Integer.bitCount(i ^ j));
                assertTrue(edges.add(Math.min(i, j) + ":" + Math.max(i, j)));
                degrees[i]++;
                degrees[j]++;
                vertices.add(a);
                vertices.add(b);
            });
            assertEquals(1 << n, vertices.size());
            assertEquals(n * (1 << (n - 1)), edges.size());
            for (int degree : degrees) assertEquals(n, degree);
            for (int angle = 0; angle < 360; angle++) {
                Hypercube.project(n, Math.toRadians(angle), 12, (i, j, a, b) -> {
                    assertTrue(Math.hypot(a.x(), Math.hypot(a.y(), a.z())) <= 12);
                    assertTrue(Math.hypot(b.x(), Math.hypot(b.y(), b.z())) <= 12);
                });
            }
            var rotated = new HashSet<CollisionMesh.Point>();
            Hypercube.project(n, .58, 12, (i, j, a, b) -> rotated.add(a));
            assertTrue(rotated.stream().noneMatch(vertices::contains));
        }
    }

    @Test
    void detectorSkinsStayInsideTheRenderBoxAndHaveACompactDistantMesh() {
        for (var line : Frontier.values()) {
            var detailed = new BeamHull(line, false);
            var distant = new BeamHull(line, false, true);
            assertTrue(detailed.vertices().size() <= 69000, "Close " + line + " " + detailed.vertices().size());
            assertTrue(distant.vertices().size() < detailed.vertices().size() * .72, "LOD " + line);
            assertTrue(distant.vertices().size() <= 27000, "Distant " + line + " " + distant.vertices().size());
            for (var hull : new BeamHull[]{detailed, distant}) {
                assertEquals(0, hull.vertices().size() % 4);
                for (var v : hull.vertices()) {
                    assertTrue(Math.abs(v.x() - .5) < line.x + 5.5 && Math.abs(v.y() - .5) < line.y + 5.5
                            && Math.abs(v.z() - .5) < line.z + 5.5, line.name());
                    assertEquals(0, v.color() >>> 24);
                }
            }
        }
    }

    @Test
    void machinePulsesHaveABoundedGeometryCostAndNeverLightTheConstructionGuide() {
        for (var line : Frontier.values()) {
            for (int i = -1; i < 300; i++) {
                int[] count = {0};
                CollisionMesh.experiment(i, i, line, 0, 0, 0, (x,y,z,color,alpha) -> {
                    assertTrue(Double.isFinite(x + y + z + alpha) && alpha >= 0 && alpha <= 1);
                    count[0]++;
                });
                assertEquals(0, count[0] % 4);
                if (i < 0) assertEquals(0, count[0]);
                else assertTrue(count[0] > 0 && count[0] <= (i < 60 ? 5400 : 2400), line + " " + count[0]);
            }
        }
    }

    @Test
    void projectionDoesNotProduceVerticesForUnsupportedDimensions() {
        for (int dimension : new int[]{-1, 0, 3, 6, 31}) {
            assertThrows(IllegalArgumentException.class, () ->
                    Hypercube.project(dimension, 0, 1, (i,j,a,b) -> fail()));
        }
    }

    @Test
    void fieldRotationsReturnToTheMovingIdlePhaseAtTheEndOfEachPulse() {
        for (double clock : new double[]{0, 7.5, 49, 127, 239.99}) {
            for (int period : new int[]{160, 240}) {
                int duration = period == 160 ? Chamber.PERIOD : 60;
                double before = FieldOptics.turns(clock, period, 0, duration);
                double after = FieldOptics.turns(clock, period, duration, duration);
                assertEquals(clock / period, before);
                assertEquals(1, after - before, 1e-9);
            }
        }
    }

    @Test
    void everyTowerRecipeFitsItsHousingAndPulsesWithinTheRenderBox() {
        for (var plan : Stellar.values()) {
            var chamber = Chamber.of(plan.recipe.station);
            if (plan.radius > 0) {
                assertNotNull(chamber);
                assertEquals(plan.radius, chamber.radius);
            } else assertNull(chamber);
        }
        assertEquals(Chamber.DIRAC, Chamber.of(Beamline.Station.CORE));
        assertEquals(Chamber.LAMINATOR, Chamber.of(Beamline.Station.LAMINATOR));
        for (var chamber : Chamber.values()) {
            var near = new BeamHull(chamber, false);
            var far = new BeamHull(chamber, true);
            assertTrue(near.vertices().size() < 20000);
            assertTrue(far.vertices().size() < near.vertices().size() * .4);
            double bound = chamber.radius + 2.5;
            for (var hull : new BeamHull[]{near, far}) for (var v : hull.vertices()) {
                assertTrue(Math.abs(v.x() - .5) < bound && Math.abs(v.y() - .5) < bound
                        && Math.abs(v.z() - .5) < bound);
            }
            for (int i = -1; i <= Chamber.PERIOD; i++) {
                int[] count = {0};
                CollisionMesh.chamber(i, 15+i, chamber, 0, chamber.focus(), 0, (x,y,z,color,alpha) -> {
                    assertTrue(Math.abs(x) < bound && Math.abs(y) < bound && Math.abs(z) < bound);
                    assertTrue(alpha >= 0 && alpha <= 1);
                    count[0]++;
                });
                if (i < 0) assertEquals(0, count[0]);
                else assertTrue(count[0] > 0 && count[0] < 2200);
            }
        }
    }

    @Test
    void opticsUseOnlyOneShortLocalPulseAndAllowCompatibilitySettings() {
        assertFalse(FieldOptics.enabled("off", false));
        assertFalse(FieldOptics.enabled("auto", true));
        assertTrue(FieldOptics.enabled("auto", false));
        assertTrue(FieldOptics.enabled("on", true));
        assertFalse(FieldOptics.enabled("unrecognized", true));
        for (int duration : new int[]{14, 16, 30, 40, 60}) {
            assertEquals(0, FieldOptics.envelope(-1, duration));
            assertEquals(0, FieldOptics.envelope(0, duration));
            assertTrue(FieldOptics.envelope(duration * .57, duration) > .90);
            assertEquals(0, FieldOptics.envelope(duration, duration));
        }
    }
}
