package dev.extendedpowah;

import java.util.List;

import static java.lang.Math.*;

final class InstrumentShell {
    private static final int CARBON = 0x09111e, CHANNEL = 0x172437, ALLOY = 0x425873;
    private static final int RIM = 0x92abc2, TILE = 0xe0edf2, COPPER = 0xd78a50, GOLD = 0xffc777;
    private static final int[] SIDES = {-1, 1};
    private static final V X = new V(1, 0, 0), Y = new V(0, 1, 0), Z = new V(0, 0, 1);
    private static final V CENTER = new V(0, 0, 0);
    private final List<AcceleratorShell.Vertex> mesh;
    private final boolean distant;
    private final int light;

    private record V(double x, double y, double z) {
        V scaled(double k) { return new V(x*k, y*k, z*k); }
        V along(V v, double k) { return new V(x + v.x*k, y + v.y*k, z + v.z*k); }
        V cross(V v) { return new V(y*v.z - z*v.y, z*v.x - x*v.z, x*v.y - y*v.x); }
        V unit() {
            double length = sqrt(x*x + y*y + z*z);
            return new V(x / length, y / length, z / length);
        }
    }

    InstrumentShell(List<AcceleratorShell.Vertex> mesh, boolean distant, int light) {
        this.mesh = mesh;
        this.distant = distant;
        this.light = light;
    }

    private static int shade(int rgb, double k) {
        return min(255, (int)((rgb >> 16)*k)) << 16 | min(255, (int)((rgb >> 8 & 255)*k)) << 8
                | min(255, (int)((rgb & 255)*k));
    }

    private void vertex(V v, int rgb) {
        mesh.add(new AcceleratorShell.Vertex((float)v.x + .5F, (float)v.y + .5F, (float)v.z + .5F, rgb));
    }

    private void face(V a, V b, V c, V d, int rgb) {
        int start = rgb, end = rgb;
        if (rgb != light && rgb != GOLD) {
            var n = b.along(a, -1).cross(d.along(a, -1)).unit();
            double k = .68 + .27*n.y + .11*n.x - .13*n.z;
            start = shade(rgb, k * 1.09);
            end = shade(rgb, k * .83);
        }
        vertex(a, start);
        vertex(b, start);
        vertex(c, end);
        vertex(d, end);
    }

    private void spar(V a, V b, double width, double depth, int rgb) {
        var axis = b.along(a, -1).unit();
        var u = axis.cross(abs(axis.y) < .99 ? Y : Z).unit();
        var v = axis.cross(u);
        V first = null, last = null;
        for (int i = 0; i <= 4; i++) {
            var offset = CENTER.along(u, (i == 1 || i == 2 ? 1 : -1) * width * .5)
                    .along(v, (i == 2 || i == 3 ? 1 : -1) * depth * .5);
            var p = a.along(offset, 1);
            var q = b.along(offset, 1);
            if (i != 0) face(first, p, q, last, rgb);
            first = p;
            last = q;
        }
    }

    private record Section(double height, double radius, int material) {}

    private void revolve(V base, V axis, double r, double depth, int slices, double coverage, Section... profile) {
        var u = axis.cross(abs(axis.y) < .99 ? Y : Z).unit();
        var v = axis.cross(u);
        double step = TAU / slices;
        for (int i = 0; i < slices; i++) {
            double angle = (i + .5) * step;
            double end = angle + coverage * step;
            V a = CENTER.along(u, cos(angle)).along(v, sin(angle));
            V b = CENTER.along(u, cos(end)).along(v, sin(end));
            V left = null, right = null;
            for (var section : profile) {
                var center = base.along(axis, depth * section.height);
                var p = center.along(a, r * section.radius);
                var q = center.along(b, r * section.radius);
                if (left != null) face(left, right, q, p, section.material);
                left = p;
                right = q;
            }
        }
    }

