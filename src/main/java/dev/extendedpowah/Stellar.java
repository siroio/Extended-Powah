package dev.extendedpowah;

import dev.extendedpowah.Beamline.Process;
import dev.extendedpowah.Fabrication.Part;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.math.BigInteger.*;

enum Stellar {
    ISOTOPE(Process.ISOTOPE, 3, 0, lots("minecraft:iron_ingot", 8),
            lots("minecraft:quartz", 4), lots("extendedpowah:copper_foil", 2)),
    NEUTRON(Process.NEUTRON, 5, 3, lots("minecraft:obsidian", 6),
            lots("extendedpowah:superconductor", 2), lots("ae2:engineering_processor", 1)),
    PLASMA(Process.PLASMA, 5, 12, lots("minecraft:gold_ingot", 6),
            lots("extendedpowah:photonic_wafer", 2), lots("ae2:logic_processor", 1)),
    PULSAR(Process.PULSAR, 7, 9, lots("minecraft:redstone", 64),
            lots("minecraft:glass", 16), lots("minecraft:diamond", 4)),
    AXION(Process.AXION, 22,
            "minecraft:copper_ingot", "extendedpowah:copper_foil", "minecraft:glass", "extendedpowah:photonic_wafer"),
    NEUTRALINO(Process.NEUTRALINO, 24,
            "minecraft:gold_ingot", "minecraft:quartz", "minecraft:obsidian", "extendedpowah:superconductor"),
    GRAVITINO(Process.GRAVITINO, 26,
            "extendedpowah:iron_dust", "extendedpowah:gold_dust", "extendedpowah:copper_dust", "minecraft:diamond"),
    INFLATON(Process.INFLATON, 28,
            "minecraft:glass", "minecraft:ender_pearl", "minecraft:blaze_powder", "extendedpowah:superconductor"),
    PLANCK(Process.PLANCK, 30,
            "extendedpowah:photonic_wafer", "extendedpowah:copper_foil", "extendedpowah:superconductor", "minecraft:netherite_scrap"),
    GENESIS(Process.GENESIS, 34,
            "minecraft:diamond", "minecraft:obsidian", "extendedpowah:superconductor", "extendedpowah:photonic_wafer");

    final Process recipe;
    final int radius;
    final int mask;
    final List<Part> parts;

    Stellar(Process recipe, int radius, int mask, Part... parts) {
        this.recipe = recipe;
        this.radius = radius;
        this.mask = mask;
        this.parts = List.of(parts);
    }

    Stellar(Process recipe, int exponent, String a, String b, String c, String d) {
        this(recipe, 0, 0, new Part(a, TEN.pow(exponent).multiply(BigInteger.valueOf(8))),
                new Part(b, TEN.pow(exponent).multiply(BigInteger.valueOf(4))),
                new Part(c, TEN.pow(exponent).multiply(TWO)), new Part(d, TEN.pow(exponent)));
    }

    private static Part lots(String item, long count) {
        return new Part(item, Beamline.LOT.multiply(BigInteger.valueOf(count)));
    }

    static Stellar from(Process recipe) {
        for (var plan : values()) if (plan.recipe == recipe) return plan;
        return null;
    }

    static boolean giant(int span, int west, int up, int east) {
        return span >= 64 && Math.min(west, Math.min(up, east)) >= 24;
    }

    static Process scan(Process process) {
        if (process == null) return null;
        return switch (process) {
            case LATTICE -> Process.ELECTRON_SCAN;
            case MUON -> Process.MUON_SCAN;
            case TAU -> Process.TAU_SCAN;
            default -> null;
        };
    }

    static final class Delivery {
        private Stellar plan;
        private final Map<Part, BigInteger> delivered = new HashMap<>();

        Stellar plan() { return plan; }
        BigInteger received(Part part) { return delivered.getOrDefault(part, ZERO); }
        BigInteger missing(Part part) { return part.amount().subtract(received(part)); }
        boolean complete() { return plan != null && plan.parts.stream().allMatch(p -> missing(p).signum() == 0); }

        BigInteger receive(Stellar target, Part part, BigInteger offer) {
            if (plan != null && plan != target || !target.parts.contains(part) || offer.signum() <= 0) return ZERO;
            var accepted = missing(part).min(offer);
            plan = target;
            delivered.merge(part, accepted, BigInteger::add);
            return accepted;
        }

        void clear() {
            plan = null;
            delivered.clear();
        }
    }
}
