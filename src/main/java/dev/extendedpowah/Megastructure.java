package dev.extendedpowah;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

record Megastructure(List<Part> parts, List<Rail> rails) {
    record Point(int x, int y, int z) {}
    enum Kind { IRON, COIL, CELL, LAMP }
    record Part(Point point, Kind kind) {}
    record Rail(Point a, Point b) {}

    static Megastructure build(Beamline.Station station, int x, int y, int z) {
        var layout = new Layout();
        switch (station) {
            case HALOSCOPE -> {
                for (int i : List.of(-8, 8))
                    for (int k : List.of(-z, z)) layout.line(-x, i, k, x, i, k);
                for (int i = -x; i <= x; i += 16) layout.yz(i, y, z);
                for (int j : List.of(-y, y)) layout.line(-x, j, 0, x, j, 0);
            }
            case TPC -> {
                for (int h = -y; h <= y; h += 16) layout.xz(x, h, z);
                for (int k = -48; k <= 48; k += 16) {
                    layout.line(k, y, -z, k, y, z);
                    layout.line(-x, -y, k, x, -y, k);
                }
            }
            case COLLIDER -> {
                for (int offset : List.of(-12, 0, 12)) {
                    layout.xy(x, y, offset);
                    layout.yz(offset, y, z);
                }
                for (int h : List.of(-y, y)) layout.xz(x, h, z);
            }
            case INFLATOR -> {
                for (int shell = 1; shell <= 4; shell++)
                    layout.cage(shell * 20, shell * 12, shell * 20);
                for (int h : List.of(-y, y)) {
                    layout.line(0, h, -z, 0, h, z);
                    layout.line(-x, h, 0, x, h, 0);
                }
                for (int s : List.of(-1, 1)) layout.line(0, 12 * s, 0, 0, y * s, 0);
                for (int h : List.of(12, 24, 36)) for (int s : List.of(-1, 1))
                    layout.line(-h / 12 * 20, h * s, 0, h / 12 * 20, h * s, 0);
            }
            case OBSERVATORY -> {
                layout.cage(x, y, z);
                for (int h : List.of(-40, 0, 40)) layout.xz(x, h, z);
                for (int k : List.of(-48, 48)) {
                    layout.xy(x, y, k);
                    layout.yz(k, y, z);
                }
                layout.cage(48, 40, 48);
            }
            default -> throw new IllegalArgumentException(station.id);
        }
        for (int i : List.of(-x, x)) for (int k : List.of(-z, z)) {
            if (station != Beamline.Station.INFLATOR && station != Beamline.Station.OBSERVATORY
                    && station != Beamline.Station.HALOSCOPE) layout.line(i, -y, k, i, y, k);
            layout.blocks.put(new Point(i, 0, k), Kind.CELL);
            for (int j : List.of(-y, y)) layout.blocks.put(new Point(i, j, k), Kind.COIL);
        }
        for (int i : List.of(-4, 4)) {
            layout.blocks.put(new Point(0, 0, i), Kind.LAMP);
            layout.blocks.put(new Point(i, 0, 0), Kind.LAMP);
        }
        var parts = layout.blocks.entrySet().stream().map(e -> new Part(e.getKey(), e.getValue())).toList();
        return new Megastructure(parts, List.copyOf(layout.rails));
    }

    private static final class Layout {
        final Map<Point, Kind> blocks = new LinkedHashMap<>();
        final List<Rail> rails = new ArrayList<>();

        void line(int x, int y, int z, int endX, int endY, int endZ) {
            var end = new Point(endX, endY, endZ);
            rails.add(new Rail(new Point(x, y, z), end));
            while (true) {
                var here = new Point(x, y, z);
                blocks.put(here, Kind.IRON);
                if (here.equals(end)) return;
                x += Integer.compare(endX, x);
                y += Integer.compare(endY, y);
                z += Integer.compare(endZ, z);
            }
        }

        void xy(int x, int y, int z) {
            for (int s : List.of(-1, 1)) {
                line(-x, y * s, z, x, y * s, z);
                line(x * s, -y, z, x * s, y, z);
            }
        }

        void yz(int x, int y, int z) {
            for (int s : List.of(-1, 1)) {
                line(x, y * s, -z, x, y * s, z);
                line(x, -y, z * s, x, y, z * s);
            }
        }

        void xz(int x, int y, int z) {
            for (int s : List.of(-1, 1)) {
                line(-x, y, z * s, x, y, z * s);
                line(x * s, y, -z, x * s, y, z);
            }
        }

        void cage(int x, int y, int z) {
            for (int s : List.of(-1, 1)) {
                xz(x, y * s, z);
                for (int k : List.of(-z, z)) line(x * s, -y, k, x * s, y, k);
            }
        }
    }
}
