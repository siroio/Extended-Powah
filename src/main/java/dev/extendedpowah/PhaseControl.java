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
        var items = new ArrayList<String>();
        items.add("ae2:logic_processor");
        if (spec.tier() >= 4)
            items.add(available.test("mekanism:alloy_atomic") ? "mekanism:alloy_atomic" : "ae2:engineering_processor");
        if (spec.tier() == 5) items.add("extendedpowah:photonic_wafer");
        if (spec.tier() >= 4 && available.test("megacells:accumulation_processor")) items.add("megacells:accumulation_processor");
        if (spec.tier() == 5 && available.test("insaneae:insane_processor")) items.add("insaneae:insane_processor");

        int recipe = Technology.ASSEMBLY.indexOf(spec) + 1;
        var layers = new ArrayList<Layer>();
        for (int i = 0; i < items.size(); i++) {
            int low = recipe % 16, high = recipe / 16;
            int n = (low + 3 * high + 5 * i) % 16;
            int e = (high + 7 * n + i) % 16;
            int s = (spec.tier() + e * (i + 3) + low) % 16;
            int w = (s * 5 + n * e + high + i) % 16;
            layers.add(new Layer(items.get(i), new Signal(n, e, s, w)));
        }
        return List.copyOf(layers);
    }
}
