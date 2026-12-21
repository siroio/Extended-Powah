package dev.extendedpowah;

import java.util.ArrayList;
import java.util.List;

import static java.lang.Math.*;

final class AcceleratorShell {
    record Vertex(float x, float y, float z, int color) {}
    private record Section(double offset, double height, int color) {}

    static final int ASSEMBLY_STAGE = 3;
    static final int LIGHT = 0x8ffaff;
    private static final int TRIM = 0x217da2;
    private static final int GOLD = 0xffb352;
    private static final int BLACK = 0x09101b;
    private static final int STEEL = 0x384861;
    private static final int EDGE = 0x758ead;
    private static final int PLATE = 0xaabbd1;
    private static final int DARK = 0x1a283d;
    static final AcceleratorShell MATRIX = new AcceleratorShell(3, 2, 3, 0.70);
    static final AcceleratorShell INNER = new AcceleratorShell(10, 4, 8, 1);
    static final AcceleratorShell OUTER = new AcceleratorShell(64, 24, 52, 2.3);

    private final List<Vertex> geometry = new ArrayList<>();
    private final int radius;
    private final double corner;
    private final double scale;

    private AcceleratorShell(int radius, int height, int diagonal, double scale) {
        this.radius = radius;
        this.corner = 2 * diagonal - radius - 0.5;
        this.scale = scale;
        ring(height);
        ring(-height);
        if (radius == 3) {
            assembly();
            new InstrumentShell(geometry, false, LIGHT).matrix();
            return;
        }
        for (int i = 0; i < 8; i++) {
            double angle = i * PI / 4;
            double distance = i % 2 == 0 ? radius : diagonal * sqrt(2);
            double x = cos(angle) * distance, z = sin(angle) * distance;
            tower(x, z, height);
            if (i % 2 == 0) arm(angle, radius == 10 ? 0 : 10, distance);
        }
        if (radius == 10) chamber();
        new InstrumentShell(geometry, true, LIGHT).accelerator(radius, height, scale);
    }

    List<Vertex> vertices() {
        return geometry;
    }

    private void vertex(double x, double y, double z, int color) {
        geometry.add(new Vertex((float) x + 0.5F, (float) y + 0.5F, (float) z + 0.5F, color));
    }

    private void ring(double y) {
        Section[] profile = {
                new Section(-1.3, -0.57, DARK), new Section(-1.3, 0.52, EDGE),
                new Section(-0.91, 0.91, STEEL), new Section(-0.61, 0.91, BLACK),
                new Section(-0.45, 0.74, TRIM), new Section(-0.21, 0.74, LIGHT),
                new Section(0.21, 0.74, TRIM), new Section(0.45, 0.74, DARK),
                new Section(0.61, 0.91, PLATE), new Section(0.91, 0.91, EDGE),
                new Section(1.3, 0.52, STEEL), new Section(1.3, 0.23, BLACK),
                new Section(1.23, 0.14, TRIM), new Section(1.23, 0.052, LIGHT),
                new Section(1.23, -0.052, TRIM), new Section(1.23, -0.14, BLACK),
                new Section(1.3, -0.23, DARK), new Section(1.3, -0.57, STEEL),
                new Section(0.9, -0.95, DARK), new Section(-0.9, -0.95, BLACK)
        };
        for (int side = 0; side < 8; side++) {
            for (int i = 0; i < profile.length; i++) {
                var a = profile[i];
                var b = profile[(i + 1) % profile.length];
                band(side, 0, 1, y, a.offset, a.height, b.offset, b.height, a.color);
            }
            int panels = (side % 2 == 0 ? 4 : 2) * (radius == 10 ? 1 : 3);
            for (int j = 0; j < panels; j++) {
                double t = (j + 0.5) / panels;
                double w = 0.29 / panels;
                band(side, t - w, t + w, y, 1.308, 0.24, 1.308, 0.51, EDGE);
                band(side, t - w, t + w, y, 1.308, -0.47, 1.308, -0.3, STEEL);
                band(side, t - w, t + w, y, -0.95, 0.92, -0.63, 0.92, EDGE);
                band(side, t - w, t - w * 0.8, y, 1.32, 0.27, 1.32, 0.47, GOLD);
                band(side, t - w, t + w, y, -1.31, 0.12, -1.31, -0.12, TRIM);
            }
        }
    }

