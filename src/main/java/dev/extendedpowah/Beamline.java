package dev.extendedpowah;

import java.math.BigInteger;
import java.util.List;

import static java.math.BigInteger.TEN;
import static java.math.BigInteger.TWO;

final class Beamline {
    static final BigInteger LOT = TEN.pow(20);
    static final Flux GENERATION = flux(100);
    static final Flux SYNTHESIS = flux(92);
    static final int COOLANT = 250;

    enum Station {
        SEPARATOR("pair_separator"), SPLITTER("beam_splitter"), RECEIVER("beam_receiver"),
        CRYOSTAT("cryostat"), LAMINATOR("quantum_laminator"), CORE("dirac_core"),
        VAULT("resource_vault"), DRILL("strata_drill"), COLUMN("isotope_column"),
        COMPRESSOR("neutron_compressor"), FORGE("stellar_forge"), PULSAR("pulsar_core"),
        PEDESTAL("phase_pedestal"),
        HALOSCOPE("axion_haloscope"),
        TPC("neutralino_chamber"),
        COLLIDER("gravitino_collider"),
        INFLATOR("inflaton_chamber"),
        OBSERVATORY("planck_observatory"),
        EXTRACTOR("vacuum_extractor"), AMPLIFIER("ore_amplifier"),
        FIELD_CELL("field_cell"), CONTROL("spacetime_controller"),
        UNIVERSE("universe_seed"), RECOMBINER("particle_recombiner"),
        FIELD_REFINERY("field_refinery"), STAR_LOOM("star_loom");

        final String id;

        Station(String id) { this.id = id; }
    }

    static final List<String> ITEMS = List.of("cold_cartridge", "electron_bunch", "positron_bunch", "hot_cartridge",
            "photonic_lattice", "muon_catalyst", "tau_condensate", "phonon_crystal", "chiral_substrate",
            "left_winding", "right_winding", "electron_spectrum", "muon_spectrum", "tau_spectrum",
            "iron_isotope", "neutron_lamella", "quark_plasma",
            "axial_photon", "axion_echo", "axion_condensate",
            "nuclear_recoil", "veto_trace", "neutralino_relic",
            "slepton_bunch", "antislepton_bunch", "gravitino_residue",
            "vacuum_bubble", "expanded_domain", "inflaton_mode",
            "planck_clock", "planck_ruler", "planck_metric",
            "sideband_photon", "drift_electron", "secondary_muon", "relic_bubble", "metric_fluctuation",
            "casimir_plate", "stellar_nucleus",
            "horizon_shard", "stellar_crown",
            "antipacket", "am_lens", "binary_mass", "gw_lens", "vacuum_film", "ve_lens", "confluence_core");

    private static final List<String> MATERIALS = List.of("minecraft:iron_ingot", "minecraft:gold_ingot",
            "minecraft:copper_ingot", "minecraft:glass", "minecraft:redstone", "minecraft:quartz",
            "minecraft:obsidian", "minecraft:ender_pearl", "ae2:logic_processor", "ae2:engineering_processor",
            "extendedpowah:iron_dust", "extendedpowah:copper_dust", "extendedpowah:gold_dust",
            "extendedpowah:superconductor", "extendedpowah:copper_foil", "extendedpowah:photonic_wafer");

    static List<String> materials() { return MATERIALS; }

    record Part(String id, int count) {
        Part(String id) { this(id, 1); }
    }

