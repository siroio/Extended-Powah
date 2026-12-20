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

    record Point(double x, double y, double z) {}

    private static final int BLUE = 0x2278ff;
    private static final int WHITE = 0xf7ffff;
    private static final int ICE = 0x62e5ff;
    private final Vertex vertex;
    private final double tick;
    private final boolean giant;
    private final double radius;
    private final double height;
    private final double scale;
    private final double power;
    private final Axis right;
    private final Axis up;

    private CollisionMesh(Vertex vertex, double tick, boolean giant, double x, double y, double z) {
        this.vertex = vertex;
        this.tick = tick;
        this.giant = giant;
        radius = giant ? 64 : 10;
        height = giant ? 24 : 4;
        scale = radius / 10;
        power = min(1, min(tick / 12, (QuantumShow.COLLISION.duration - tick) / 20));
        var eye = new Axis(x, y - focus(giant), z).unit();
        right = abs(eye.y) > 0.999 ? new Axis(1, 0, 0) : new Axis(0, 1, 0).cross(eye).unit();
        up = eye.cross(right).unit();
    }

    static void assemble(double time, double x, double y, double z, Vertex out) {
        if (time < 0 || time >= QuantumShow.CONDENSE.duration) return;
        var mesh = new CollisionMesh(out, time, false, x, y + focus(false) - 1.12, z);
        double converge = min(1, time / 25);
        double fade = min(1, (QuantumShow.CONDENSE.duration - time) / 10);
        double offset = 1.52 * (1 - converge * converge);
        double pulse = exp(-abs(time - 25) / 3) * fade;
        for (int i = 0; i < 4; i++) {
            double a = PI * (0.25 + i / 2.0);
            double twist = a + 2.4 * converge;
            var source = new Point(cos(a) * 3.5, 0.15, sin(a) * 3.5);
            var target = new Point(cos(twist) * offset, 1.12 + offset * 0.33 * sin(2 * twist), sin(twist) * offset);
            mesh.strand(source, target, (0.019 + pulse * 0.022) * fade, 0x48ffdd);
            mesh.flash(target.x, target.y, target.z, 0.24, 0.24, ICE, fade * 0.62);
            mesh.flash(source.x, source.y, source.z, 0.34, 0.24, ICE, fade * 0.74);
        }
        mesh.flash(0, 1.12, 0, 2.7, 0.09, WHITE, pulse);
        mesh.flash(0, 1.12, 0, 1.35, 1.35, ICE, pulse * 0.82);
        mesh.flash(0, 1.12, 0, 0.43, 0.43, WHITE, pulse);
    }

    static double phase(double tick) {
        double t = tick / QuantumShow.IMPACT;
        return TAU * (t + 3 * t * t);
    }

    static double focus(boolean giant) {
        return giant ? 10 : 2.7;
    }

    static double strength(double tick) {
        if (tick < 0 || tick >= QuantumShow.COLLISION.duration) return 0;
        double dt = tick - QuantumShow.IMPACT;
        return dt < 0 ? pow(tick / QuantumShow.IMPACT, 3.2)
                : exp(-dt * 0.052) * min(1, (QuantumShow.COLLISION.duration - tick) / 12);
    }

    static Point trajectory(double f, int sign, boolean giant) {
        if (f == 1) return new Point(0, focus(giant), 0);
        double radius = giant ? 64 : 10;
        double height = giant ? 24 : 4;
        double center = focus(giant);
        double smooth = f * f * (3 - 2 * f);
        return new Point(radius * (1 - f) * sign, center + (sign * height - center) * (1 - smooth),
                radius * 0.13 * sign * sin(f * TAU) * (1 - f));
    }

    static void draw(double tick, boolean giant, double x, double y, double z, Vertex out) {
        if (tick < 0 || tick >= QuantumShow.COLLISION.duration) return;
        var mesh = new CollisionMesh(out, tick, giant, x, y, z);
        mesh.lanes(1, giant);
        mesh.lanes(-1, giant);
        mesh.bunches(-1);
        mesh.bunches(1);
        if (tick > 30) mesh.crossing();
    }

    private void bunches(int sign) {
        double angle = phase(tick) * sign;
        for (int bunch = 0; bunch < 2; bunch++) {
            Point previous = null;
            for (int i = 0; i < 22; i++) {
                double a = angle + PI * bunch - i * 0.028 * sign;
                double r = octagon(a, giant);
                double y = height + (giant ? 1.94 : 0.92);
                var p = new Point(r * cos(a), y * sign, r * sin(a));
                double fade = 1 - i / 22.0;
                if (i == 0) flash(p.x, p.y, p.z, scale * 0.58, scale * 0.58, ICE, 0.7);
                if (previous != null) strand(previous, p, sqrt(scale) * 0.15 * fade, ICE);
                previous = p;
            }
        }
        if (tick < 40) return;
        double feed = min(1, (tick - 40) / 46);
        for (int stream = -1; stream <= 1; stream++) {
            Point last = null;
            for (int i = 0; i <= 48; i++) {
                double f = feed * i / 48;
                var center = trajectory(f, sign, giant);
                double envelope = (0.08 + 0.62 * (1 - f)) * scale;
                double roll = 2.3 * TAU * f - tick * 0.19;
                var p = new Point(center.x, center.y + stream * envelope * sin(roll),
                        center.z + stream * envelope * cos(roll));
                double intensity = pow(0.5 + 0.5 * cos(13 * f - tick * 0.44), 5);
                double width = scale * (stream == 0 ? 0.088 : 0.028) * (0.62 + intensity);
                if (last != null) strand(last, p, width, sign > 0 ? ICE : 0x99afff);
                last = p;
            }
        }
    }

    private void crossing() {
        double amount = strength(tick);
        double y = focus(giant);
        double pulse = exp(-pow((tick - QuantumShow.IMPACT) / 4, 2));
        double w = scale * (0.08 + amount * 0.51 + pulse * 0.29);
        flash(0, y, 0, w * 4, w * 2.5, BLUE, 0.32);
        flash(0, y, 0, w * 2.4, w * 1.26, ICE, 0.68);
        flash(0, y, 0, w * 1.42, w * 0.63, WHITE, 1);
        flash(0, y, 0, w * 0.52, w * 0.52, WHITE, 1);
        flash(0, y, 0, w * 6, w * 0.09, ICE, 0.63);
    }

    private void strand(Point a, Point b, double w, int color) {
        stroke(a, b, w * 6.0, BLUE, 0.15, 0.15);
        stroke(a, b, w * 2.2, color, 0.55, 0.55);
        stroke(a, b, w * 0.56, WHITE, 0.92, 0.92);
    }

    private void stroke(Point a, Point b, double w, int color, double head, double tail) {
        double dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z;
        double u = dx * right.x + dy * right.y + dz * right.z;
        double v = dx * up.x + dy * up.y + dz * up.z;
        double k = w / max(0.00001, hypot(u, v));
        double x = k * (right.x * v - up.x * u);
        double y = k * (right.y * v - up.y * u);
        double z = k * (right.z * v - up.z * u);
        for (int s = -1; s <= 1; s += 2) {
            vertex.put(a.x, a.y, a.z, color, head * power);
            vertex.put(a.x + s * x, a.y + s * y, a.z + s * z, color, 0);
            vertex.put(b.x + s * x, b.y + s * y, b.z + s * z, color, 0);
            vertex.put(b.x, b.y, b.z, color, tail * power);
        }
    }

    private void flash(double x, double y, double z, double w, double h, int color, double alpha) {
        for (int i = 0; i < 32; i++) {
            double a = TAU * i / 32;
            double b = TAU * (i + 1) / 32;
            double x0 = w * cos(a), y0 = h * sin(a);
            double x1 = w * cos(b), y1 = h * sin(b);
            vertex.put(x, y, z, color, alpha * power);
            vertex.put(x + right.x * x0 + up.x * y0, y + right.y * x0 + up.y * y0, z + right.z * x0 + up.z * y0, color, 0);
            vertex.put(x + right.x * x1 + up.x * y1, y + right.y * x1 + up.y * y1, z + right.z * x1 + up.z * y1, color, 0);
            vertex.put(x, y, z, color, alpha * power);
        }
    }

    private void lanes(int sign, boolean giant) {
        double spin = phase(tick) * sign;
        double y = sign * (height + (giant ? 1.86 : 0.81));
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
