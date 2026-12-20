package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static dev.extendedpowah.AcceleratorLayout.*;
import static org.junit.jupiter.api.Assertions.*;

class AcceleratorLayoutTest {
    @Test
    void giantColliderExtendsTheWorkingAcceleratorWithoutReplacingBlocks() {
        assertTrue(GIANT.containsAll(PARTS));
        assertEquals(1864, GIANT.size());
        assertEquals(1432, GIANT.stream().filter(p -> p.kind() == Kind.PIPE).count());
        assertEquals(424, GIANT.stream().filter(p -> p.kind() == Kind.COIL).count());
        assertEquals(4, GIANT.stream().filter(p -> p.kind() == Kind.TACHYON).count());
        var positions = new HashSet<String>();
        for (var p : GIANT) {
            assertTrue(positions.add(p.x() + "," + p.y() + "," + p.z()));
            assertTrue(Math.abs(p.x()) <= 64 && Math.abs(p.z()) <= 64 && Math.abs(p.y()) <= 24);
        }
        assertTrue(GIANT.contains(new Part(52, 0, -52, Kind.TACHYON)));
        assertTrue(GIANT.contains(new Part(64, 24, -40, Kind.PIPE)));
        assertTrue(GIANT.contains(new Part(-64, -23, 0, Kind.COIL)));
    }

    @Test
    void twoOctagonalRingsStandOnEightPillarsAroundFourRadialPipes() {
        assertEquals(252, PARTS.size());
        assertEquals(196, PARTS.stream().filter(p -> p.kind() == Kind.PIPE).count());
        assertEquals(52, PARTS.stream().filter(p -> p.kind() == Kind.COIL).count());
        assertEquals(4, PARTS.stream().filter(p -> p.kind() == Kind.CORE).count());
        var coordinates = new HashSet<String>();
        for (var p : PARTS) {
            assertTrue(coordinates.add(p.x() + "," + p.y() + "," + p.z()));
            assertTrue(Math.abs(p.x()) <= 10 && Math.abs(p.z()) <= 10 && Math.abs(p.y()) <= 4);
            assertTrue(PARTS.contains(new Part(-p.z(), p.y(), p.x(), p.kind())));
            assertTrue(PARTS.contains(new Part(p.x(), -p.y(), p.z(), p.kind())));
        }
        assertTrue(PARTS.contains(new Part(8, 0, 8, Kind.CORE)));
        assertTrue(PARTS.contains(new Part(10, 0, 0, Kind.COIL)));
        assertTrue(PARTS.contains(new Part(0, 0, -9, Kind.PIPE)));
        assertFalse(coordinates.contains("0,0,0"));
    }
}
