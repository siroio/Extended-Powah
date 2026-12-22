package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FieldGearTest {
    @Test
    void eitherTrackCanBeFullyTunedWithoutSkippingATierOrSpendingMoreThanOneStack() {
        var buttons = new java.util.HashSet<Integer>();
        for (var track : GearTuning.TRACKS) {
            for (int step = 0; step < GearTuning.MAX; step++) {
                assertTrue(buttons.add(track.button(step)));
                assertEquals(4 << step, GearTuning.cost(step));
                assertTrue(GearTuning.cost(step) <= 64);
            }
        }
        assertEquals(10, buttons.size());
        for (var family : Technology.ALL.stream().filter(Technology.Spec::gear).toList()) {
            for (var track : GearTuning.TRACKS)
                for (int step = 0; step < GearTuning.MAX; step++)
                    assertTrue(track.value(family, step + 1) > track.value(family, step), family.id());
        }
        assertEquals(910, GearTuning.OUTPUT.value(Technology.byId("resonance_drill_planck"), 5));
        assertEquals(2.5, GearTuning.CONTROL.value(Technology.byId("resonance_drill_starter"), 5));
        assertEquals(30, GearTuning.OUTPUT.value(Technology.byId("flux_probe_planck"), 5));
        assertEquals(72, GearTuning.CONTROL.value(Technology.byId("gravity_ring_planck"), 5));
    }

    @Test
    void elevenEquipmentLinesReachPlanckWithoutChangingExistingPhaseCodes() {
        var gear = Technology.ASSEMBLY.stream().filter(spec -> spec.kind().equals("gear")).toList();
        assertEquals(110, gear.size());
        assertEquals(gear, Technology.ASSEMBLY.subList(331, Technology.ASSEMBLY.size()));
        var traces = List.of("sideband_photon", "drift_electron", "secondary_muon", "relic_bubble", "metric_fluctuation");
        for (var family : List.of("resonance_drill", "phase_blade", "frame_projector", "flux_probe",
                "gravity_ring", "reach_bracelet", "vitality_necklace", "field_helmet", "field_chestplate",
                "field_leggings", "field_boots")) {
            for (int tier = 1; tier <= 10; tier++) {
                var stage = Technology.STAGES.get(tier - 1);
                var spec = Technology.byId(family + "_" + stage.id());
                assertEquals("gear", spec.kind());
                assertSame(spec, Technology.upgrade(spec.input()));
                assertTrue(Components.ITEMS.get(spec.catalyst()).inputs().contains("extendedpowah:" + (tier <= 5 ? "capacitor_" + stage.id() : traces.get(tier - 6))));
                assertEquals(tier <= 5 ? 0 : tier - 1, spec.minimumCoil());
                assertEquals(1, spec.count());
                assertFalse(spec.manufactured());
                assertTrue(spec.cost().particles().signum() > 0);
            }
        }
    }

    @Test
    void workbenchGearProgressesThroughAllSevenPowahRanksBeforePhoton() {
        var ranks = List.of("starter", "basic", "hardened", "blazing", "niotic", "spirited", "nitro");
        var families = Technology.ALL.stream().filter(s -> s.gear() && s.tier() == 1).toList();
        assertEquals(11, families.size());
        assertEquals(187, Technology.ALL.stream().filter(Technology.Spec::gear).count());
        for (var photon : families) {
            String previous = null;
            double rating = 0;
            for (var rank : ranks) {
                var gear = Technology.byId(photon.family() + "_" + rank);
                assertNotNull(gear, rank);
                assertTrue(gear.gear() && gear.workshop() != null);
                assertEquals(Flux.EMPTY, gear.cost());
                assertEquals(2, gear.catalystCount());
                if (previous != null) assertEquals(previous, gear.input());
                assertTrue(gear.rating() > rating, gear.id());
                rating = gear.rating();
                previous = "extendedpowah:" + gear.id();
            }
            assertTrue(photon.rating() > rating);
            assertSame(photon, Technology.upgrade(previous));
            assertSame(photon, Technology.upgrade(photon.input()));
        }
    }
}
