package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.List;

import dev.extendedpowah.Beamline.Process;

import static dev.extendedpowah.Beamline.*;
import static org.junit.jupiter.api.Assertions.*;

class BeamlineTest {
    @Test
    void opticalLengthAndTwoSwitchesSetEachArmIndependently() {
        assertEquals(0, phase(12, 4, 4, false, false));
        assertEquals(4, phase(12, 4, 4, true, false));
        assertEquals(8, phase(12, 4, 4, false, true));
        assertEquals(0, phase(12, 4, 4, true, true));
        assertEquals(1, phase(12, 4, 5, false, false));
        assertEquals(0, phase(16, 2, 4, false, false));
        assertEquals(0, phase(48, 23, 2, false, false));
    }

    @Test
    void onlyResonantTriplesCanBeCollectedAndOrderDecidesHandedness() {
        for (int offset : List.of(0, 4, 8)) {
            assertEquals(Process.LATTICE, tune(offset, offset, offset));
            assertEquals(Process.MUON, tune(offset, (offset + 4) % 12, (offset + 8) % 12));
            assertEquals(Process.TAU, tune(offset, (offset + 8) % 12, (offset + 4) % 12));
        }
        int valid = 0;
        for (int a = 0; a < 12; a++) for (int b = 0; b < 12; b++) for (int c = 0; c < 12; c++)
            if (tune(a, b, c) != null) valid++;
        assertEquals(9, valid);
    }

    @Test
    void oneClosedCycleRestoresItsCartridgeAndMakesOneCoreAndOneSparePair() {
        var stock = new HashMap<>(java.util.Map.of("cold_cartridge", 1, "crystal_graviton", 1, "photon_capsule", 8,
                "photonic_wafer", 8, "superconductor", 4, "copper_foil", 4, "vacuum_resonator", 1));
        for (var recipe : List.of(Process.SEPARATE, Process.LATTICE, Process.RECOVER, Process.LATTICE,
                Process.SUBSTRATE, Process.MUON, Process.LEFT, Process.TAU, Process.RIGHT, Process.LATTICE, Process.CORE)) {
            recipe.inputs.forEach(part -> assertTrue(stock.merge(part.id(), -part.count(), Integer::sum) >= 0, part.id()));
            recipe.outputs.forEach(part -> stock.merge(part.id(), part.count(), Integer::sum));
        }
        stock.values().removeIf(n -> n == 0);
        assertEquals(java.util.Map.of("cold_cartridge", 1, "electron_bunch", 1, "positron_bunch", 1, "dirac_core", 1), stock);
    }

    @Test
    void aCoreOnlyCopiesBulkFeedstocksAndNeverReproducesTheOpticalStages() {
        for (var id : List.of("extendedpowah:superconductor", "minecraft:iron_ingot", "ae2:logic_processor"))
            assertTrue(materials().contains(id));
        for (var id : List.of("extendedpowah:dirac_core", "extendedpowah:vacuum_resonator",
                "extendedpowah:muon_catalyst", "minecraft:nether_star", "minecraft:barrel"))
            assertFalse(materials().contains(id));
        assertEquals(BigInteger.TEN.pow(20), LOT);
        assertTrue(GENERATION.covers(SYNTHESIS.times(BigInteger.TEN.pow(8))));
    }
}