    private void magnet(V base, V axis, double radius, double depth) {
        if (distant) {
            revolve(base, axis, radius, depth, 12, .97,
                    new Section(-.5, .72, 0), new Section(-.5, .94, RIM),
                    new Section(.12, 1, ALLOY), new Section(.26, 1, light),
                    new Section(.5, .94, RIM), new Section(.5, .72, TILE), new Section(-.5, .72, CHANNEL));
            return;
        }
        revolve(base, axis, radius, depth, 16, .98,
                new Section(-.5, .72, 0), new Section(-.5, .87, COPPER), new Section(-.43, .99, RIM),
                new Section(-.25, 1, ALLOY), new Section(-.18, .96, CARBON), new Section(.04, .96, CHANNEL),
                new Section(.13, .96, light), new Section(.19, 1, ALLOY), new Section(.35, 1, TILE),
                new Section(.5, .88, RIM), new Section(.5, .76, CHANNEL), new Section(.39, .71, light),
                new Section(-.5, .72, CARBON));
    }

    private void nozzle(V base, V axis, double radius, double depth) {
        revolve(base, axis, radius, depth, distant ? 10 : 16, .965,
                new Section(0, .96, 0), new Section(.12, 1, RIM), new Section(.22, 1, CHANNEL),
                new Section(.65, .57, ALLOY), new Section(.73, .55, COPPER), new Section(.92, .48, CARBON),
                new Section(1, .44, RIM), new Section(1, .29, light), new Section(.26, .14, CHANNEL));
        if (!distant) magnet(base.along(axis, .3 * depth), axis, radius, depth * .21);
    }

    private void vane(V base, V tip, V radial, double width) {
        V spine = tip.along(base,-1).unit();
        V normal = spine.cross(radial).unit();
        V rise = normal.cross(spine);
        V a = base.along(rise, width*.58);
        V b = base.along(tip.along(base,-1), .28).along(rise,width);
        V c = tip.along(rise,width*.18);
        V shoulder = base.along(tip.along(base,-1), .28);
        double half = width*.17;
        for (int side : SIDES) {
            var n = normal.scaled(side*half);
            face(base.along(n,1), a.along(n,1), b.along(n,1), shoulder.along(n,1), ALLOY);
            face(shoulder.along(n,1), b.along(n,1), c.along(n,1), tip.along(n,1), CHANNEL);
            if (!distant) {
                V seam = n.scaled(1.04);
                spar(shoulder.along(rise,width*.7).along(seam,1), c.along(seam,1), width*.07,width*.07, light);
                spar(a.along(seam,1), b.along(seam,1), width*.09,width*.09, COPPER);
            }
        }
        for (var edge : List.of(new V[]{base,a}, new V[]{a,b}, new V[]{b,c}, new V[]{c,tip}, new V[]{tip,base}))
            face(edge[0].along(normal,-half),edge[0].along(normal,half),
                    edge[1].along(normal,half),edge[1].along(normal,-half), RIM);
    }

    void rail(Megastructure.Rail rail) {
        V a = new V(rail.a().x(),rail.a().y(),rail.a().z());
        V b = new V(rail.b().x(),rail.b().y(),rail.b().z());
        V delta = b.along(a,-1);
        double length = sqrt(delta.x*delta.x + delta.y*delta.y + delta.z*delta.z);
        V axis = delta.unit();
        V side = axis.cross(abs(axis.y) > .99 ? Z : Y);
        V normal = axis.cross(side);
        spar(a, b, 1.42, 1.42, CHANNEL);
        for (int sign : SIDES) {
            spar(a.along(side, sign * .74), b.along(side, sign * .74), .18, 1.14, ALLOY);
            spar(a.along(normal, sign * .72), b.along(normal, sign * .72), .19, .08, shade(light,.67));
        }
        int sections = max(1, (int)round(length / (distant ? 44 : 26)));
        for (int i = 0; i < sections; i++) {
            V p = a.along(delta, (i + .5) / sections);
            spar(p.along(axis, -1.7), p.along(axis, 1.7), 2.11, 2.11, RIM);
            if (distant) continue;
            spar(p.along(axis, -1.13), p.along(axis, 1.13), 2.19, 2.19, CARBON);
            spar(p.along(axis, -.24), p.along(axis, .24), 2.26, 2.26, i % 3 == 0 ? GOLD : light);
            for (int sign : SIDES) {
                V q = p.along(side, sign * 1.07);
                spar(q.along(axis, -3.25), q.along(axis, 3.25), .22, .87, COPPER);
            }
        }
    }

