package dev.extendedpowah;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TelemetryTest {
    @Test void distributionDoesNotCountAsGenerationOrConsumption() {
        var a = new PowerGrid();
        var b = new PowerGrid();
        a.credit(Flux.HIGGS);
        a.transfer(b, Flux.NORMAL);
        assertFalse(b.spend(Flux.HIGGS));
        assertTrue(b.spend(Flux.NORMAL));
        assertEquals(Flux.HIGGS.energy(), a.produced);
        assertEquals(0, b.produced.signum());
        assertEquals(0, a.consumed.signum());
        assertEquals(Flux.NORMAL.energy(), b.consumed);
    }
}
