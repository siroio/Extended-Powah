package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PhaseControlTest {
    @Test
    void onlyBulkUpgradesFromTachyonOnRequireSynchronizedInputs() {
        var codes = new HashSet<String>();
        for (var spec : Technology.ASSEMBLY) {
            var program = PhaseControl.program(spec, id -> false);
            int rows = spec.manufactured() ? Math.clamp(spec.tier() * 2 - 5, 0, 5) : 0;
            assertEquals(rows, program.size(), spec.id());
            if (!program.isEmpty()) assertTrue(codes.add(program.getFirst().target().toString()), spec.id());
        }
        assertEquals(169, codes.size());
    }

    @Test
    void factoriesUseTheSameFiveDialsWithOrWithoutExtraStorageMods() {
        var spec = Technology.byId("laser_etcher_graviton");
        var expected = List.of("ae2:logic_processor", "mekanism:alloy_atomic", "extendedpowah:photonic_wafer",
                "extendedpowah:superconductor", "extendedpowah:copper_foil");
        var full = PhaseControl.program(spec, id -> true);
        assertEquals(expected, full.stream().map(PhaseControl.Layer::item).toList());
        assertEquals(full, PhaseControl.program(spec, "mekanism:alloy_atomic"::equals));
        var base = PhaseControl.program(spec, id -> false);
        assertEquals("ae2:engineering_processor", base.get(1).item());
        assertEquals(full.stream().map(PhaseControl.Layer::target).toList(),
                base.stream().map(PhaseControl.Layer::target).toList());
        assertEquals(expected.subList(0, 3), PhaseControl.program(Technology.byId("reactor_higgs"), id -> true)
                .stream().map(PhaseControl.Layer::item).toList());
        assertEquals(1, PhaseControl.program(Technology.byId("reactor_tachyon"), id -> true).size());
    }

    @Test
    void everyCombinationOfFourSettingsProducesADistinctReadingEvenWithFeedback() {
        var readings = new HashSet<PhaseControl.Signal>();
        var previous = new PhaseControl.Signal(14, 7, 5, 1);
        for (int n = 0; n < 16; n++) for (int e = 0; e < 16; e++)
            for (int s = 0; s < 16; s++) for (int w = 0; w < 16; w++) {
                var signal = new PhaseControl.Signal(n, e, s, w).mix(previous);
                assertTrue(readings.add(signal));
                assertTrue(signal.north() >= 0 && signal.north() < 16 && signal.east() >= 0 && signal.east() < 16
                        && signal.south() >= 0 && signal.south() < 16 && signal.west() >= 0 && signal.west() < 16);
            }
        assertEquals(65536, readings.size());
    }

    @Test
    void theWestCouplerUsesMeasuredNorthAndTheNextBankUsesThePreviousDialsClockwise() {
        var raw = new PhaseControl.Signal(1, 2, 3, 4);
        assertEquals(new PhaseControl.Signal(5, 11, 7, 7), raw.mix(PhaseControl.Signal.ZERO));
        assertEquals(new PhaseControl.Signal(13, 10, 0, 0), raw.mix(new PhaseControl.Signal(1, 2, 3, 4)));
    }
}