    void detector(Frontier line) {
        for (int sx : SIDES) for (int sz : SIDES) {
            V bank = new V(sx * line.x, 0, sz * line.z);
            V anchor = new V(sx * 8, -3, sz * 8);
            V inward = anchor.along(bank, -1).unit();
            V socket = bank.along(inward, 3);
            spar(socket, anchor, 1.3, 1.4, ALLOY);
            spar(socket.along(Y, .74), anchor.along(Y, .74), .38, .13, light);
            nozzle(socket, inward, 4.1, line == Frontier.HALOSCOPE ? 10 : 16);
            spar(anchor.along(Y,-2), anchor.along(Y,10), 1.5, 1.5, CARBON);
            spar(anchor.along(Y,8.8), anchor.along(Y,10.1), 2.1, 2.1, RIM);
            spar(anchor, CENTER, 1, 1, ALLOY);
            for (int sy : SIDES) {
                V corner = new V(bank.x, sy * line.y, bank.z);
                V foot = corner.along(Y, -sy * 11);
                spar(foot, corner.along(X, -sx * 13), 2.3, 3.6, ALLOY);
                spar(foot, corner.along(Z, -sz * 13), 2.3, 3.6, ALLOY);
            }
        }
        switch (line) {
            case HALOSCOPE -> cavities();
            case TPC -> driftChamber();
            case COLLIDER -> intersectingRings();
            case INFLATOR -> expansion();
            case OBSERVATORY -> observatory();
        }
    }

    private void cavities() {
        for (int sz : SIDES) {
            V center = new V(0, 0, sz * 12);
            for (int side : SIDES) {
                V dir = new V(side, 0, 0);
                V end = center.along(dir, 77);
                nozzle(end, new V(-side, 0, 0), 10.2, 17);
                for (int j = 0; j < 4; j++)
                    magnet(center.along(dir, 10 + j * 15), dir, 8.7 + j*.46, j == 3 ? 8 : 5);
            }
            for (int j = 0; j < 8; j++) {
                double angle = TAU*(j + .5)/8;
                V runner = center.along(Y, 8.3*cos(angle)).along(Z, 8.3*sin(angle));
                spar(runner.along(X, -65), runner.along(X, 65), .85, .85, j % 2 == 0 ? COPPER : ALLOY);
            }
        }
        magnet(new V(0, 4, 0), Z, 6.1, 8);
    }

    private void driftChamber() {
        for (int sign : SIDES) {
            var dir = new V(0, sign, 0);
            magnet(CENTER.along(dir, 25), dir, 57, 11);
            magnet(CENTER.along(dir, 16), dir, 48, 5);
            nozzle(CENTER.along(dir, 30), new V(0,-sign,0), 21, 13);
            for (int i = 0; i < 12; i++) {
                double a = TAU * i / 12;
                V arm = new V(cos(a), 0, sin(a));
                V cap = arm.scaled(52).along(dir, 29);
                spar(cap, dir.scaled(29).along(arm, 15), 4, 2, ALLOY);
                if (!distant) {
                    V pickup = dir.scaled(29).along(arm, 35);
                    magnet(pickup, dir, 6, 4);
                }
            }
        }
        for (int i = 0; i < 24; i++) {
            V electrode = new V(48 * cos(i*TAU/24), 0, 48 * sin(i*TAU/24));
            spar(electrode.along(Y,-27), electrode.along(Y,27), 1.8, 1.8, CHANNEL);
            V wire = electrode.along(electrode, -.026);
            spar(wire.along(Y,-23), wire.along(Y,23), .51, .51, light);
            if (i % 3 == 0) for (int side : SIDES)
                vane(electrode.along(Y,side*24), electrode.along(Y,side*4), electrode, 8);
        }
    }

