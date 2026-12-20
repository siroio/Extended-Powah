package dev.extendedpowah;

import java.util.ArrayList;
import java.util.List;

final class AcceleratorLayout {
    enum Kind { PIPE, COIL, CORE }
    record Part(int x, int y, int z, Kind kind) {}

    static final List<Part> PARTS = layout();

    private static List<Part> layout() {
        var parts = new ArrayList<Part>();
        for (int y = -4; y <= 4; y++) {
            for (int x = -10; x <= 10; x++) {
                for (int z = -10; z <= 10; z++) {
                    int a = Math.abs(x);
                    int b = Math.abs(z);
                    if (Math.abs(y) == 4) {
                        if (a + b <= 16 && (Math.max(a, b) == 10 || a + b >= 15)) {
                            parts.add(new Part(x, y, z, Kind.PIPE));
                        }
                    } else if (a == 8 && b == 8) {
                        parts.add(new Part(x, y, z, y == 0 ? Kind.CORE : Kind.COIL));
                    } else if ((x == 0 || z == 0) && a + b == 10) {
                        parts.add(new Part(x, y, z, Kind.COIL));
                    } else if (y == 0 && (x == 0 || z == 0) && a + b > 0 && a + b < 10) {
                        parts.add(new Part(x, y, z, Kind.PIPE));
                    }
                }
            }
        }
        return List.copyOf(parts);
    }
}
