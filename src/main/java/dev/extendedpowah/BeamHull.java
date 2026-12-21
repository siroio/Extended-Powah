package dev.extendedpowah;

import java.util.ArrayList;
import java.util.List;

import static java.lang.Math.*;

final class BeamHull {
    static final int STAGE = 4;
    private static final int CARBON = 0x101c30, NAVY = 0x223654, ALLOY = 0x526987, EDGE = 0x94afc9;
    private static final int CERAMIC = 0xc9dfed, COPPER = 0xd67e42, CYAN = 0x6bf5ff, AMBER = 0xffb54c;
    private final List<AcceleratorShell.Vertex> mesh = new ArrayList<>();
    private final double s;
    private final int span;

    private record P(double x, double y, double z) {
        P add(P p) { return new P(x + p.x, y + p.y, z + p.z); }
        P sub(P p) { return new P(x - p.x, y - p.y, z - p.z); }
        P scale(double k) { return new P(k * x, k * y, k * z); }
        P cross(P p) { return new P(y * p.z - z * p.y, z * p.x - x * p.z, x * p.y - y * p.x); }
        double length() { return sqrt(x * x + y * y + z * z); }
        P unit() { return scale(1 / length()); }
    }

    final Frontier facility;
    final boolean preview;

    BeamHull(Frontier line, boolean guide) {
        facility = line;
        preview = guide;
        span = 0;
        s = 1;
        int tint = Integer.parseInt(Technology.STAGES.get(line.tier - 1).color(), 16);
        for (var rail : line.frame.rails()) {
            var a = new P(rail.a().x(), rail.a().y(), rail.a().z());
            var b = new P(rail.b().x(), rail.b().y(), rail.b().z());
            if (guide) {
                bar(a, b, .14, .14, CYAN);
                continue;
            }
            var axis = b.sub(a).unit();
            var side = abs(axis.z) > .9 ? new P(1, 0, 0) : new P(0, 0, 1);
            var normal = axis.cross(side);
            bar(a, b, 1.64, 1.64, CARBON);
            int count = (int) ceil(b.sub(a).length() / 12);
            double pitch = b.sub(a).length() / count;
            for (int sign : new int[]{-1, 1}) {
                var edge = side.scale(sign * .96);
                bar(a.add(edge), b.add(edge), .42, 1.91, ALLOY);
                var track = normal.scale(sign * .86);
                bar(a.add(track), b.add(track), 1.16, .12, NAVY);
                bar(a.add(track), b.add(track), .27, .16, tint);
            }
            for (int j = 0; j <= count; j++) {
                var p = a.add(axis.scale(j * pitch));
                bar(p.sub(axis.scale(.84)), p.add(axis.scale(.84)), 2.65, 2.65, NAVY);
                bar(p.sub(axis.scale(.48)), p.add(axis.scale(.48)), 2.79, 2.79, ALLOY);
                bar(p.sub(axis.scale(.14)), p.add(axis.scale(.14)), 2.84, 2.84, j % 4 == 0 ? AMBER : tint);
            }
        }
        if (!guide) instrument(line, tint);
        for (var part : line.frame.parts()) {
            if (part.kind() == Megastructure.Kind.IRON) continue;
            var pos = part.point();
            var center = new P(pos.x(), pos.y(), pos.z());
            boolean cell = part.kind() == Megastructure.Kind.CELL;
            if (guide) {
                var half = new P(0, .5, 0);
                bar(center.sub(half), center.add(half), 1, 1,
                        cell ? AMBER : part.kind() == Megastructure.Kind.LAMP ? 0xff3030 : 0xc1acff);
            } else if (part.kind() != Megastructure.Kind.LAMP) {
                for (int i : new int[]{-1, 1}) {
                    var up = new P(0, i, 0);
                    bar(center.add(up.scale(1.65)), center.add(up.scale(3.75)), 4.4, 4.4, CARBON);
                    bar(center.add(up.scale(2.25)), center.add(up.scale(3.35)), 4.65, 4.65, EDGE);
                    bar(center.add(up.scale(2.62)), center.add(up.scale(2.98)), 4.7, 4.7, cell ? AMBER : tint);
                }
            }
        }
    }