    private void intersectingRings() {
        for (V axis : List.of(X, Z)) {
            V normal = axis.cross(Y);
            for (int i = 0; i < 48; i++) {
                double a = i*TAU/48, b = (i+1)*TAU/48;
                V p = normal.scaled(65*sin(a)).along(Y,54*cos(a));
                V q = normal.scaled(65*sin(b)).along(Y,54*cos(b));
                for (int sign : SIDES) {
                    spar(p.along(axis, sign*5), q.along(axis, sign*5), 5.4, 5.4, i%3 == 0 ? ALLOY : CHANNEL);
                    spar(p.along(axis, sign*7.9), q.along(axis, sign*7.9), .54, .54, light);
                }
                if (i % 4 == 2) {
                    var tangent = normal.scaled(65*cos(a)).along(Y, -54*sin(a)).unit();
                    magnet(p, tangent, 10.5, 9);
                }
            }
            for (int sign : SIDES) {
                var beam = CENTER.along(axis, sign);
                V end = CENTER.along(beam, 62);
                nozzle(end, CENTER.along(beam,-1), 13, 33);
                magnet(CENTER.along(beam,24), beam, 9, 4);
                for (int y : SIDES) {
                    V support = beam.scaled(72).along(Y, 42*y);
                    vane(beam.scaled(61), support, beam.scaled(-1), 9);
                }
            }
        }
    }

    private void expansion() {
        for (int sx : SIDES) for (int sy : SIDES) for (int sz : SIDES) {
            var corner = new V(80*sx,48*sy,80*sz);
            var inward = CENTER.along(corner,-1).unit();
            spar(corner, CENTER.along(corner,.24), 3.3, 3.3, ALLOY);
            V normal = new V(sz,0,-sx);
            for (int sign : SIDES) {
                var wing = normal.scaled(sign * 5.6);
                vane(corner.scaled(.78).along(wing,1), corner.scaled(.32).along(wing,.69), wing, 7);
            }
            for (int j = 0; j < 3; j++) {
                V p = CENTER.along(corner,.85-j*.25);
                nozzle(p,inward,12-j*2.4,21-j*2);
            }
        }
        for (int sign : SIDES) {
            var cap = new V(0, sign*41, 0);
            magnet(cap, Y, 27, 9);
            nozzle(cap, new V(0,-sign,0), 15, 16);
        }
    }

