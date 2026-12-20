package dev.extendedpowah;

import static java.lang.Math.*;

final class CollisionMesh {
    interface Vertex {
        void put(double x, double y, double z, int rgb, double alpha);
    }

    private record Axis(double x, double y, double z) {
        Axis unit() {
            double length = sqrt(x * x + y * y + z * z);
            return length < 1e-6 ? new Axis(0, 0, 1) : new Axis(x / length, y / length, z / length);
        }

        Axis cross(Axis b) {
            return new Axis(y * b.z - z * b.y, z * b.x - x * b.z, x * b.y - y * b.x);
        }

        double dot(Axis b) {
            return x * b.x + y * b.y + z * b.z;
        }
    }

    private static final int SHADOW = 0x010106;
    private static final int WHITE = 0xfff9dd;
    private static final int FLAME = 0xff802f;
    private static final int AMBER = 0xffb962;
    private static final int ICE = 0x7fcaff;
    private static final double[] RADIUS = {1.23, 1.39, 1.46, 1.51, 1.6, 1.69, 1.73, 1.82, 1.97,
            2.01, 2.09, 2.25, 2.34, 2.5, 2.77, 3.1, 3.6, 4.2};
    private static final double[] EMISSION = {0, 0.14, 0.64, 1, 0.93, 0.55, 0.92, 0.32, 0.59,
            0.95, 0.32, 0.58, 0.21, 0.36, 0.15, 0.12, 0.06, 0};
    private static final double[] HALO = {0.973, 0.998, 1.009, 1.034, 1.065, 1.13, 1.32, 1.65, 2.2, 3.2};
    private static final double[] GLOW = {0, 0.25, 1, 0.8, 0.48, 0.28, 0.14, 0.081, 0.035, 0};

    private final Vertex vertex;
    private final double tick;
    private final double radius;
    private final double height;
    private final double scale;
    private final double power;
    private final double center;
    private final double horizon;
    private final Axis eye;
    private final Axis major;
    private final Axis minor;
    private final double inclination;
    private final double depth;
    private final double jetAngle;

    private CollisionMesh(Vertex vertex, double tick, boolean giant, double x, double y, double z) {
        this.vertex = vertex;
        this.tick = tick;
        radius = giant ? 64 : 10;
        height = giant ? 24 : 4;
        scale = radius / 10;
        power = min(1, min(tick / 12, (QuantumShow.COLLISION.duration - tick) / 12));
        double rise = 1 - exp(-tick / 27);
        center = scale * (0.85 + 5.8 * rise);
        double impact = exp(-pow((tick - QuantumShow.IMPACT) / 8, 2));
        horizon = scale * (0.1 + 2.85 * rise + impact * 0.55) * min(1, (144 - tick) / 18);
        eye = new Axis(x, y - center, z).unit();
        double yaw = tick * 0.046;
        var axis = new Axis(0.54 * sin(yaw), 1, 0.42 * cos(yaw)).unit();
        var tangent = axis.cross(eye);
        major = tangent.dot(tangent) < 1e-7 ? new Axis(1, 0, 0).cross(eye).unit() : tangent.unit();
        minor = eye.cross(major).unit();
        jetAngle = max(-1, min(1, axis.dot(eye)));
        inclination = 0.17 + 0.32 * jetAngle;
        depth = sqrt(1 - inclination * inclination);
    }

    static void draw(double tick, boolean giant, double x, double y, double z, boolean shadow, Vertex out) {
        if (tick < 0 || tick >= QuantumShow.COLLISION.duration) return;
        var mesh = new CollisionMesh(out, tick, giant, x, y, z);
        if (shadow) {
            mesh.shadow();
            return;
        }
        mesh.lanes(1, giant);
        mesh.lanes(-1, giant);
        mesh.disk(0, 112);
        mesh.disk(1, 64);
        mesh.disk(-1, 64);
        mesh.corona();
        if (tick >= QuantumShow.IMPACT) mesh.jets(giant);
    }

    private void shadow() {
        for (int i = 0; i < 112; i++) {
            double a = TAU * i / 112;
            double b = TAU * (i + 1) / 112;
            point(0, 0, 0, SHADOW, 1);
            point(cos(a), sin(a), 0, SHADOW, 1);
            point(cos(b), sin(b), 0, SHADOW, 1);
            point(0, 0, 0, SHADOW, 1);
        }
    }

    private void point(double x, double y, double z, int color, double intensity) {
        vertex.put(horizon * (x * major.x + y * minor.x + z * eye.x),
                center + horizon * (x * major.y + y * minor.y + z * eye.y),
                horizon * (x * major.z + y * minor.z + z * eye.z), color, intensity * power);
    }

    private record Light(double x, double y, double z, int color, double alpha) {}

    private void send(Light light) {
        point(light.x, light.y, light.z, light.color, light.alpha);
    }

    private void patch(Light a, Light b, Light c, Light d) {
        send(a);
        send(b);
        send(c);
        send(d);
    }

