package dev.extendedpowah;

import java.math.BigInteger;
import java.util.List;
import java.util.stream.Stream;

enum Strata {
    QUARK("quark_core", 12, 20), TACHYON("tachyon_core", 16, 32),
    HIGGS("higgs_core", 20, 56), PULSAR("pulsar_core", 28, 104),
    GRAVITINO("plasma_source_gravitino", 30, 116),
    INFLATON("plasma_source_inflaton", 32, 132),
    PLANCK("plasma_source_planck", 34, 156);

    static final List<String> SAMPLES = Stream.concat(
            Stream.of("iron_ingot", "gold_ingot", "copper_ingot", "raw_iron", "raw_gold", "raw_copper",
                    "ancient_debris", "glass", "quartz", "redstone", "brick", "coal", "obsidian",
                    "magma_block", "blaze_powder", "blue_ice", "diamond", "netherite_scrap",
                    "ender_pearl", "amethyst_shard", "blaze_rod").map(id -> "minecraft:" + id),
            Stream.of("quantum_ore", "quantum_alloy", "quark_core", "tachyon_particle", "higgs_core")
                    .map(id -> "extendedpowah:" + id)).toList();

    final String base;
    final int exponent;
    final Flux cost;

    Strata(String id, int exponent, int fee) {
        base = "extendedpowah:" + id;
        this.exponent = exponent;
        cost = Beamline.flux(fee);
    }

    BigInteger yield() { return BigInteger.TEN.pow(exponent); }

    Flux fee(String id) {
        return switch (id) {
            case "extendedpowah:quantum_alloy" -> cost.times(BigInteger.TEN.pow(2));
            case "extendedpowah:quark_core" -> cost.times(BigInteger.TEN.pow(4));
            case "extendedpowah:tachyon_particle" -> cost.times(BigInteger.TEN.pow(8));
            case "extendedpowah:higgs_core" -> cost.times(BigInteger.TEN.pow(20));
            default -> cost;
        };
    }
}
