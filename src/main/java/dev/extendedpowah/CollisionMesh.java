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

    static void experiment(double time, Frontier line, double x, double y, double z, Vertex out) {
        var mesh = new CollisionMesh(out, 30, false, x, y + focus(false), z);
        int color = Integer.parseInt(Technology.STAGES.get(line.tier - 1).color(), 16);
        boolean live = time < 60;
        double t = live ? time / 60 : (time - 60) / 240;
        double sweep = .5 - .5 * cos(TAU * t);
        double width = live ? .15 + .22 * sweep : .05;
        for (int a : new int[]{-1, 1}) for (int b : new int[]{-1, 1}) {
            var bank = new Point(line.x * a, 0, line.z * b);
            var focus = new Point(0, 4, 0);
            mesh.stroke(bank, focus, .23, color, .38, .12);
            if (live) {
                double fraction = max(0, 1 - time / 34);
                var head = new Point(bank.x * fraction, 4 * (1 - fraction), bank.z * fraction);
                mesh.strand(head, new Point(head.x + a * 7, head.y, head.z + b * 7), width, color);
                mesh.flash(head.x, head.y, head.z, 2.4, 2.4, color, .85);
            }
        }
        switch (line) {
            case HALOSCOPE -> {
                for (int sign : new int[]{-1, 1}) {
                    double u = (2 * sweep - 1) * line.x * sign;
                    for (int i = -3; i <= 3; i++) {
                        double offset = 1.8 * i + sign * 12;
                        mesh.strand(new Point(-line.x, 0, offset), new Point(line.x, 0, offset), width * .4, color);
                        mesh.flash(u, 0, offset, width * 10, width * 5, color, .75);
                    }
                }
            }
            case TPC -> {
                double h = (2 * sweep - 1) * line.y;
                for (int i = -3; i <= 3; i++) {
                    mesh.strand(new Point(-64, h, i * 16), new Point(64, h, i * 16), width * .45, color);
                    mesh.strand(new Point(i * 16, -h, -64), new Point(i * 16, -h, 64), width * .45, ICE);
                }
            }
            case COLLIDER -> {
                for (int i = 0; i < 64; i++) {
                    double angle = i * TAU / 64;
                    double u = angle + TAU / 64;
                    double r = 7 + sweep * 4;
                    for (int sign : new int[]{-1, 1}) {
                        var a = new Point(72 * sin(angle), 57 * cos(angle), r * sin(2 * angle + sign * t * TAU));
                        var b = new Point(72 * sin(u), 57 * cos(u), r * sin(2 * u + sign * t * TAU));
                        if (sign < 0) mesh.strand(a, b, width, color);
                        else mesh.strand(new Point(a.z, a.y, a.x), new Point(b.z, b.y, b.x), width, ICE);
                    }
                }
            }
            case INFLATOR -> {
                for (int j = 0; j < 3; j++) {
                    double r = 3 + 70 * ((t + j / 3.0) % 1);
                    for (int a : new int[]{-1, 1}) for (int b : new int[]{-1, 1}) {
                        mesh.strand(new Point(-r, a*r*.6, b*r), new Point(r, a*r*.6, b*r), width, color);
                        mesh.strand(new Point(a*r, -r*.6, b*r), new Point(a*r, r*.6, b*r), width, color);
                        mesh.strand(new Point(a*r, b*r*.6, -r), new Point(a*r, b*r*.6, r), width, color);
                    }
                }
            }
            case OBSERVATORY -> {
                double angle = TAU * t;
                var apex = new Point(19 * sin(angle), 64 * cos(angle), 19 * sin(2 * angle));
                for (int a : new int[]{-1, 1}) for (int b : new int[]{-1, 1})
                    for (int h : new int[]{-80, 80})
                        mesh.strand(new Point(a * 96, h, b * 96), apex, width, color);
                mesh.strand(new Point(0,-80,0), new Point(0,80,0), width * 2, WHITE);
                mesh.flash(apex.x, apex.y, apex.z, 9, 9, color, .9);
            }
        }
        if (live) {
            double flash = exp(-abs(time - 34) * .17);
            mesh.flash(0, 4, 0, 36, 1.1, WHITE, flash);
            mesh.flash(0, 4, 0, 12, 12, color, flash * .82);
        }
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

    static void beamline(double time, int span, int west, int top, int east,
                         double cameraX, double cameraY, double cameraZ, Vertex out) {
        if (time < 0 || time >= 16) return;
        var mesh = new CollisionMesh(out, 30, false, cameraX, cameraY + focus(false), cameraZ);
        double envelope = min(1, min(time + 0.1, (16 - time) / 4));
        mesh.arm(time, span, -west, 0, 0x44eaff, envelope);
        mesh.arm(time, span, 0, top, 0xbfa6ff, envelope);
        mesh.arm(time, span, east, 0, 0xffb46c, envelope);
        if (span >= 32 && min(top, min(west, east)) >= 12) {
            double y = top * .29, z = span * .5;
            double scale = min(2.7, min(span / 7.5, min(top, min(west, east)) / 3.8));
            double radius = scale * 2.18;
            double limit = min(span * .255, scale * 8);
            for (int side : new int[]{-1,1}) {
                double start = side < 0 ? 0 : span;
                var a = new Point(0,y,start);
                var b = new Point(0,y,z);
                mesh.stroke(a,b,1.42,ICE,.34*envelope,.56*envelope);
                mesh.stroke(a,b,.28,WHITE,.9*envelope,.85*envelope);
                double position = start + (z-start)*min(time/8,1);
                mesh.flash(0,y,position,2.6,2.6,ICE,envelope);
                for (int i=0;i<10;i++) {
                    double angle = PI*.2*i+time*PI/6*side;
                    double x = cos(angle)*radius, h = y+sin(angle)*radius;
                    var from = new Point(x,h,z+side*.55*scale);
                    var to = new Point(x,h,z+side*.41*limit);
                    mesh.stroke(from,to,.64,ICE,.82*envelope,.42*envelope);
                    mesh.stroke(from,to,.14,WHITE,envelope,.91*envelope);
                }
            }
        }
        double peak = exp(-abs(time - 10) * 1.2) * envelope;
        mesh.flash(0, 0, span, 0.95, 0.74, ICE, peak);
        mesh.flash(0, 0, span, 0.86, 0.08, WHITE, peak);
    }

    private void arm(double time, int span, int x, int y, int color, double envelope) {
        double reach = abs(x) + y;
        double scale = min(3.6, 1 + max(0, reach - 12) * .2);
        double total = span + 2 * reach;
        var course = new Point[]{new Point(0, 0, 0), new Point(x, y, 0), new Point(x, y, span), new Point(0, 0, span)};
        double offset = 0;
        for (int i = 0; i < 3; i++) {
            var a = course[i];
            var b = course[i + 1];
            double length = i == 1 ? span : reach;
            stroke(a, b, 0.38 * scale, color, 0.26 * envelope, 0.26 * envelope);
            stroke(a, b, 0.042 * scale, color, 0.64 * envelope, 0.64 * envelope);
            stroke(a, b, 0.011 * scale, WHITE, 0.94 * envelope, 0.94 * envelope);
            double front = total * time / 10 - offset;
            double tail = max(0, front - total * 0.18);
            if (front > 0 && tail < length) {
                var tip = between(a, b, min(1, front / length));
                var start = between(a, b, tail / length);
                stroke(start, tip, 0.32 * scale, color, 0, 0.78 * envelope);
                stroke(start, tip, 0.095 * scale, WHITE, 0, envelope);
                if (front <= length) flash(tip.x, tip.y, tip.z, 0.34 * scale, 0.34 * scale, WHITE, envelope);
            }
            offset += length;
            if (i != 2) {
                double pulse = exp(-abs(time - offset * 10 / total) * 1.8);
                flash(b.x, b.y, b.z, 0.64 * scale, 0.56 * scale, color, envelope * (0.15 + 0.85 * pulse));
            }
        }
    }

    private static Point between(Point a, Point b, double t) {
        return new Point(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t);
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
