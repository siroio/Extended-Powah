package dev.extendedpowah;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ComponentProgressionTest {
    private static final String EP = "extendedpowah:";
    private record Step(String output, Set<String> needs) {}
    private final List<Step> steps = new ArrayList<>();

    private void add(String output, Collection<String> inputs) {
        var needs = new HashSet<String>();
        for (var id : inputs) if (id.startsWith(EP)) needs.add(id.substring(EP.length()));
        steps.add(new Step(output,needs));
    }

    private void recipe(String id, boolean orb) throws Exception {
        var path = "/data/extendedpowah/recipe/" + (orb ? "energizing/" : "") + id + ".json";
        try (var stream = getClass().getResourceAsStream(path)) {
            assertNotNull(stream,path);
            var json = JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
            var materials = new ArrayList<com.google.gson.JsonElement>();
            if (orb) json.getAsJsonArray("ingredients").forEach(materials::add);
            else json.getAsJsonObject("key").entrySet().forEach(e -> materials.add(e.getValue()));
            add(id,materials.stream().map(m -> m.isJsonObject() ? m.getAsJsonObject().get("item").getAsString() : m.getAsString()).toList());
        }
    }

    private void facilities() throws Exception {
        try (var stream = getClass().getResourceAsStream("/assets/extendedpowah/guide/energizing.json")) {
            var orbs = JsonParser.parseReader(new InputStreamReader(stream,StandardCharsets.UTF_8)).getAsJsonObject();
            for (var id : orbs.keySet()) recipe(id,true);
        }
        for (var id : List.of("field_conduit","field_cell","field_probe","spacetime_controller")) recipe(id,false);
        add("quantum_ore", List.of(EP+"quantum_key"));
        add("quark_core",List.of(EP+"quantum_ore",EP+"particle_accelerator",EP+"photon_collector"));
        add("tachyon_particle",List.of(EP+"quark_core",EP+"particle_accelerator"));
        add("higgs_core",List.of(EP+"tachyon_core",EP+"particle_accelerator"));
        add("antiproton_trap",List.of(EP+"particle_accelerator_graviton",EP+"crystal_block_graviton"));
        add("vacuum_resonator",List.of(EP+"assembly_matrix",EP+"positron_trap",EP+"antiproton_trap",
                EP+"energy_cell_graviton",EP+"magnetic_coil_graviton"));
        for (var r : Industry.RECIPES) {
            if (!r.output().startsWith(EP) || Components.ITEMS.containsKey(r.output()) || r.input().startsWith("mekanism:")) continue;
            add(r.output().substring(EP.length()),List.of(EP+r.machine()+"_starter",r.input()));
        }
        for (var process : Beamline.Process.values()) {
            var needs = new ArrayList<String>();
            needs.add(EP+process.station.id);
            process.inputs.forEach(p -> needs.add(EP+p.id()));
            var facility = Frontier.of(process.station);
            if (facility != null) {
                needs.add(EP+"magnetic_coil_"+facility.previous());
                needs.add(EP+"energy_cell_"+facility.previous());
                needs.add(EP+"phase_pedestal");
            }
            if (process.station == Beamline.Station.SPLITTER)
                needs.addAll(List.of(EP+"beam_prism",EP+"beam_receiver"));
            if (process == Beamline.Process.RECOVER) needs.add(EP+"coolant_bucket_graviton");
            var plan = Stellar.from(process);
            if (plan != null) {
                needs.add(EP+"magnetic_coil_graviton");
                plan.parts.forEach(p -> needs.add(p.item()));
            }
            for (var p : process.outputs) add(p.id(),needs);
        }
        var casimir = new ArrayList<>(List.of(EP+"spacetime_controller",EP+"field_probe",EP+"field_cell",EP+"vacuum_cavity"));
        CosmicProgram.CASIMIR.inputs.forEach(p -> casimir.add(EP+p.id()));
        add("casimir_plate",casimir);
    }

    private Set<String> reachable() {
        var known = new HashSet<String>();
        int size;
        do {
            size = known.size();
            for (var step : steps) if (known.containsAll(step.needs)) known.add(step.output);
        } while (known.size() != size);
        return known;
    }

    @Test
    void allTiersReachTheirProductsThroughRealMachineAndFacilityPrerequisites() throws Exception {
        facilities();
        var targets = new HashSet<String>();
        for (var p : Components.PARTS) {
            var needs = new ArrayList<>(p.inputs());
            if (p.processed()) {
                var factory = Technology.ALL.stream().filter(s -> s.family().equals(p.station()) && s.rank()==p.minimum()).findFirst().orElseThrow();
                needs.add(EP+factory.id());
                assertEquals(p.energy(),Industry.fee(factory.family()).intValueExact());
            }
            add(p.id(),needs);
            targets.add(p.id());
        }
        for (var spec : Technology.ALL) {
            if (spec.line().bulkFluid()) continue;
            targets.add(spec.id());
            if (spec.workshop()!=null) {
                recipe(spec.id(),false);
                assertTrue(steps.getLast().needs.contains(spec.component().substring(EP.length())));
            } else {
                var needs = new ArrayList<>(List.of(spec.input(),spec.catalyst(),EP+"assembly_matrix"));
                if (spec.minimumCoil()>0) needs.add(EP+"magnetic_coil_"+Technology.STAGES.get(spec.minimumCoil()-1).id());
                if (spec.manufactured()) new Fabrication(spec).parts().forEach(p -> needs.add(p.item()));
                PhaseControl.program(spec,x -> false).forEach(layer -> needs.add(layer.item()));
                add(spec.id(),needs);
            }
        }
        assertEquals(858,targets.size());
        var known = reachable();
        targets.removeAll(known);
        assertTrue(targets.isEmpty(),() -> "Unreachable " + targets.stream().sorted().limit(12).toList());
        assertTrue(known.contains("casimir_plate"));
        var rotor = steps.stream().filter(s -> s.output.equals("induction_rotor_axion")).findFirst().orElseThrow();
        rotor.needs.add("casimir_plate");
        assertFalse(reachable().contains("neutralino_relic"));
    }

    @Test
    void everyComponentHasAUniqueFormulaAndAPathIntoAProduct() {
        assertEquals(552,Components.UPGRADES.size());
        var used = new HashSet<>(Components.UPGRADES.values());
        var keys = new HashSet<String>();
        for (int tier=0; tier<17; tier++) {
            int rank = tier;
            assertEquals(18,Components.PARTS.stream().filter(p -> p.rank()==rank).count());
        }
        for (var p : Components.PARTS.reversed()) {
            assertTrue(used.contains(p.item()),p.id());
            used.addAll(p.inputs());
            assertTrue(p.count()>0 && p.count()<=64);
            var sorted = p.inputs().stream().sorted().toList();
            assertTrue(keys.add(p.station()+sorted),p.id());
            if (p.inputs().contains(EP+"casimir_plate")) assertEquals(16,p.rank());
        }
        for (var spec : Technology.ALL) if (!spec.line().bulkFluid()) {
            assertEquals(spec.rank(),Components.ITEMS.get(spec.component()).rank(),spec.id());
            if (spec.tier()==1 && (spec.gear() || spec.kind().equals("factory"))) {
                assertEquals(EP+spec.family()+"_nitro",spec.input());
                assertNull(Technology.upgrade(spec.line().start()));
            }
        }
    }
}