    private void band(int side, double from, double to, double y, double d0, double h0, double d1, double h1, int color) {
        edge(side, from, d0, y + h0 * scale, color);
        edge(side, to, d0, y + h0 * scale, color);
        edge(side, to, d1, y + h1 * scale, color);
        edge(side, from, d1, y + h1 * scale, color);
    }

    private void edge(int side, double t, double offset, double y, int color) {
        double r = radius + offset * scale;
        double c = corner + offset * scale * (sqrt(2) - 1);
        double x = side % 2 == 0 ? r : r + (c - r) * t;
        double z = side % 2 == 0 ? (2 * t - 1) * c : c + (r - c) * t;
        double a = (side / 2) * PI / 2;
        vertex(x * cos(a) - z * sin(a), y, z * cos(a) + x * sin(a), color);
    }

    private void tower(double x, double z, int h) {
        double s = scale;
        lathe(x, z, 8, new Section(0.94 * s, -h, STEEL), new Section(0.94 * s, h, STEEL));
        for (int sign : new int[]{-1, 1}) {
            lathe(x, z, 8, new Section(1.0 * s, sign * 0.6 * s, DARK),
                    new Section(1.0 * s, sign * (h - 1.6 * s), STEEL),
                    new Section(1.33 * s, sign * (h - 1.27 * s), TRIM),
                    new Section(1.33 * s, sign * (h - 1.11 * s), LIGHT),
                    new Section(1.33 * s, sign * (h - 1.02 * s), STEEL),
                    new Section(1.62 * s, sign * (h - 0.72 * s), DARK),
                    new Section(1.62 * s, sign * (h + 0.64 * s), EDGE),
                    new Section(1.27 * s, sign * (h + 1.02 * s), STEEL),
                    new Section(0.8 * s, sign * (h + 1.02 * s), BLACK),
                    new Section(0.61 * s, sign * (h + 0.96 * s), TRIM),
                    new Section(0.45 * s, sign * (h + 0.96 * s), LIGHT),
                    new Section(0, sign * (h + 0.96 * s), BLACK));
        }
        lathe(x, z, 8, new Section(0.94 * s, -0.95 * s, STEEL), new Section(1.16 * s, -0.71 * s, DARK),
                new Section(1.16 * s, -0.29 * s, STEEL), new Section(1.08 * s, -0.18 * s, GOLD),
                new Section(1.08 * s, 0.18 * s, BLACK), new Section(1.16 * s, 0.29 * s, STEEL),
                new Section(1.16 * s, 0.71 * s, EDGE), new Section(0.94 * s, 0.95 * s, STEEL));
        for (int i = 0; i < 4; i++) {
            double a = i * PI / 2;
            double px = x + 0.96 * s * cos(a), pz = z + 0.96 * s * sin(a);
            lathe(px, pz, 6, new Section(0.103 * s, 0.72 * s - h, TRIM),
                    new Section(0.103 * s, h - 0.72 * s, TRIM));
        }
    }

    private void lathe(double x, double z, int steps, Section... sections) {
        for (int i = 0; i < steps; i++) {
            double a = TAU * (i - 0.5) / steps, b = TAU * (i + 0.5) / steps;
            for (int j = 1; j < sections.length; j++) {
                var lower = sections[j - 1];
                var upper = sections[j];
                int color = lower.color;
                if (color != LIGHT && color != GOLD && color != TRIM && abs(lower.height - upper.height) > 0.02) {
                    double k = 0.8 + 0.24 * cos(a + 0.5);
                    color = ((int) ((color >> 16) * k) << 16) | ((int) (((color >> 8) & 255) * k) << 8)
                            | (int) ((color & 255) * k);
                }
                vertex(x + lower.offset * cos(a), lower.height, z + lower.offset * sin(a), color);
                vertex(x + upper.offset * cos(a), upper.height, z + upper.offset * sin(a), color);
                vertex(x + upper.offset * cos(b), upper.height, z + upper.offset * sin(b), color);
                vertex(x + lower.offset * cos(b), lower.height, z + lower.offset * sin(b), color);
            }
        }
    }