    private void instrument(Frontier line, int tint) {
        for (int sign : new int[]{-1, 1}) {
            for (int z : new int[]{-1, 1}) {
                var tip = new P(7 * sign, 8, 7 * z);
                var far = new P(line.x * sign, 0, line.z * z);
                bar(far, tip, 1.35, 2.4, NAVY);
                bar(far.add(new P(0, 1.3, 0)), tip.add(new P(0, 1.3, 0)), .45, .6, tint);
                bar(tip, new P(7 * sign, -6, 7 * z), 2.5, 2.5, EDGE);
                bar(new P(7 * sign, 6, 7 * z), new P(7 * sign, 11, 7 * z), 3.8, 3.8, CARBON);
                bar(new P(7 * sign, 7, 7 * z), new P(7 * sign, 9, 7 * z), 4, 4, tint);
                var corner = new P(sign * line.x, line.y, z * line.z);
                var end = corner.add(new P(-sign * 17, 0, 0));
                var foot = corner.add(new P(0, -14, 0));
                bar(foot, end, 1.65, 2.4, ALLOY);
                bar(foot, corner.add(new P(0, 0, -z * 17)), 1.65, 2.4, ALLOY);
            }
        }
        switch (line) {
            case HALOSCOPE -> {
                for (int z : new int[]{-13, 13}) {
                    bar(new P(-80,-4,z), new P(80,-4,z), 12, 4, NAVY);
                    for (int x = -80; x <= 80; x += 8) {
                        bar(new P(x,-5,z), new P(x,5,z), 14, 3.5, ALLOY);
                        bar(new P(x,4,z), new P(x,6,z), 15, 4, CARBON);
                        bar(new P(x,5,z), new P(x,6.3,z), 9, 2, tint);
                    }
                }
            }
            case TPC -> {
                for (int h : new int[]{-31, 31}) for (int n = -3; n <= 3; n++) {
                    for (int i = -3; i <= 3; i++) {
                        if (abs(n) < 2 && abs(i) < 2) continue;
                        var seat = new P(n * 16, h, i * 16);
                        bar(seat, seat.add(new P(0, 2, 0)), 11, 11, NAVY);
                        bar(seat.add(new P(0,2,0)), seat.add(new P(0,2.6,0)), 9, 9, ALLOY);
                        bar(seat.add(new P(0,2.6,0)), seat.add(new P(0,3,0)), 5, 5, tint);
                    }
                }
            }
            case COLLIDER -> {
                for (int n = 0; n < 48; n++) {
                    double a = TAU * n / 48;
                    double b = TAU * (n + 1) / 48;
                    var first = new P(72 * sin(a), 57 * cos(a), 0);
                    var last = new P(72 * sin(b), 57 * cos(b), 0);
                    for (int side : new int[]{-1,1}) {
                        var offset = new P(0, 0, side * 5);
                        bar(first.add(offset), last.add(offset), 4, 6, n % 3 == 0 ? COPPER : ALLOY);
                        bar(new P(5*side, first.y, first.x), new P(5*side, last.y, last.x), 5, 6, n % 3 == 0 ? ALLOY : NAVY);
                    }
                    if (n % 3 == 0) {
                        bar(first.sub(new P(0,0,12)), first.add(new P(0,0,12)), 2.2, 2.2, tint);
                        bar(new P(-12,first.y,first.x), new P(12,first.y,first.x), 2.2, 2.2, tint);
                    }
                }
            }
            case INFLATOR -> {
                for (int i = 1; i <= 4; i++) {
                    for (int x : new int[]{-20,20}) for (int z : new int[]{-20,20}) {
                        for (int side : new int[]{-1,1}) {
                            var start = new P(i*x, i*12*side, i*z);
                            var end = new P((i-1)*x, (i-1)*12*side, (i-1)*z);
                            bar(start, end, 2.6, 2.6, ALLOY);
                            bar(start, start.add(end.sub(start).scale(.35)), 5.6, 5.6, NAVY);
                            bar(start, start.add(end.sub(start).scale(.06)), 6, 6, tint);
                        }
                    }
                }
            }
            case OBSERVATORY -> {
                for (int sign : new int[]{-1,1}) {
                    for (int x : new int[]{-48,48}) for (int z : new int[]{-48,48}) {
                        var first = new P(x, sign * 80, z);
                        bar(first, new P(0, sign * 48, 0), 2.3, 2.3, ALLOY);
                        for (int i = -3; i <= 3; i++) {
                            var detector = first.add(new P(i * 5, sign * (i * i * .68 - 7), 0));
                            bar(detector.sub(new P(0,0,15)),detector.add(new P(0,0,15)), 4.6, 2, CARBON);
                            bar(detector.sub(new P(0,0,13)),detector.add(new P(0,0,13)), 3.8, 2.3, i == 0 ? tint : CERAMIC);
                        }
                        bar(first, new P(x, sign * 40, z), 4, 4, NAVY);
                    }
                    for (int i = 0; i < 6; i++) {
                        var unit = new P(0, sign * (48 + 3*i), 0);
                        bar(unit,unit.add(new P(0,sign*1.6,0)),14-i,14-i, i % 2 == 0 ? tint : NAVY);
                    }
                }
            }
        }
    }