    private void observatory() {
        for (V side : List.of(X, Z)) for (int hand : SIDES) for (int mirror : SIDES) {
            V axis = side.scaled(hand);
            V tangent = axis.cross(Y).scaled(mirror);
            var base = axis.scaled(96).along(tangent, 48);
            var detector = axis.scaled(48).along(tangent, 48);
            nozzle(base, axis.scaled(-1), 12, 34);
            spar(base,detector,3.1,3.1,CHANNEL);
            for (int sign : SIDES) {
                V end = base.along(Y,sign*40);
                vane(base.along(axis,-16),end,tangent,9);
                spar(detector.along(Y,sign*3),base.along(axis,-22).along(Y,sign*5),.71,.71,light);
            }
        }
        for (int sign : SIDES) {
            V axis = new V(0,-sign,0);
            var cap = new V(0,sign*72,0);
            magnet(cap, Y, 47, 9);
            magnet(cap.along(axis,7), Y, 33, 5);
            nozzle(cap.along(axis,-7), axis, 18, 37);
            for (int sx : SIDES) for (int sz : SIDES) {
                V lens = new V(48*sx,sign*69,48*sz);
                V dir = CENTER.along(lens,-1).unit();
                spar(lens, cap, 4.3, 3.2, ALLOY);
                var brace = new V(lens.x,sign*39,lens.z);
                spar(lens, brace, 3.5, 3.5, CHANNEL);
                var rim = new V(96*sx, sign*80, 96*sz);
                vane(lens, rim, axis, 12);
                vane(brace, cap.along(axis,34), axis, 5);
                magnet(lens, dir, 16, 7);
                revolve(lens, dir, 14, 8, distant ? 12 : 24, .955,
                        new Section(.36,.99,0), new Section(-.17,.68,TILE), new Section(-.23,.6,CHANNEL),
                        new Section(-.45,.31,RIM), new Section(-.4,.18,light));
                for (int k : SIDES)
                    spar(lens.along(X,k*10), lens.along(dir,17), 1.2, 1.2, COPPER);
            }
            magnet(cap.along(axis, 37), Y, 12, 4);
            for (V guide : List.of(X, Z)) for (int side : SIDES) {
                var p = cap.along(guide, side*36);
                var q = cap.along(guide, side*96).along(axis,-8);
                vane(p,q,axis,9);
                spar(p.along(axis,4),q.along(axis,5),.65,.65,light);
            }
        }
    }