    private void arm(double angle, int start, double end) {
        for (int i = 0; i < 12; i++) {
            double a = TAU * i / 12, b = TAU * (i + 1) / 12;
            int color = switch (i) {
                case 2, 3 -> TRIM;
                case 0, 5 -> EDGE;
                case 1, 4 -> STEEL;
                default -> DARK;
            };
            double width = radius == 10 ? 0.81 : 1.15;
            spoke(angle, start, a, width, color);
            spoke(angle, end, a, width, color);
            spoke(angle, end, b, width, color);
            spoke(angle, start, b, width, color);
        }
    }

    private void spoke(double angle, double r, double a, double width, int color) {
        double d = width * cos(a);
        vertex(r * cos(angle) - d * sin(angle), width * sin(a), r * sin(angle) + d * cos(angle), color);
    }

    private void assembly() {
        for (int x : new int[]{-3, 3}) for (int z : new int[]{-3, 3}) {
            lathe(x, z, 8, new Section(0.79, -2.49, STEEL), new Section(0.79, 2.49, STEEL));
            for (int sign : new int[]{-1, 1}) {
                lathe(x, z, 8, new Section(0.85, 0, BLACK), new Section(0.85, sign * 0.12, LIGHT),
                        new Section(0.85, sign * 0.18, DARK), new Section(0.93, sign * 0.32, STEEL),
                        new Section(0.93, sign * 0.68, GOLD), new Section(0.93, sign * 0.72, DARK),
                        new Section(0.83, sign, EDGE), new Section(0.83, sign * 1.32, BLACK),
                        new Section(1.06, sign * 1.48, TRIM), new Section(1.06, sign * 1.56, STEEL),
                        new Section(1.06, sign * 2.32, EDGE), new Section(0.88, sign * 2.61, PLATE),
                        new Section(0.57, sign * 2.61, DARK), new Section(0.47, sign * 2.57, LIGHT),
                        new Section(0, sign * 2.57, BLACK));
            }
        }
        lathe(0, 0, 12, new Section(0, -0.64, DARK), new Section(0.9, -0.64, TRIM),
                new Section(0.9, -0.51, EDGE), new Section(1.01, -0.42, DARK),
                new Section(1.01, -0.13, LIGHT), new Section(1.01, -0.05, TRIM),
                new Section(0.89, 0.10, STEEL), new Section(0.89, 0.43, EDGE),
                new Section(0.70, 0.61, BLACK), new Section(0.50, 0.61, LIGHT),
                new Section(0.40, 0.61, TRIM), new Section(0, 0.61, BLACK));
    }

    private void chamber() {
        lathe(0, 0, 24, new Section(0, -1.75, BLACK), new Section(1.4, -1.75, DARK),
                new Section(2.2, -1.16, TRIM), new Section(2.2, -1.04, STEEL),
                new Section(2.43, -0.91, DARK), new Section(2.43, 0.64, STEEL),
                new Section(2.31, 0.83, BLACK), new Section(2.31, 0.94, LIGHT),
                new Section(2.31, 1.05, EDGE), new Section(2.04, 1.36, PLATE),
                new Section(1.8, 1.36, STEEL), new Section(1.5, 1.16, BLACK),
                new Section(1.5, 0.93, TRIM), new Section(1.22, 0.94, LIGHT),
                new Section(1.07, 0.94, TRIM), new Section(0.72, 0.71, LIGHT),
                new Section(0, 0.71, LIGHT));
    }
}