    BeamHull(int span, int west, int up, int east, int westLens, int upLens, int eastLens) {
        facility = null;
        preview = false;
        this.span = span;
        s = min(2.7, min(span / 7.5, min(up, min(west, east)) / 3.8));
        int bays = 2 * max(1, min(4, (int) round(span / (11 * s))));
        for (int i = 0; i <= bays; i++) {
            double z = (double) i * span / bays;
            boolean end = i == 0 || i == bays;
            if (end || i % 2 == 0) {
                bridge(-west, up, z, end);
                bridge(east, up, z, end);
                bar(new P(-west, -1.45*s, z), new P(east, -1.45*s, z), .44, end ? 1.3 : .72, ALLOY);
                bar(new P(-west, -1.67*s, z), new P(east, -1.67*s, z), .27, end ? 1.46 : .84, CARBON);
            }
            if (end) manifold(west, up, east, z);
        }
        channel(-west, 0, westLens, bays, CYAN);
        channel(0, up, upLens, bays, 0xc1acff);
        channel(east, 0, eastLens, bays, AMBER);
        if (span >= 32 && min(up, min(west, east)) >= 12) reference(up);
    }

    private void reference(int up) {
        double y = up * .29, z = span * .5, reach = min(span * .255, s * 8);
        for (int i = 0; i < 8; i++) {
            double a = PI * .25 * i;
            double x = cos(a), h = sin(a);
            rail(1.28*s*x,y + 1.28*s*h,0,span,.19,.19,ALLOY);
            rail(1.39*s*x,y + 1.39*s*h,z-reach,z+reach,.12,.12,CYAN);
            rail(2.41*s*x,y + 2.41*s*h,z-reach*.74,z+reach*.74,.3,.3,NAVY);
        }
        for (int dir : new int[]{-1,1}) {
            double edge = z + dir*reach;
            for (int i=0; i<3; i++) {
                double port = edge - dir*i*s*.78;
                collar(0,y,port,1.48 + i*.39,.78,NAVY);
                collar(0,y,port,1.55 + i*.39,.42,i == 1 ? COPPER : EDGE);
                collar(0,y,port,1.61 + i*.39,.12,i == 1 ? AMBER : CYAN);
            }
            double pier = z + dir*reach*.49;
            collar(0,y,pier,2.59,1.52,CARBON);
            collar(0,y,pier,2.68,1.18,ALLOY);
            collar(0,y,pier,2.72,.78,CERAMIC);
            collar(0,y,pier,2.77,.23,NAVY);
            collar(0,y,pier,2.8,.1,CYAN);
            for (int sign : new int[]{-1,1}) {
                var joint = new P(sign*2.3*s,y-1.31*s,pier);
                var foot = new P(sign*3.15*s,-1.55*s,pier);
                bar(joint,foot,1.26,.71,EDGE);
                bar(joint,foot,.69,.89,NAVY);
                rail(foot.x,-1.69*s,pier-1.8*s,pier+1.8*s,2,.52,CARBON);
                rail(foot.x,-1.44*s,pier-1.57*s,pier+1.57*s,1.6,.31,ALLOY);
                rail(sign*2.59*s,y,z-reach*.43,z+reach*.43,.55,.96,CARBON);
                rail(sign*2.87*s,y,z-reach*.43,z+reach*.43,.07,.25,CYAN);
            }
            for (int i=1; i<5; i++) collar(0,y,z + dir*i*.33*s,1.87,.22,i == 1 ? CYAN : COPPER);
            double port = dir < 0 ? 0 : span;
            collar(0,y,port,1.84,1.55,ALLOY);
            collar(0,y,port,1.9,.82,NAVY);
            collar(0,y,port,1.94,.28,CYAN);
        }
        collar(0,y,z,2.06,.36,EDGE);
    }

