package dev.extendedpowah;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

final class AcceleratorLayout {
    enum Kind { PIPE, COIL, CORE, TACHYON }
    record Part(int x, int y, int z, Kind kind) {}

    static final List<Part> PARTS = stage(List.of(), 0, 10, 4, 8, Kind.CORE);
    static final List<Part> GIANT = stage(PARTS, 10, 64, 24, 52, Kind.TACHYON);

    static int stage(Predicate<Part> present) {
        for (var part : PARTS) if (!present.test(part)) return 0;
        for (int i = PARTS.size(); i < GIANT.size(); i++) if (!present.test(GIANT.get(i))) return 1;
        return 2;
    }

    private static List<Part> stage(List<Part> inner, int start, int radius, int height, int diagonal, Kind core) {
        var parts = new ArrayList<>(inner);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int a = Math.abs(x);
                int b = Math.abs(z);
                int sum = a + b;
                if (sum <= 2 * diagonal && (Math.max(a, b) == radius || sum >= 2 * diagonal - 1)) {
                    parts.add(new Part(x, -height, z, Kind.PIPE));
                    parts.add(new Part(x, height, z, Kind.PIPE));
                }
                boolean corner = a == diagonal && b == diagonal;
                if (corner || ((x == 0 || z == 0) && sum == radius)) {
                    for (int y = 1 - height; y < height; y++) {
                        parts.add(new Part(x, y, z, corner && y == 0 ? core : Kind.COIL));
                    }
                } else if ((x == 0 || z == 0) && sum > start && sum < radius) {
                    parts.add(new Part(x, 0, z, Kind.PIPE));
                }
            }
        }
        return List.copyOf(parts);
    }
}
