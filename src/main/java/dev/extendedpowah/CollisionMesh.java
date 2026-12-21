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

    private static final int[] SIGNS = {-1, 1};
    private static final int FLARE_SIDES = 12;
    private static final double[] COS = new double[FLARE_SIDES+1];
    private static final double[] SIN = new double[FLARE_SIDES+1];

    static {
        for (int i = 0; i <= FLARE_SIDES; i++) {
            COS[i] = cos(TAU*i/FLARE_SIDES);
            SIN[i] = sin(TAU*i/FLARE_SIDES);
        }
    }

    static void experiment(double time, double clock, Frontier line, double x, double y, double z, Vertex out) {
        if (time < 0) return;
        var mesh = new CollisionMesh(out, 30, false, x, y + focus(false), z);
        int color = line.light;
        boolean live = time < 60;
        double drive = FieldOptics.envelope(time, 60);
        double t = FieldOptics.turns(clock, 240, time, 60) % 1;
        double spin = TAU*t;
        double peak = live ? exp(-abs(time - 34)*.16) : 0;
        double width = .12 + .18*drive;
        double energy = .39 + .37*drive;
        var origin = new Point(0,4,0);
        if (live) {
            double progress = min(1, time/34);
            for (int sx : SIGNS) for (int sz : SIGNS) {
                var source = new Point(line.x*sx, 0, line.z*sz);
                var head = between(source, origin, progress);
                var tail = between(source, origin, max(0,progress - .24*(1-peak)));
                mesh.stroke(source, origin, width, color, energy*.48, energy*.6);
                mesh.stroke(tail, head, width*4, color, 0, energy);
                mesh.stroke(tail, head, width*.87, WHITE, 0, energy);
                if (progress < 1) mesh.flash(head.x,head.y,head.z, 2.4,2.4,color,energy);
            }
        }
        switch (line) {
            case HALOSCOPE -> {
                for (int bank : SIGNS) {
                    double f = .5 - .5*cos(spin);
                    for (int side : SIGNS) {
                        var a = new Point(66*side, 0, 12*bank);
                        var b = new Point(0, 0, 12*bank);
                        mesh.flow(a, b, f, width*1.4, color, energy);
                        mesh.stroke(b, origin, width, color, energy, energy);
                        if (live) for (int lane : SIGNS) {
                            Point last = a;
                            for (int i = 1; i <= 20; i++) {
                                double u = i / 20.0, wave = (u*3-t)*TAU;
                                double r = (1-u)*4.5*lane;
                                var p = new Point(66*side*(1-u), r*sin(wave),12*bank+r*cos(wave));
                                mesh.stroke(last,p,width*.57,ICE,energy,energy);
                                last = p;
                            }
                        }
                    }
                }
            }
            case TPC -> {
                double h = 19*cos(spin);
                for (int i = 0; i < 12; i++) {
                    double a = i*TAU/12;
                    double u = 43*cos(a), v = 43*sin(a);
                    var charge = new Point(u,h,v);
                    mesh.stroke(new Point(u, -19, v), new Point(u,19,v), width*.44,color,.21,.42);
                    mesh.stroke(charge, new Point(u, h + 4*sin(spin), v), width*2, ICE, energy, 0);
                    mesh.flash(u,h,v,.8+drive,1+drive*2,color,energy);
                    if (live) {
                        var scatter = new Point(13*cos(a*5),h*.27,13*sin(a*5));
                        mesh.stroke(charge, scatter, width, color, .05,energy);
                        mesh.stroke(scatter, origin, width, ICE,energy,.12);
                    }
                }
                mesh.cones(4,11,20,spin,drive,color,live ? 16 : 8);
            }
            case COLLIDER -> {
                for (int sign : SIGNS) {
                    Point last = null;
                    int steps = live ? 42 : 24;
                    for (int i = 0; i <= steps; i++) {
                        double a = spin*sign*2 - i*.039*sign;
                        double u = 65*sin(a), h = 54*cos(a), v = 1.4*sin(3*a);
                        var p = sign > 0 ? new Point(u,h,v) : new Point(v,h,u);
                        double decay = 1 - (double)i/steps;
                        if (last != null) mesh.strand(last,p,width*decay*1.25,sign > 0 ? color : ICE);
                        else mesh.flash(p.x,p.y,p.z,5,5,WHITE,.88);
                        last = p;
                    }
                    for (int side : SIGNS) {
                        var inlet = new Point(sign > 0 ? 53*side : 0, 0, sign > 0 ? 0 : 53*side);
                        mesh.flow(inlet, origin, min(1,time/34), width,sign > 0 ? color : ICE,energy);
                    }
                }
                if (live) mesh.tracks(origin, 25, spin, drive, color);
            }
            case INFLATOR -> mesh.polytope(4, spin, 39 - 16*drive + 4*peak, 4, width*1.64, color, .64+.34*drive, live);
            case OBSERVATORY -> {
                for (int sign : SIGNS) {
                    var source = new Point(0,sign*35,0);
                    mesh.flow(source, origin, live ? min(1,time/34) : t, width*1.8,color,energy);
                    for (int a : SIGNS) for (int b : SIGNS) {
                        Point lens = new Point(48*a, 69*sign,48*b);
                        mesh.stroke(lens, origin, width*1.2, color, .26*energy,energy);
                        if (live) {
                            mesh.flash(lens.x,lens.y,lens.z,7,7,color,.62*drive);
                            mesh.flow(lens,origin, min(1,time/34),width*.61,ICE,energy);
                        }
                    }
                }
                mesh.polytope(5,spin,44 - 17*drive,4,width*1.3,color,.51+.33*drive,live);
            }
        }
        if (live) mesh.caustic(origin, line == Frontier.HALOSCOPE ? 8 : 18, color, peak);
    }

    private void polytope(int dimensions, double phase, double radius, double center, double width,
                          int tint, double energy, boolean live) {
        Hypercube.project(dimensions, phase, radius, (i, j, p, q) -> {
            var a = new Point(p.x, p.y+center, p.z);
            var b = new Point(q.x, q.y+center, q.z);
            int color = (i ^ j) >= 8 ? WHITE : (j & 8) != 0 ? tint : ICE;
            double alpha = energy * (.77 + .22 * (p.z + q.z) / (2*radius));
            stroke(a,b, width*1.83, color,alpha,alpha);
            if (!live) return;
            stroke(a,b, width*4.7,color,alpha*.2,alpha*.2);
            if (dimensions == 4 && radius > 8 && (i ^ j) == 8) {
                var source = new Point((i & 1) == 0 ? -19 : 19, (i & 2) == 0 ? -11.4 : 11.4, (i & 4) == 0 ? -19 : 19);
                stroke(source,a,width*.47,tint,energy*.61,energy*.12);
            }
            if ((j ^ i) == 1) {
                flash(a.x,a.y,a.z,width*4,width*4,tint,energy);
                flash(b.x,b.y,b.z,width*4,width*4,WHITE,energy);
            }
        });
    }

    private void flow(Point a, Point b, double t, double width, int tint, double energy) {
        stroke(a,b,width*3.8,tint, .1,energy*.39);
        stroke(a,b,width*.67,tint, energy*.45,energy);
        var head = between(a,b,t);
        var tail = between(a,b,max(0,t-.33));
        stroke(tail,head,width*1.3,WHITE,0,energy);
        if (t < 1) flash(head.x,head.y,head.z,4*width,4*width,WHITE,energy);
    }

    private void caustic(Point p, double size, int color, double gain) {
        flash(p.x,p.y,p.z,size*2.8,size*.054,WHITE,gain);
        flash(p.x,p.y,p.z,size*.72,size*.72,color,gain*.43);
        flash(p.x,p.y,p.z,size*.19,size*.16,WHITE,gain*.75);
    }

    private void tracks(Point center, double size, double spin, double power, int tint) {
        if (power < .01) return;
        for (int sign : SIGNS) for (int track = 0; track < 4; track++) {
            double angle = spin + track*PI*.5;
            Point previous = center;
            for (int i = 1; i <= 14; i++) {
                double u = i/14.0;
                double a = angle+sign*u*2.1;
                double radius = size * power * u * (.51 + .1*track);
                var p = new Point(radius*cos(a), center.y + radius*(.63-.18*track)*sign, radius*sin(a));
                stroke(previous,p,size*.011,sign < 0 ? tint : ICE,power*(1-u),power*(1-u));
                previous = p;
            }
        }
    }

    private void cones(double center, double halfHeight, double aperture, double phase,
                       double gain, int color, int rays) {
        for (int sign : SIGNS) {
            int band = sign > 0 ? color : ICE;
            var tip = new Point(0, center, 0);
            for (int i = 0; i < rays; i++) {
                double a = sign*phase+i*TAU/rays;
                var start = new Point(aperture*cos(a), center+sign*halfHeight, aperture*sin(a));
                double k = .14 + .5*gain;
                stroke(start,tip,aperture*.022,band,.16,k);
                double progress = (phase*2/TAU + (double)i/rays) % 1;
                stroke(between(start,tip,max(0,progress-.27)),between(start,tip,progress),aperture*.038,band,0,k);
            }
        }
    }

    static final double CONVERGENCE = 2.65;

    static void spacetime(double age, double clock, CosmicProgram program, double x, double y, double z, Vertex out) {
        if (age < 0) return;
        double r = program.radius;
        double h = r * .34 + 2;
        double pulse = FieldOptics.envelope(age, 32);
        double spin = TAU * clock / 240;
        double a = cos(3*spin), b = sin(3*spin), c = cos(2*spin), d = sin(2*spin);
        double size = (1.35+r*.092) * (1-.34*pulse);
        int tint = program == CosmicProgram.STAR ? 0xffaa58 : program == CosmicProgram.COSMOS ? 0xae9dff : ICE;
        var mesh = new CollisionMesh(out, 30, false, x, y + focus(false) - h, z);
        var corners = new Point[16];
        for (int i = 0; i < 16; i++) {
            double u = (i&1)*2-1, v = (i&2)-1, w = (i&4)/2-1, t = (i&8)/4-1;
            double scale = 3.1*size / (3.1 - u*b - t*a);
            double xx = (u*a-t*b)*scale;
            double yy = (v*c-w*d)*scale;
            double zz = (v*d+w*c)*scale;
            corners[i] = new Point(xx*c-zz*d, h+yy, zz*c+xx*d);
            mesh.flash(corners[i].x, corners[i].y, corners[i].z, size*.13, size*.13, WHITE, .86);
            for (int bit = 1; bit < 16; bit *= 2) if ((i & bit) != 0) {
                var from = corners[i^bit];
                mesh.stroke(from, corners[i], .15*size, tint, .14, .14);
                mesh.stroke(from, corners[i], .026*size, bit == 8 ? WHITE : ICE, .87, .87);
            }
        }
        var focus = new Point(0, h, 0);
        for (int sx : SIGNS) for (int sz : SIGNS) {
            var terminal = new Point(sx*(r*.76-1), r*.64+1, sz*(r*.76-1));
            mesh.stroke(terminal,focus,.014*r,ICE,.35,.02);
            if (pulse > .001) mesh.flow(terminal, focus, min(1, age/17), .009*r, tint, pulse*.6);
        }
        double flare = (1.1+.075*r)*(.5+.54*pulse);
        mesh.flash(0,h,0,flare*2,flare,tint,.21+.21*pulse);
        mesh.flash(0,h,0,flare*.18,flare*.18,WHITE,.78);
        if (program == CosmicProgram.COSMOS) {
            var seed = new Point(0,32,0);
            mesh.stroke(focus,seed,.7,WHITE,.63,.23);
            if (pulse > 0) mesh.flow(focus,seed,Math.clamp((age-14)/16,0,1),.48,tint,pulse*.56);
        }
    }

    static void compression(double age, double clock, int tint, double x, double y, double z, Vertex out) {
        if (age < 0) return;
        var mesh = new CollisionMesh(out, 30, false, x, y + focus(false) - CONVERGENCE, z);
        double drive = FieldOptics.envelope(age, Degeneracy.PERIOD);
        double collapse = min(1, drive*1.18);
        double spin = TAU * FieldOptics.turns(clock, 100, age, Degeneracy.PERIOD);
        double gap = 5.4 * (1 - collapse);
        double hot = exp(-abs(age-34)*.2);
        double phase = min(1,age/34);
        double radius = 1.91 - 1.42*collapse;
        for (int sign : SIGNS) {
            int color = sign < 0 ? ICE : tint;
            var core = new Point(sign*gap, CONVERGENCE, 0);
            mesh.flash(core.x,core.y,0,radius*1.17,radius*1.17,color,.53+.36*drive);
            mesh.flash(core.x,core.y,0,radius*.4,radius*.4,WHITE,.78);
            for (int band = 0; band < 4; band++) {
                double base = band*TAU/4 + sign*spin;
                var last = core;
                int steps = drive > 0 ? 22 : 12;
                for (int i = 1; i <= steps; i++) {
                    double t = (double)i/steps;
                    double a = base + sign*t*5.8;
                    double r = radius*(.12+1.24*t);
                    var next = new Point(core.x + sign*r*t*1.27,
                            CONVERGENCE + r*cos(a) - t*t*.75, r*sin(a));
                    mesh.stroke(last,next,.13 + .11*drive,color,.82*(1-t),.77*(1-t));
                    last = next;
                }
                if (drive > 0) {
                    var mouth = new Point(sign*10, 4.2*cos(base), 4.2*sin(base));
                    mesh.flow(mouth,core,phase,.09,color,drive*.81);
                }
            }
            if (hot > .025) {
                double extent = 2+11*hot;
                var focus = new Point(0, CONVERGENCE, 0);
                var end = new Point(sign*.91, CONVERGENCE + sign*extent, sign*extent*.19);
                mesh.stroke(focus,end,1.1*hot,tint,hot*.8,0);
                mesh.stroke(focus,end,.24*hot,WHITE,hot,0);
            }
        }
        mesh.caustic(new Point(0,CONVERGENCE,0), 5.3, tint, hot);
    }

    static void chamber(double age, double clock, Chamber tower, double x, double y, double z, Vertex out) {
        if (age < 0) return;
        double center = tower.focus();
        var mesh = new CollisionMesh(out, 30, false, x, y + focus(false) - center, z);
        double gain = FieldOptics.envelope(age, Chamber.PERIOD);
        double phase = TAU * FieldOptics.turns(clock,160,age,Chamber.PERIOD);
        double radius = tower.radius;
        int tint = tower.tint;
        var point = new Point(0,center,0);
        switch (tower) {
            case DIRAC -> mesh.cones(center, .83, .96, phase, gain, tint, 16);
            case LAMINATOR -> mesh.polytope(4,phase,.72-.34*gain,center,.018,tint,.32+.64*gain,gain>.1);
            case COLUMN -> mesh.cones(center,.54,1.2,phase,gain,tint,10);
            case COMPRESSOR -> mesh.polytope(4,phase,1.9-gain,center,.034,tint,.28+.69*gain,gain>.1);
            case FORGE -> {
                mesh.cones(center,1.84,2.42,phase,gain,tint,14);
                mesh.tracks(point,3,phase,gain,tint);
            }
        }
        if (gain <= 0) return;
        for (int a : SIGNS) for (int b : SIGNS) {
            var source = new Point(a*radius,0,b*radius);
            mesh.flow(source,point,min(1,age/17),radius*.018,tint,.79*gain);
        }
        mesh.caustic(point,radius*.46,tint,gain*gain);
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
        mesh.polytope(4,time*.17,.73-.61*converge,1.12,.016,0x5bffdf,fade*.84,false);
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
            mesh.conesAtBench(time, y, z, radius, envelope);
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

    private void conesAtBench(double time, double y, double z, double radius, double envelope) {
        var center = new Point(0, y, z);
        for (int sign : SIGNS) for (int i = 0; i < 12; i++) {
            double phase = TAU*i/12 + time*.12*sign;
            var lens = new Point(radius*cos(phase),y+radius*sin(phase),z+sign*radius*1.65);
            var packet = between(lens,center,min(1,time/10));
            stroke(lens,center,.18,ICE,.23*envelope,.65*envelope);
            stroke(lens,packet,.14,WHITE,0,envelope);
        }
        caustic(center,radius,ICE,envelope*exp(-abs(time-10)*.5));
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
        tracks(new Point(0,y,0),scale*2.65,tick*.044,amount,0xb6a5ff);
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
        if (alpha * power < 1.0 / 255) return;
        for (int i = 0; i < FLARE_SIDES; i++) {
            double x0 = w * COS[i], y0 = h * SIN[i];
            double x1 = w * COS[i+1], y1 = h * SIN[i+1];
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
