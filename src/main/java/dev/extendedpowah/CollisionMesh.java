package dev.extendedpowah;

import static java.lang.Math.*;

final class CollisionMesh {
    interface Vertex {
        void put(double x, double y, double z, int rgb, double alpha);
    }

    private static final int WHITE = 0xfaffff;
    private static final int BLUE = 0x1774ff;
    private static final int CYAN = 0x3df9ff;
    private static final int PINK = 0xff3bb9;
    private static final int GOLD = 0xffb239;

    private final Vertex vertex;
    private final double tick;
    private final double radius;
    private final double height;
    private final double scale;
    private final double power;

    private CollisionMesh(Vertex vertex, double tick, boolean giant) {
        this.vertex = vertex;
        this.tick = tick;
        radius = giant ? 64 : 10;
        height = giant ? 24 : 4;
        scale = radius / 10;
        power = min(1, min(tick / 12, (QuantumShow.COLLISION.duration - tick) / 12));
    }

    static void draw(double tick, boolean giant, Vertex out) {
        if (tick < 0 || tick >= QuantumShow.COLLISION.duration) return;
        var mesh = new CollisionMesh(out, tick, giant);
        mesh.render(giant);
    }

    private void render(boolean giant) {
        double age = tick - QuantumShow.IMPACT;
        double charge = min(1, tick / 100);
        double spin = 0.021 * tick + 0.00046 * tick * tick;
        double focus = 0.15 + charge * charge * 0.85;
        double r = scale * focus * (age < 0 ? 1.6 : 1.6 + 2.4 * exp(-age * 0.11));

        if (age >= 0) {
            double reach = (giant ? 240 : 120) * min(1, (age + 1) / 5);
            double width = scale * (0.45 + 0.8 * exp(-age * 0.15)) * min(1, (44 - age) / 15);
            column(0, 0, -reach * 0.5, reach, width, CYAN);
            for (int i = 0; i < 12; i++) {
                double angle = TAU * i / 12 + spin;
                double offset = width * (2.2 + 0.9 * sin(angle * 3 + tick * 0.4));
                double y = (age * 3 + i * 21) % 84 - 28;
                cylinder(offset * cos(angle), offset * sin(angle), y, y + 12 + i, width * 0.06, 8, WHITE, 0.78);
            }
        } else {
            column(0, 0, -height * focus, height * focus, 0.15 * scale * focus, PINK);
        }
        for (int i = 0; i < 8; i++) {
            double angle = TAU * i / 8;
            double x = cos(angle) * (i % 2 == 0 ? radius : (giant ? 52 : 8) * sqrt(2));
            double z = sin(angle) * (i % 2 == 0 ? radius : (giant ? 52 : 8) * sqrt(2));
            double dy = (height + 1.2 * scale) * min(1, tick / 38);
            cylinder(x, z, -dy, dy, 0.66, 12, i % 2 == 0 ? CYAN : PINK, 0.19 * focus);
            if (tick >= 64 && age < 16) {
                double h = (height + 3 * scale) * min(1, (tick - 64) / 15);
                column(x, z, -h, h, 0.12 * sqrt(scale), i % 2 == 0 ? CYAN : GOLD);
            }
        }

        for (int sign : new int[]{-1, 1}) {
            int color = sign == 1 ? CYAN : PINK;
            lanes(sign, giant, color);
            double y = sign * (height + 1.1 * scale);
            dial(radius * 0.84, y, spin * sign, color, focus);
            dial(r * 1.4, sign * 0.95 * scale, -spin * sign * 1.6, GOLD, 1);
            if (age >= 0) {
                double shock = radius * (0.18 + 2.2 * (1 - exp(-age / 13)));
                double alpha = max(0, 1 - age / 32);
                arc(shock, sign * scale * (1.2 + age * 0.09), 0, TAU, scale * 0.15, WHITE, alpha, 96);
                arc(shock, sign * scale * (1.2 + age * 0.09), 0, TAU, scale * 0.85, color, alpha * 0.28, 96);
                arc(shock * 0.92, sign * scale * 1.4, 0, TAU, scale * 0.06, color, alpha * 0.8, 96);
                double h = sign * min(giant ? 112 : 45, height + (age + 1) * scale);
                dial(radius * 0.6, h, -spin * sign, color, 0.85);
            }
        }
        if (tick > 35) {
            for (int i = 0; i < 3; i++) {
                orbit(r * (1.1 + i * 0.26), spin + i * TAU / 3, tick * 0.06 + i, i == 0 ? GOLD : CYAN);
            }
        }
    }