    private void disk(int image, int steps) {
        var row = new Light[RADIUS.length];
        double span = image == 0 ? TAU : PI;
        for (int i = 0; i <= steps; i++) {
            double angle = span * i / steps;
            double x = cos(angle), y = sin(angle);
            Light previous = null;
            for (int j = 0; j < row.length; j++) {
                double r = RADIUS[j];
                double phase = (image == 0 ? angle : -angle) - tick * 0.21 / (r * sqrt(r)) + 3.4 * log(r);
                double eddy = sin(3 * phase + r * 6) * 0.42 + cos(7 * phase - r * 9) * 0.33 + sin(13 * phase + r) * 0.25;
                double distance = r + 0.042 * eddy * (r - 1.23);
                double glow = EMISSION[j] * (0.78 + 0.22 * eddy) * (0.85 + x * 0.15);
                int color = r < 1.75 ? WHITE : (r < 2.1 ? AMBER : FLAME);
                Light next;
                if (image == 0) {
                    double ripple = 0.036 * eddy * (r - 1);
                    next = new Light(x * distance, -y * distance * inclination + ripple, y * distance * depth, color, glow);
                } else {
                    double bend = image == 1 ? 0.24 : 0.085;
                    double lensed = 1.01 + (distance - 1) * (bend + (1 - bend) * pow(abs(x), 5));
                    double flux = glow * (image == 1 ? 0.94 : 0.55) * min(1, 5 * y);
                    next = new Light(x * lensed, y * lensed * image, -0.035, color, flux);
                }
                if (j > 0 && i > 0) patch(previous, row[j], next, row[j - 1]);
                previous = row[j];
                row[j] = next;
            }
        }
    }

    private void corona() {
        var row = new Light[HALO.length];
        for (int i = 0; i <= 112; i++) {
            double angle = TAU * i / 112;
            double x = cos(angle), y = sin(angle);
            Light previous = null;
            for (int j = 0; j < row.length; j++) {
                int color = j < 4 ? WHITE : j < 6 ? AMBER : FLAME;
                var next = new Light(x * HALO[j], y * HALO[j], 0.01, color, GLOW[j] * (0.84 + x * 0.16));
                if (j > 0 && i > 0) patch(previous, row[j], next, row[j - 1]);
                previous = row[j];
                row[j] = next;
            }
        }
    }

    private void jets(boolean giant) {
        double age = tick - QuantumShow.IMPACT;
        double length = (giant ? 215 : 110) * min(1, age / 6);
        double width = min(1, age / 3) * exp(-age * 0.039);
        double projected = sqrt(1 - jetAngle * jetAngle);
        for (int sign = -1; sign <= 1; sign += 2) {
            for (int j = 0; j < 4; j++) {
                double w = scale * width * (j == 0 ? 0.14 : j == 1 ? 0.53 : j == 2 ? 1.6 : 4.5);
                int color = j == 0 ? WHITE : ICE;
                double alpha = j == 0 ? 1 : j == 1 ? 0.78 : j == 2 ? 0.34 : 0.12;
                for (int side = -1; side <= 1; side += 2) {
                    Light a = null, b = null;
                    for (int i = 0; i <= 4; i++) {
                        double f = i / 4.0;
                        double at = (1.11 + f * length / horizon) * sign;
                        double reach = w * (1 + 1.2 * f) * side / horizon;
                        var c = new Light(0, at * projected, at * jetAngle, color, alpha * (1 - f));
                        var d = new Light(reach, at * projected, at * jetAngle, color, 0);
                        if (i > 0) patch(a, b, d, c);
                        a = c;
                        b = d;
                    }
                }
            }
        }
    }

    private void lanes(int sign, boolean giant) {
        double t = tick / 72;
        double spin = TAU * (t + 1.7 * t * t) * sign;
        double y = sign * (height + 0.58);
        for (int i = 0; i < 128; i++) {
            double a = TAU * i / 128;
            double b = TAU * (i + 1) / 128;
            double r0 = octagon(a, giant);
            double r1 = octagon(b, giant);
            double pulse = pow(0.5 + 0.5 * cos(2 * (a - spin)), 5);
            double w = sqrt(scale) * (0.04 + 0.09 * pulse);
            strip(a, b, r0, r1, y, w, ICE, 0.21 + 0.74 * pulse);
            strip(a, b, r0, r1, y, w * 3, ICE, 0.04 + 0.14 * pulse);
        }
    }

    private double octagon(double angle, boolean giant) {
        double x = abs(cos(angle)), z = abs(sin(angle));
        return min(radius / max(x, z), (giant ? 104 : 16) / (x + z));
    }

    private void strip(double a, double b, double r0, double r1, double y, double w, int color, double alpha) {
        vertex.put((r0 - w) * cos(a), y, (r0 - w) * sin(a), color, alpha * power);
        vertex.put((r0 + w) * cos(a), y, (r0 + w) * sin(a), color, alpha * power);
        vertex.put((r1 + w) * cos(b), y, (r1 + w) * sin(b), color, alpha * power);
        vertex.put((r1 - w) * cos(b), y, (r1 - w) * sin(b), color, alpha * power);
    }
}
