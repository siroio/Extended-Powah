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
    void collisionContainsNoLooseParticlesOutsideTheAccretionDisk() {
        for (int tick = 0; tick < COLLISION.duration; tick++) assertTrue(frame(COLLISION, tick).isEmpty());
    }

    @Test
    void everyAnimationHasABoundedCostAndEndsWithoutResidualParticles() {
        for (var show : values()) {
            if (show == COLLISION) continue;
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