    void tower(Chamber chamber) {
        int radius = chamber.radius;
        int half = radius / 2;
        double width = min(1.46, .73 + .09 * radius);
        for (int x : SIDES) for (int z : SIDES) {
            V post = new V(x*radius, 0, z*radius);
            spar(post.along(Y,-half), post.along(Y,half), 1.33,1.33,CHANNEL);
            if (!distant) magnet(post, Y, width, .7);
            for (int sign : SIDES) {
                V end = post.along(Y,sign * half);
                V axis = new V(0, -sign, 0);
                var shoulder = end.along(axis,-.55);
                nozzle(shoulder, axis, width, half*.67+.39);
                if (!distant) {
                    revolve(shoulder, axis, width, .18, 12, 1,
                            new Section(.01,.96,0), new Section(-.42,.79,ALLOY),
                            new Section(-.43,.69,light), new Section(-.85,.64,CHANNEL),
                            new Section(-.85,.24,CARBON), new Section(-.53,.12,RIM),
                            new Section(-.53,.01,light));
                }
                if (x == 1) spar(end, new V(-radius, end.y, end.z), .42, .34, ALLOY);
                if (z == 1) spar(end, new V(end.x, end.y, -radius), .42, .34, ALLOY);
                if (!distant) {
                    V guide = end.along(Y,.18*sign);
                    if (x == 1) spar(guide, new V(-radius, guide.y, guide.z), .07, .026, light);
                    if (z == 1) spar(guide, new V(guide.x, guide.y, -radius), .07, .026, light);
                }
            }
        }
        double aperture = radius == 2 ? 1.09 : .53 * radius;
        for (int sign : SIDES) {
            V axis = new V(0,sign,0);
            V seat = axis.scaled(half + .13);
            magnet(seat, Y, aperture, .31);
            for (int x : SIDES) for (int z : SIDES)
                spar(seat.along(new V(x,0,z), aperture*.65), new V(x*radius,sign*half,z*radius), .32,.21, RIM);
        }
        switch (chamber) {
            case DIRAC -> {
                for (int side : SIDES) {
                    V dir = Y.scaled(side);
                    revolve(dir.scaled(.55), dir, .97, .58, distant ? 8 : 16, .96,
                            new Section(0,.37,0), new Section(.17,.48,light), new Section(.63,.79,CHANNEL),
                            new Section(.71,.85,COPPER), new Section(.92,.94,ALLOY));
                }
            }
            case LAMINATOR -> {
                for (int side : SIDES) {
                    for (int layer = -2; layer <= 2; layer++) {
                        double x = side * (1.48 + .09 * abs(layer));
                        V shelf = new V(x, layer * .37, 0);
                        spar(shelf.along(Z, -2), shelf.along(Z, 2), .84, .13, layer == 0 ? light : RIM);
                        if (!distant) {
                            V lip = shelf.along(X,side*.43);
                            spar(lip.along(Z,-1.52),lip.along(Z,1.52),.06,.09, layer == 0 ? TILE : COPPER);
                        }
                    }
                    V sled = new V(side * .81, 0, 0);
                    spar(sled.along(Z,-1.3),sled.along(Z,1.3),.65,.48,CHANNEL);
                }
            }
            case COLUMN -> {
                for (int i = -2; i <= 2; i++) {
                    V electrode = Y.scaled(.41*i);
                    revolve(electrode, Y, 1.42, .26, distant ? 6 : 14, .975,
                            new Section(-.5,.71,0), new Section(-.32,1,COPPER), new Section(.13,1,CHANNEL),
                            new Section(.32,1,light), new Section(.5,.73,RIM));
                }
                for (int sign : SIDES) {
                    V arm = X.scaled(3*sign);
                    spar(arm.along(Z,-3),arm.along(Z,3),.58,.32,ALLOY);
                    spar(arm,X.scaled(sign),.46,.29,light);
                }
            }
            case COMPRESSOR -> {
                for (V side : List.of(X,Z)) for (int sign : SIDES) {
                    V axis = side.scaled(-sign);
                    V bank = axis.scaled(-5);
                    V piston = bank.along(Y,2);
                    spar(bank.along(Y,-2), piston, 1.2, 1.2, CHANNEL);
                    revolve(piston,axis,1.3,3.12, distant ? 6 : 12, .97,
                            new Section(0,.95,0), new Section(.16,1,ALLOY), new Section(.3,1,CHANNEL),
                            new Section(.32,.62,COPPER), new Section(.82,.62,RIM),
                            new Section(.84,.91,light), new Section(1,.91,CHANNEL), new Section(1,.21,TILE));
                    spar(bank, axis.scaled(-.57),.57,.78,ALLOY);
                }
            }
            case FORGE -> {
                for (int x : SIDES) for (int z : SIDES) {
                    V axis = new V(x,0,z).unit();
                    V pedestal = new V(7*x,3,7*z);
                    V collector = axis.scaled(3.7).along(Y,3.28);
                    V mirror = axis.scaled(6.4).along(Y,6);
                    vane(collector, mirror, axis, 1.67);
                    vane(pedestal, mirror, axis.scaled(-1), 1.43);
                    spar(collector.along(axis,-.41),mirror.along(axis,-.41),.17,.17,light);
                    V feed = new V(7*x,-3,7*z);
                    vane(feed, axis.scaled(1), Y, 1.86);
                }
            }
        }
    }