    enum Process {
        SEPARATE(Station.SEPARATOR, 76,
                List.of(new Part("cold_cartridge"), new Part("crystal_graviton"), new Part("photon_capsule", 8)),
                new Part("electron_bunch", 6), new Part("positron_bunch", 6), new Part("hot_cartridge")),
        LATTICE(75, "photonic_lattice"),
        MUON(76, "muon_catalyst"),
        TAU(77, "tau_condensate"),
        ELECTRON_SCAN(99, "electron_spectrum"),
        MUON_SCAN(99, "muon_spectrum"),
        TAU_SCAN(99, "tau_spectrum"),
        RECOVER(Station.CRYOSTAT, 74, List.of(new Part("hot_cartridge"), new Part("photonic_lattice")),
                new Part("cold_cartridge"), new Part("phonon_crystal")),
        SUBSTRATE(Station.LAMINATOR, 78,
                List.of(new Part("phonon_crystal"), new Part("photonic_lattice"), new Part("photonic_wafer", 8)),
                new Part("chiral_substrate", 2)),
        LEFT(Station.LAMINATOR, 80,
                List.of(new Part("chiral_substrate"), new Part("muon_catalyst"), new Part("superconductor", 4)),
                new Part("left_winding")),
        RIGHT(Station.LAMINATOR, 80,
                List.of(new Part("chiral_substrate"), new Part("tau_condensate"), new Part("copper_foil", 4)),
                new Part("right_winding")),
        CORE(Station.LAMINATOR, 84,
                List.of(new Part("left_winding"), new Part("right_winding"), new Part("photonic_lattice"),
                        new Part("vacuum_resonator")), new Part("dirac_core")),
        ISOTOPE(Station.COLUMN, 100, List.of(new Part("electron_spectrum")), new Part("iron_isotope", 2)),
        NEUTRON(Station.COMPRESSOR, GENERATION.times(TWO),
                List.of(new Part("iron_isotope"), new Part("muon_spectrum")), new Part("neutron_lamella")),
        PLASMA(Station.COMPRESSOR, GENERATION.times(TWO),
                List.of(new Part("iron_isotope"), new Part("tau_spectrum")), new Part("quark_plasma")),
        PULSAR(Station.FORGE, 101, List.of(new Part("neutron_lamella"), new Part("quark_plasma"),
                new Part("dirac_core")), new Part("pulsar_core")),
        AXIAL(Station.HALOSCOPE, new Flux(TEN.pow(160), TEN.pow(80)),
                List.of(new Part("photonic_lattice"), new Part("photon_capsule", 8)),
                new Part("axial_photon", 6)),
        ECHO(Station.HALOSCOPE, new Flux(TEN.pow(164), TEN.pow(82)),
                List.of(new Part("axial_photon", 4), new Part("phonon_crystal")),
                new Part("axion_echo", 4)),
        AXION(Station.HALOSCOPE, new Flux(TEN.pow(172), TEN.pow(88)),
                List.of(new Part("axion_echo", 4), new Part("axial_photon", 2), new Part("vacuum_resonator")),
                new Part("axion_condensate", 16), new Part("sideband_photon")),
        RECOIL(Station.TPC, new Flux(TEN.pow(210), TEN.pow(88)),
                List.of(new Part("axion_condensate"), new Part("chiral_substrate"), new Part("electron_spectrum")),
                new Part("nuclear_recoil", 3)),
        VETO(Station.TPC, new Flux(TEN.pow(214), TEN.pow(90)),
                List.of(new Part("axion_condensate"), new Part("muon_spectrum"), new Part("tau_spectrum")),
                new Part("veto_trace", 2)),
        NEUTRALINO(Station.TPC, new Flux(TEN.pow(232), TEN.pow(92)),
                List.of(new Part("nuclear_recoil", 3), new Part("veto_trace", 2), new Part("cold_cartridge")),
                new Part("neutralino_relic", 16), new Part("drift_electron")),
        INJECTION(Station.COLLIDER, new Flux(TEN.pow(280), TEN.pow(94)),
                List.of(new Part("neutralino_relic"), new Part("left_winding"), new Part("dirac_core")),
                new Part("slepton_bunch", 4)),
        COUNTER(Station.COLLIDER, new Flux(TEN.pow(290), TEN.pow(96)),
                List.of(new Part("neutralino_relic"), new Part("right_winding"), new Part("quark_plasma")),
                new Part("antislepton_bunch", 4)),
        GRAVITINO(Station.COLLIDER, new Flux(TEN.pow(312), TEN.pow(98)),
                List.of(new Part("slepton_bunch", 4), new Part("antislepton_bunch", 4), new Part("axion_condensate")),
                new Part("gravitino_residue", 16), new Part("secondary_muon")),
        BUBBLE(Station.INFLATOR, new Flux(TEN.pow(362), TEN.pow(100)),
                List.of(new Part("gravitino_residue"), new Part("neutron_lamella")),
                new Part("vacuum_bubble", 3)),
        INFLATION(Station.INFLATOR, new Flux(TEN.pow(380), TEN.pow(106)),
                List.of(new Part("vacuum_bubble", 2), new Part("neutralino_relic"), new Part("pulsar_core")),
                new Part("expanded_domain", 2)),
        INFLATON(Station.INFLATOR, new Flux(TEN.pow(400), TEN.pow(110)),
                List.of(new Part("expanded_domain", 2), new Part("vacuum_bubble"), new Part("gravitino_residue")),
                new Part("inflaton_mode", 16), new Part("relic_bubble")),
        CLOCK(Station.OBSERVATORY, new Flux(TEN.pow(462), TEN.pow(116)),
                List.of(new Part("inflaton_mode"), new Part("axion_condensate"), new Part("pulsar_core")),
                new Part("planck_clock", 2)),
        ROD(Station.OBSERVATORY, new Flux(TEN.pow(480), TEN.pow(118)),
                List.of(new Part("inflaton_mode"), new Part("neutralino_relic"), new Part("gravitino_residue")),
                new Part("planck_ruler", 2)),
        PLANCK(Station.OBSERVATORY, new Flux(TEN.pow(500), TEN.pow(122)),
                List.of(new Part("planck_clock", 2), new Part("planck_ruler", 2), new Part("dirac_core")),
                new Part("planck_metric", 16), new Part("metric_fluctuation")),
        GENESIS(Station.OBSERVATORY, new Flux(TEN.pow(650), TEN.pow(154)),
                List.of(new Part("axion_condensate", 8), new Part("neutralino_relic", 8), new Part("gravitino_residue", 8), new Part("inflaton_mode", 8), new Part("planck_metric", 8), new Part("crystal_planck")),
                new Part("universe_seed", 1)),
        REFRACT(Station.RECOMBINER, new Flux(TEN.pow(156), TEN.pow(78)),
                List.of(new Part("sideband_photon"), new Part("photon_capsule", 8)),
                new Part("photonic_lattice", 4), new Part("phonon_crystal", 2)),
        RESOLVE(Station.RECOMBINER, new Flux(TEN.pow(212), TEN.pow(88)),
                List.of(new Part("drift_electron"), new Part("photonic_wafer", 4)),
                new Part("electron_spectrum", 2), new Part("muon_spectrum", 2),
                new Part("tau_spectrum", 2)),
        POLARIZE(Station.RECOMBINER, new Flux(TEN.pow(282), TEN.pow(94)),
                List.of(new Part("secondary_muon"), new Part("chiral_substrate", 2)),
                new Part("left_winding", 2), new Part("right_winding", 2)),
        NUCLEATE(Station.RECOMBINER, new Flux(TEN.pow(370), TEN.pow(102)),
                List.of(new Part("relic_bubble"), new Part("iron_isotope", 2)),
                new Part("neutron_lamella", 2), new Part("quark_plasma", 2)),
        STABILIZE(Station.RECOMBINER, new Flux(TEN.pow(464), TEN.pow(116)),
                List.of(new Part("metric_fluctuation"), new Part("antiproton_trap")),
                new Part("vacuum_resonator", 2)),
        MULTIPLY(Station.RECOMBINER, new Flux(TEN.pow(224), TEN.pow(90)),
                List.of(new Part("sideband_photon"), new Part("drift_electron"), new Part("beam_prism")),
                new Part("photon_multiplier")),
        ALIGN(Station.RECOMBINER, new Flux(TEN.pow(306), TEN.pow(96)),
                List.of(new Part("drift_electron"), new Part("secondary_muon"), new Part("chiral_substrate")),
                new Part("spin_aligner")),
        REFLECT(Station.RECOMBINER, new Flux(TEN.pow(388), TEN.pow(108)),
                List.of(new Part("secondary_muon"), new Part("relic_bubble"), new Part("neutron_lamella")),
                new Part("neutron_reflector")),
        CAVITY(Station.RECOMBINER, new Flux(TEN.pow(482), TEN.pow(118)),
                List.of(new Part("relic_bubble"), new Part("metric_fluctuation"),
                        new Part("vacuum_resonator")),
                new Part("vacuum_cavity")),
        TRAP(Station.RECOMBINER, new Flux(TEN.pow(488), TEN.pow(120)),
                List.of(new Part("metric_fluctuation"), new Part("sideband_photon"),
                        new Part("cold_cartridge")),
                new Part("pair_trap")),
        COHERENCE(Station.RECOMBINER, new Flux(TEN.pow(540), TEN.pow(136)),
                List.of(new Part("sideband_photon"), new Part("drift_electron"), new Part("secondary_muon"),
                        new Part("relic_bubble"), new Part("metric_fluctuation"),
                        new Part("crystal_planck")),
                new Part("coherence_array"));