    List<AcceleratorShell.Vertex> vertices() { return mesh; }

    private void channel(double x, double y, int lens, int bays, int light) {
        double step = (double) span / bays;
        for (int side : new int[]{-1, 1}) {
            double rail = x + side * .97*s;
            rail(rail, y - .72*s, 0, span, .36, .42, NAVY);
            rail(rail, y - .48*s, 0, span, .14, .17, EDGE);
            rail(rail + side * .16*s, y - .55*s, 0, span, .066, .084, light);
            rail(x + side * .6*s, y + .87*s, 0, span, .16, .18, ALLOY);
            for (int i = 0; i < bays; i++) {
                double a = step*i, b = step*(i+1);
                rail(rail, y - .95*s, a + .35*s, b - .35*s, .52, .31, ALLOY);
                rail(rail, y - .98*s, a + .49*s, b - .49*s, .54, .16, NAVY);
                rail(rail + side * .28*s, y - .98*s, a + .61*s, a + 1.1*s, .04, .07, light);
                rail(x + side * .91*s, y - .76*s, a + .24*s, b - .24*s, .34, .22, CARBON);
            }
        }
        rail(x, y - 1.16*s, 0, span, 1.68, .39, CARBON);
        rail(x, y - 1.37*s, 0, span, 1.36, .17, NAVY);
        for (int i = 0; i <= bays; i++) {
            double z = i * step;
            boolean end = i == 0 || i == bays;
            if (!end && abs(lens - z) < 2.5*s) continue;
            collar(x, y, z, 1.08, end ? 1.72 : 1.05, end ? ALLOY : NAVY);
            collar(x, y, z, 1.26, end ? .93 : .52, end ? CERAMIC : EDGE);
            collar(x, y, z, 1.31, .24, CARBON);
            collar(x, y, z, 1.33, .09, light);
            if (end) continue;
            for (int dir : new int[]{-1,1}) collar(x, y, z + dir*.63*s, 1.03, .17, COPPER);
        }
        for (int side : new int[]{-1,1}) {
            double z = lens + side * .49*s;
            collar(x,y,z,1.48,.57,CARBON);
            collar(x,y,z,1.53,.29,COPPER);
            collar(x,y,z,1.56,.09,AMBER);
            collar(x,y,lens+side*.91*s,1.25,.27,CERAMIC);
        }
        collar(x,y,lens,1.4,.28,light);
    }

    private void manifold(int west, int up, int east, double z) {
        for (int dir : new int[]{-1,1}) {
            double dz = z + dir * .85*s;
            bar(new P(-west, -.72*s, dz), new P(east, -.72*s, dz), .32,.32, NAVY);
            bar(new P(-west, .72*s, dz), new P(east, .72*s, dz), .23,.25, EDGE);
            bar(new P(-west, .65*s, dz), new P(east, .65*s, dz), .07,.27, CYAN);
            for (int dx : new int[]{-1,1}) {
                double x = dx*.72*s;
                bar(new P(x,0,dz), new P(x, up, dz), .38,.44, NAVY);
                bar(new P(x,0,dz+dir*.22*s), new P(x, up, dz+dir*.22*s), .13,.09, EDGE);
                bar(new P(x,0,dz+dir*.29*s), new P(x, up, dz+dir*.29*s), .062,.054, CYAN);
            }
        }
        for (int i = 1; i < up / (2.8*s); i++) {
            double y = 2.8*i*s;
            collar(0,y,z,1.18,.4,ALLOY);
        }
    }