    private void column(double x, double z, double low, double high, double w, int color) {
        cylinder(x, z, low, high, w * 0.54, 16, WHITE, 1);
        cylinder(x, z, low, high, w * 0.78, 16, color, 0.92);
        cylinder(x, z, low, high, w, 16, color, 0.55);
        for (int i = 1; i < 9; i++) {
            cylinder(x, z, low, high, w * (1 + i * 0.45), 24, i < 4 ? color : BLUE, 0.23 * exp(-0.32 * i));
        }
    }

    private void cylinder(double x, double z, double low, double high, double r, int steps, int color, double alpha) {
        for (int i = 0; i < steps; i++) {
            double a = TAU * i / steps;
            double b = TAU * (i + 1) / steps;
            double x0 = x + r * cos(a), z0 = z + r * sin(a);
            double x1 = x + r * cos(b), z1 = z + r * sin(b);
            vertex.put(x0, low, z0, color, alpha * power);
            vertex.put(x0, high, z0, color, alpha * power);
            vertex.put(x1, high, z1, color, alpha * power);
            vertex.put(x1, low, z1, color, alpha * power);
        }
    }

    private void lanes(int sign, boolean giant, int color) {
        double t = min(1, tick / 72);
        double spin = TAU * (t + 3 * t * t) * sign;
        double y = sign * (height + 0.67);
        double size = sqrt(scale);
        for (int i = 0; i < 128; i++) {
            double a = TAU * i / 128;
            double b = TAU * (i + 1) / 128;
            double r0 = octagon(a, giant);
            double r1 = octagon(b, giant);
            double pulse = pow(0.5 + 0.5 * cos(4 * (a - spin)), 6);
            double w = size * (0.052 + 0.13 * pulse);
            strip(a, b, r0, r1, y, w, pulse > 0.65 ? WHITE : color, 0.45 + 0.55 * pulse);
            strip(a, b, r0, r1, y, w * 4, color, 0.1 + 0.25 * pulse);
        }
    }

    private double octagon(double angle, boolean giant) {
        double x = abs(cos(angle)), z = abs(sin(angle));
        return min(radius / max(x, z), (giant ? 104 : 16) / (x + z));
    }

    private void dial(double r, double y, double angle, int color, double alpha) {
        double w = 0.008 * r;
        arc(r, y, angle, TAU, w, color, alpha, 72);
        arc(r, y, angle, TAU, w * 5, color, alpha * 0.22, 72);
        arc(r * 0.85, y, angle, TAU, w * 0.55, WHITE, alpha * 0.6, 72);
        for (int i = 0; i < 12; i++) {
            double a = angle + i * TAU / 12;
            arc(r * 0.945, y, a, TAU / 16, w * 1.2, color, alpha, 6);
            arc(r * 1.04, y, a, 0.018, w * (i % 3 == 0 ? 10 : 5), WHITE, alpha, 1);
            if (i % 3 == 0) {
                strip(a, a + PI / 2, r * 0.84, r * 0.84, y, w * 0.9, color, alpha * 0.75);
                strip(a + PI / 4, a + 3 * PI / 4, r * 0.84, r * 0.84, y, w * 0.9, color, alpha * 0.75);
            }
        }
    }

    private void arc(double r, double y, double a, double span, double w, int color, double alpha, int count) {
        if (alpha <= 0) return;
        for (int i = 0; i < count; i++) {
            strip(a + span * i / count, a + span * (i + 1) / count, r, r, y, w, color, alpha);
        }
    }

    private void strip(double a, double b, double r0, double r1, double y, double w, int color, double alpha) {
        for (int sign = -1; sign <= 1; sign += 2) {
            double width = w * sign;
            vertex.put((r0 - width) * cos(a), y, (r0 - width) * sin(a), color, alpha * power);
            vertex.put((r0 + width) * cos(a), y, (r0 + width) * sin(a), color, alpha * power);
            vertex.put((r1 + width) * cos(b), y, (r1 + width) * sin(b), color, alpha * power);
            vertex.put((r1 - width) * cos(b), y, (r1 - width) * sin(b), color, alpha * power);
        }
    }

    private void orbit(double r, double angle, double tilt, int color) {
        double x = cos(angle), z = sin(angle);
        for (int i = 0; i < 64; i++) {
            for (int face = -1; face <= 1; face += 2) {
                for (int j = 0; j < 4; j++) {
                    double a = TAU * (i + (j / 2)) / 64;
                    double radius = r * (1 + (j == 1 || j == 2 ? 0.025 : -0.025) * face);
                    double u = radius * cos(a);
                    double v = radius * sin(a);
                    vertex.put(u * x - v * z * cos(tilt), v * sin(tilt), u * z + v * x * cos(tilt), color, power);
                }
            }
        }
    }
}
