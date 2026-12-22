package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.*;

class ResonanceTest {
    @Test
    void theTooltipMustShowTheLiveProgramForFourCellsChargedWithOnePulse() {
        var charge = new PhaseControl.Signal(4, 4, 4, 4);
        assertEquals(PhaseControl.resonance(charge, id -> true), PhaseControl.standardResonance(id -> true));
        assertEquals(PhaseControl.resonance(charge, id -> false), PhaseControl.standardResonance(id -> false));
    }

    @Test
    void eachChargedCellChangesTheLockButOnlyAtWholePulseBoundaries() {
        var pulse = Flux.POLARIZATION;
        assertEquals(4, PhaseControl.dial(pulse));
        assertEquals(4, PhaseControl.dial(pulse.plus(new Flux(pulse.energy().subtract(BigInteger.ONE), BigInteger.ZERO))));
        assertEquals(5, PhaseControl.dial(pulse.plus(new Flux(pulse.energy(), BigInteger.ZERO))));
        assertEquals(7, PhaseControl.dial(pulse.plus(new Flux(BigInteger.ZERO, pulse.particles()))));
        var signal = new PhaseControl.Signal(4, 4, 4, 4);
        var program = PhaseControl.resonance(signal, id -> true);
        assertEquals(5, program.size());
        for (var variant : java.util.List.of(new PhaseControl.Signal(5,4,4,4), new PhaseControl.Signal(4,5,4,4),
                new PhaseControl.Signal(4,4,5,4), new PhaseControl.Signal(4,4,4,5))) {
            var changed = PhaseControl.resonance(variant, id -> true);
            for (int slot = 0; slot < 5; slot++) assertNotEquals(program.get(slot).target(), changed.get(slot).target());
        }
    }

    @Test
    void anUpgradedProcessorCanRunAtTheStorageApiLimitWithoutOverflowingItsOutput() {
        var press = Technology.byId("impact_crusher_graviton");
        var energy = BigInteger.TEN.pow(180);
        assertEquals(Long.MAX_VALUE / 3, Industry.batches(press, energy, 3, Long.MAX_VALUE, Long.MAX_VALUE, true));
        assertEquals(Industry.limit(press), Industry.batches(press, energy, 3, Long.MAX_VALUE, Long.MAX_VALUE, false));
        assertEquals(0, Industry.batches(press, BigInteger.ZERO, 1, 100, 100, true));
    }
}
