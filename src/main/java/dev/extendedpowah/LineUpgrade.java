package dev.extendedpowah;

import dev.extendedpowah.Beamline.Part;
import dev.extendedpowah.Beamline.Process;

import java.util.List;

enum LineUpgrade {
    PHOTOMULTIPLIER("photon_multiplier", 4),
    ALIGNER("spin_aligner", 2),
    REFLECTOR("neutron_reflector", 2),
    CAVITY("vacuum_cavity", 2),
    TRAP("pair_trap", 8),
    ARRAY("coherence_array", 2);

    static final List<Process> ROUTES = List.of(
            Process.REFRACT, Process.RESOLVE, Process.POLARIZE, Process.NUCLEATE, Process.STABILIZE,
            Process.MULTIPLY, Process.ALIGN, Process.REFLECT, Process.CAVITY, Process.TRAP, Process.COHERENCE);

    final String id;
    final int factor;

    LineUpgrade(String id, int factor) {
        this.id = id;
        this.factor = factor;
    }

    static LineUpgrade forRecipe(Process recipe) {
        return switch (recipe.station) {
            case SPLITTER -> PHOTOMULTIPLIER;
            case LAMINATOR -> ALIGNER;
            case COLUMN, COMPRESSOR, FORGE -> REFLECTOR;
            case SEPARATOR, CRYOSTAT -> TRAP;
            case RECOMBINER -> switch (recipe) {
                case REFRACT, RESOLVE, POLARIZE, NUCLEATE, STABILIZE -> CAVITY;
                default -> null;
            };
            case HALOSCOPE, TPC, COLLIDER, INFLATOR, OBSERVATORY -> recipe == Process.GENESIS ? null : ARRAY;
            default -> null;
        };
    }

    List<Part> products(Process recipe) {
        return recipe.outputs.stream().map(part -> {
            if (this == ARRAY && part != recipe.outputs.getFirst()) return part;
            if (this == TRAP && part.id().endsWith("_cartridge")) return part;
            return new Part(part.id(), part.count() * factor);
        }).toList();
    }
}