        final Station station;
        final Flux cost;
        final List<Part> inputs;
        final List<Part> outputs;

        Process(int exponent, String product) {
            this(Station.SPLITTER, exponent, List.of(new Part("electron_bunch"), new Part("positron_bunch")),
                    new Part(product));
        }

        Process(Station station, int exponent, List<Part> inputs, Part... outputs) {
            this(station, flux(exponent), inputs, outputs);
        }

        Process(Station station, Flux cost, List<Part> inputs, Part... outputs) {
            this.station = station;
            this.cost = cost;
            this.inputs = inputs;
            this.outputs = List.of(outputs);
        }
    }

    static Flux flux(int exponent) {
        return new Flux(TEN.pow(exponent), TEN.pow(exponent - 4));
    }

    static int phase(int span, int offset, int tier, boolean near, boolean far) {
        return (span + 2 * offset + tier + (near ? 4 : 0) + (far ? 8 : 0)) % 12;
    }

    static Process tune(int west, int up, int east) {
        if (west % 4 != 0) return null;
        if (west == up && up == east) return Process.LATTICE;
        if ((west + 4) % 12 == up && (west + 8) % 12 == east) return Process.MUON;
        if ((west + 8) % 12 == up && (west + 4) % 12 == east) return Process.TAU;
        return null;
    }
}