    private void bridge(double run, double rise, double z, boolean end) {
        double sign = signum(run);
        int segments = 8;
        P previous = null, bottom = null;
        double depth = end ? .93 : .51;
        for (int i = 0; i <= segments; i++) {
            double angle = PI * .5 * i / segments;
            double u = cos(angle), v = sin(angle);
            P arch = new P((run + sign*1.02*s)*u, (rise+1.04*s)*v, z);
            P rib = new P((run + sign*.28*s)*u, (rise+.3*s)*v, z);
            if (previous != null) {
                bar(previous, arch, depth, .59, end ? EDGE : ALLOY);
                bar(bottom, rib, depth*.65, .29, NAVY);
                bar(previous, rib, depth*.52, .16, ALLOY);
                bar(arch, rib, depth*.77, .19, CARBON);
                for (int side : new int[]{-1,1}) {
                    var trim = new P(0,0,side*s*(depth*.5+.025));
                    bar(previous.add(trim), arch.add(trim), .07, .18, NAVY);
                    bar(previous.add(trim.scale(1.12)), arch.add(trim.scale(1.12)), .044, .065, i==2 || i==7 ? AMBER : CYAN);
                }
            }
            previous = arch;
            bottom = rib;
        }
        rail(run, -1.4*s, z-1.2*s, z+1.2*s, 2.44, .58, NAVY);
        rail(run, -1.76*s, z-1.36*s, z+1.36*s, 2.85, .24, CARBON);
        rail(run + sign*1.24*s, -.4*s, z-.72*s, z+.72*s, .43, 2.1, EDGE);
        rail(run + sign*1.45*s, -.43*s, z-.49*s, z+.49*s, .12, 1.58, NAVY);
        rail(run + sign*1.52*s, -.44*s, z-.34*s, z+.34*s, .06, .15, AMBER);
    }

    private void rail(double x, double y, double a, double b, double width, double height, int rgb) {
        bar(new P(x,y,a), new P(x,y,b), width, height, rgb);
    }

    private void collar(double x, double y, double z, double radius, double depth, int rgb) {
        for (int i = 0; i < 8; i++) {
            double a = (i + .5)*PI/4, b = a + PI/4;
            var start = new P(x+s*radius*cos(a), y+s*radius*sin(a), z);
            var end = new P(x+s*radius*cos(b), y+s*radius*sin(b), z);
            bar(start,end,depth,.33,rgb);
        }
    }

    private void bar(P a, P b, double width, double height, int rgb) {
        var delta = b.sub(a);
        if (delta.length() < .0001) return;
        var axis = delta.unit();
        var side = (abs(axis.z) > .999 ? new P(1,0,0) : new P(0,0,1)).scale(width*s*.5);
        var top = axis.cross(side).unit().scale(height*s*.5);
        var u = top.add(side);
        var v = top.sub(side);
        P a0 = a.add(u), a1 = a.add(v), a2 = a.sub(u), a3 = a.sub(v);
        P b0 = b.add(u), b1 = b.add(v), b2 = b.sub(u), b3 = b.sub(v);
        quad(a0,a3,a2,a1,rgb);
        quad(b0,b1,b2,b3,rgb);
        quad(a0,a1,b1,b0,rgb);
        quad(a1,a2,b2,b1,rgb);
        quad(a2,a3,b3,b2,rgb);
        quad(a3,a0,b0,b3,rgb);
    }

    private void quad(P a, P b, P c, P d, int rgb) {
        if (rgb != CYAN && rgb != AMBER && rgb != 0xc1acff) {
            var normal = b.sub(a).cross(d.sub(a)).unit();
            double k = .67 + .25*normal.y + .08*normal.x - .09*normal.z;
            rgb = (int)((rgb >> 16)*k) << 16 | (int)((rgb >> 8 & 255)*k) << 8 | (int)((rgb & 255)*k);
        }
        vertex(a,rgb);
        vertex(b,rgb);
        vertex(c,rgb);
        vertex(d,rgb);
    }

    private void vertex(P p, int rgb) {
        mesh.add(new AcceleratorShell.Vertex((float)p.x+.5F, (float)p.y+.5F, (float)p.z+.5F, rgb));
    }
}
