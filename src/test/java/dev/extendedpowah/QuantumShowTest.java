package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static dev.extendedpowah.QuantumShow.*;
import static org.junit.jupiter.api.Assertions.*;

class QuantumShowTest {
    record Point(Light light, double x, double y, double z) {}

    private List<Point> frame(QuantumShow show, int tick) {
        var points = new ArrayList<Point>();
        show.draw(tick, (light, x, y, z) -> points.add(new Point(light, x, y, z)));
        return points;
    }

    @Test
    void counterRotatingBunchesTrackBothOctagonalRingsBeforeFocusing() {
        for (int tick = 0; tick < 72; tick++) {
            var points = frame(COLLISION, tick);
            var upper = points.getFirst();
            var lower = points.get(1);
            assertEquals(4.65, upper.y());
            assertEquals(-4.65, lower.y());
            assertEquals(upper.x(), lower.x(), 0.00001);
            assertEquals(-upper.z(), lower.z(), 0.00001);
            assertNotEquals(upper.light(), lower.light());
            double x = Math.abs(upper.x());
            double z = Math.abs(upper.z());
            assertEquals(1.0, Math.max(Math.max(x, z) / 10, (x + z) / 16), 0.00001);
        }
        var convergence = frame(COLLISION, IMPACT - 1);
        assertTrue(convergence.stream().allMatch(p -> Math.hypot(p.x(), p.z()) < 2));
        assertTrue(frame(COLLISION, IMPACT + 14).stream().anyMatch(p -> Math.hypot(p.x(), p.z()) > 10));
    }

    @Test
    void everyAnimationHasABoundedCostAndEndsWithoutResidualParticles() {
        for (var show : values()) {
            assertTrue(frame(show, -1).isEmpty());
            for (int tick = 0; tick < show.duration; tick++) {
                var points = frame(show, tick);
                assertTrue(points.size() <= 64, show + " tick " + tick);
                assertFalse(points.isEmpty(), show + " tick " + tick);
                assertTrue(points.stream().allMatch(p -> Math.hypot(p.x(), p.z()) < 20 && Math.abs(p.y()) < 20));
            }
            assertTrue(frame(show, show.duration).isEmpty());
        }
    }
}
