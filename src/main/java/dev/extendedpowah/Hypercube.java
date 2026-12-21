package dev.extendedpowah;

import static java.lang.Math.*;

final class Hypercube {
    interface Edge {
        void connect(int from, int to, CollisionMesh.Point a, CollisionMesh.Point b);
    }

    static void project(int dimensions, double phase, double radius, Edge edges) {
        if (dimensions != 4 && dimensions != 5) throw new IllegalArgumentException("Expected 4 or 5 axes");
        int count = 1 << dimensions;
        var points = new CollisionMesh.Point[count];
        double sa = sin(phase), ca = cos(phase);
        double sb = sin(2*phase + .43), cb = cos(2*phase + .43);
        double sc = sin(phase - .31), cc = cos(phase - .31);
        double tilt = cos(.56), pitch = sin(.56);
        double scale = radius * .88 / sqrt(dimensions);
        for (int i = 0; i < count; i++) {
            int x = (i & 1) == 0 ? -1 : 1;
            int y = (i & 2) == 0 ? -1 : 1;
            int z = (i & 4) == 0 ? -1 : 1;
            int w = (i & 8) == 0 ? -1 : 1;
            int v = dimensions == 4 ? 0 : (i & 16) == 0 ? -1 : 1;
            double a = ca*x - sa*w, d = sa*x + ca*w;
            double b = cb*y - sb*z, c = sb*y + cb*z;
            double h = dimensions == 4 ? b : cc*b - sc*v;
            double fifth = dimensions == 4 ? 0 : sc*b + cc*v;
            double k = scale / (1 - d*.18 - fifth*.09);
            double depth = c*tilt - h*pitch;
            points[i] = new CollisionMesh.Point(k*(cc*a - sc*depth), k*(c*pitch + h*tilt), k*(sc*a + cc*depth));
            for (int bit = 1; bit < count; bit <<= 1)
                if ((i & bit) != 0) edges.connect(i ^ bit, i, points[i ^ bit], points[i]);
        }
    }
}
