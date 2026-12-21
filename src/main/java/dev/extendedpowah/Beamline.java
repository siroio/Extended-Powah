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
        PEDESTAL("phase_pedestal");

        final String id;

        Station(String id) { this.id = id; }
    }

    static final List<String> ITEMS = List.of("cold_cartridge", "electron_bunch", "positron_bunch", "hot_cartridge",
            "photonic_lattice", "muon_catalyst", "tau_condensate", "phonon_crystal", "chiral_substrate",
            "left_winding", "right_winding", "electron_spectrum", "muon_spectrum", "tau_spectrum",
            "iron_isotope", "neutron_lamella", "quark_plasma");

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
                new Part("dirac_core")), new Part("pulsar_core"));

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
