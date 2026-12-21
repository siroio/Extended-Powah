package dev.extendedpowah;

import dev.extendedpowah.Beamline.Part;
import dev.extendedpowah.Beamline.Process;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class TraceTest {
    private static final List<String> TRACES = List.of("sideband_photon", "drift_electron",
            "secondary_muon", "relic_bubble", "metric_fluctuation");

    @Test
    void onlyTheThirdRunOfEachFacilityHasOneGuaranteedTracePerSixteenProducts() {
        for (var line : Frontier.values()) {
            String trace = TRACES.get(line.tier - 6);
            for (var run : line.runs) {
                var products = run.recipe().outputs;
                if (run == line.runs.get(2)) {
                    assertEquals(16, products.getFirst().count());
                    assertEquals(List.of(products.getFirst(), new Part(trace)), products);
                } else assertEquals(1, products.size());
            }
            assertFalse(BulkStock.ALLOWED.contains("extendedpowah:" + trace));
            assertFalse(Beamline.materials().contains("extendedpowah:" + trace));
        }
    }

    @Test
    void everyTraceHasOneIndividualUseTwoPairingsAndOneSharedEndgameUpgrade() {
        var recipes = Arrays.stream(Process.values())
                .filter(r -> r.station.id.equals("particle_recombiner")).toList();
        assertEquals(11, recipes.size());
        for (String trace : TRACES) {
            var counts = recipes.stream().filter(r -> r.inputs.contains(new Part(trace)))
                    .map(r -> r.inputs.stream().filter(p -> TRACES.contains(p.id())).count()).sorted().toList();
            assertEquals(List.of(1L, 2L, 2L, 5L), counts, trace);
        }
        var modules = Set.of("photon_multiplier", "spin_aligner", "neutron_reflector", "vacuum_cavity",
                "pair_trap", "coherence_array");
        assertEquals(modules, recipes.stream().flatMap(r -> r.outputs.stream()).map(Part::id)
                .filter(modules::contains).collect(Collectors.toSet()));
        for (var recipe : recipes) {
            assertTrue(recipe.inputs.size() <= 6);
            assertTrue(recipe.outputs.size() <= 3);
            assertTrue(recipe.outputs.stream().noneMatch(p -> TRACES.contains(p.id())));
            assertTrue(recipe.inputs.stream().anyMatch(p -> !TRACES.contains(p.id())));
            assertTrue(recipe.cost.energy().signum() > 0 && recipe.cost.particles().signum() > 0);
        }
    }
}
