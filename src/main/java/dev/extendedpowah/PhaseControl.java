package dev.extendedpowah;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

final class PhaseControl {
    record Signal(int north, int east, int south, int west) {
        static final Signal ZERO = new Signal(0, 0, 0, 0);

        Signal mix(Signal previous) {
            int n = north + previous.east;
            int e = east + previous.south;
            int s = south + previous.west;
            int w = west + previous.north;
            int measuredNorth = (n + 2 * e) % 16;
            return new Signal(measuredNorth, (e + 3 * s) % 16, (s + 5 * w) % 16, (w + 7 * measuredNorth) % 16);
        }

        @Override
        public String toString() {
            return north + " / " + east + " / " + south + " / " + west;
        }
    }

    record Layer(String item, Signal target) {}

    static List<Layer> program(Technology.Spec spec, Predicate<String> available) {
        if (!spec.manufactured() || spec.tier() < 3) return List.of();
        return program(spec.tier(), Technology.ASSEMBLY.indexOf(spec) + 1, Signal.ZERO, available);
    }

    static int dial(Flux charge) {
        return (charge.energy().divide(Flux.POLARIZATION.energy()).intValue()
                + 3 * charge.particles().divide(Flux.POLARIZATION.particles()).intValue()) & 15;
    }

    static List<Layer> standardResonance(Predicate<String> available) {
        int d = dial(Flux.POLARIZATION);
        return resonance(new Signal(d, d, d, d), available);
    }

    static List<Layer> resonance(Signal charge, Predicate<String> available) {
        return program(5, 191, charge, available);
    }

    private static List<Layer> program(int tier, int recipe, Signal charge, Predicate<String> available) {
        var items = new ArrayList<String>();
        items.add("ae2:logic_processor");
        if (tier >= 4) {
            items.add(available.test("mekanism:alloy_atomic") ? "mekanism:alloy_atomic" : "ae2:engineering_processor");
            items.add("extendedpowah:photonic_wafer");
        }
        if (tier >= Technology.GRAVITON) {
            items.add("extendedpowah:superconductor");
            items.add("extendedpowah:copper_foil");
        }

        var layers = new ArrayList<Layer>();
        for (int i = 0; i < items.size(); i++) {
            int low = recipe % 16, high = recipe / 16;
            int n = (low + 3 * high + 5 * i) % 16;
            int e = (high + 7 * n + i) % 16;
            int s = (tier + e * (i + 3) + low) % 16;
            int w = (s * 5 + n * e + high + i) % 16;
            layers.add(new Layer(items.get(i), new Signal((n + charge.north()) % 16, (e + charge.east()) % 16,
                    (s + charge.south()) % 16, (w + charge.west()) % 16)));
            charge = new Signal(charge.east(), charge.south(), charge.west(), charge.north());
        }
        return List.copyOf(layers);
    }
}