    void compression() {
        for (int side : SIDES) {
            V out = X.scaled(side);
            V inward = X.scaled(-side);
            V bank = out.scaled(24);
            V core = out.scaled(Degeneracy.SENSOR_X);
            V seat = out.scaled(12);
            var port = core.along(Y, Degeneracy.SENSOR_Y);
            spar(core, port, 1.18, 1.32, ALLOY);
            magnet(port.along(Y,-.73), Y, 1.42, .58);
            magnet(bank.along(inward,1.4), X, 2.5, 1.3);
            nozzle(bank.along(inward,2), inward, 3.9, 4.1);
            magnet(core, X, 4.7, 1.63);
            magnet(seat, X, 11.86, 2.2);
            magnet(seat.along(inward,2.25), X, 8.62, .81);
            revolve(seat.along(out, 3.9), inward, 7.4, 9, distant ? 12 : 24, .93,
                    new Section(0,.56,0), new Section(.12,.84,RIM), new Section(.22,.95,CHANNEL),
                    new Section(.3,1,COPPER), new Section(.38,.94,CARBON), new Section(.42,.91,light),
                    new Section(.69,.82,ALLOY), new Section(.8,.71,CHANNEL), new Section(.87,.73,TILE),
                    new Section(.98,.65,RIM), new Section(1,.49,light), new Section(.3,.27,CARBON));
            for (int i = 0; i < 8; i++) {
                double angle = i * TAU / 8;
                V normal = Y.scaled(cos(angle)).along(Z,sin(angle));
                V pad = seat.along(normal,11.86);
                V foot = core.along(normal,3.55);
                V tip = out.scaled(5.35).along(normal,5.05);
                vane(foot, pad, normal, 2.16);
                vane(pad,tip,normal,1.6);
                spar(pad.along(normal,.48),tip.along(normal,.64),.21,.21,light);
                if (!distant) {
                    V tangential = X.cross(normal);
                    for (int hand : SIDES) {
                        V rim = pad.along(tangential,hand*.84);
                        spar(rim.along(inward,1.7),rim.along(out,1.7),.55,1.27,COPPER);
                    }
                }
                if ((i & 1) == 0) {
                    spar(bank.along(normal,1.46),foot,.66,.81,CHANNEL);
                    spar(bank.along(normal,1.75),foot.along(normal,.33),.12,.12,light);
                }
            }
            V skid = Z.scaled(3.8*side).along(Y,-6.9);
            spar(skid.along(X,-14),skid.along(X,14),1.28,1.22,CHANNEL);
            spar(skid.along(X,-12).along(Y,.64),skid.along(X,12).along(Y,.64),.27,.12,light);
            for (int hand : SIDES) {
                V brace = skid.along(X, hand*9.3);
                vane(brace, Z.scaled(side*1.17).along(Y,-1),Y,1.4);
            }
        }
        magnet(Y.scaled(-1.17), Y, 2.56,.86);
        nozzle(Y.scaled(-4.8),Y,3.2,3.2);
    }

    void opticalBench(int span, int top, double scale) {
        V center = new V(0, top*.29, span*.5);
        for (int sign : SIDES) {
            V axis = new V(0,0,-sign);
            double offset = min(span*.41,scale*10.5);
            V end = center.along(Z, sign*offset);
            nozzle(end, axis, scale*3.12, offset*.42);
            for (int side : SIDES) {
                V near = end.along(X,side*2.75*scale);
                V far = center.along(X,side*2.75*scale);
                spar(near,far,.36*scale,.76*scale, CHANNEL);
                spar(near.along(Y,.41*scale),far.along(Y,.41*scale),.08*scale,.11*scale,light);
            }
        }
    }

    void accelerator(double radius, int height, double size) {
        for (V axis : List.of(X, Z)) for (int sign : SIDES) {
            V inward = axis.scaled(-sign);
            V seat = axis.scaled(sign * radius);
            for (int y : SIDES) {
                V cap = seat.along(Y, y * height);
                magnet(cap, axis, 1.54*size, 1.18*size);
                V start = seat.along(Y, y * height * .58);
                spar(start, cap.along(inward, 2.8*size), .43*size,.54*size, RIM);
            }
            double offset = radius == 10 ? 2.1 : 6.6;
            nozzle(seat.along(inward, offset), inward, 1.45*size, 2.35*size);
            magnet(seat.along(inward, offset + 2.68*size), axis, size, .59*size);
        }
    }

    void matrix() {
        for (int x : SIDES) for (int z : SIDES) {
            V axis = new V(-x, .4, -z).unit();
            V tip = new V(3*x,0,3*z);
            nozzle(tip.along(axis,.9),axis,.51,.83);
            V anchor = new V(x*.94,-.36,z*.94);
            spar(anchor, tip.along(Y,-1.8), .24, .37, ALLOY);
            spar(anchor.along(Y,.21), tip.along(Y,-1.59), .09, .1, light);
        }
    }
}
