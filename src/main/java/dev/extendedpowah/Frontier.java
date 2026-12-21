package dev.extendedpowah;

import dev.extendedpowah.Beamline.Process;
import dev.extendedpowah.Beamline.Station;

import java.util.List;

enum Frontier {
    HALOSCOPE(Station.HALOSCOPE, 6, 80, 16, 24,
            new Run(Process.AXIAL, 5, 3),
            new Run(Process.ECHO, 8, 7),
            new Run(Process.AXION, 15, 5)),
    TPC(Station.TPC, 7, 64, 32, 64,
            new Run(Process.RECOIL, 6, 0),
            new Run(Process.VETO, -2, -14),
            new Run(Process.NEUTRALINO, 9, 17)),
    COLLIDER(Station.COLLIDER, 8, 72, 64, 72,
            new Run(Process.INJECTION, 66, 8),
            new Run(Process.COUNTER, -115, -13),
            new Run(Process.GRAVITINO, 2, 1)),
    INFLATOR(Station.INFLATOR, 9, 80, 48, 80,
            new Run(Process.BUBBLE, 32, 15),
            new Run(Process.INFLATION, 127, 22),
            new Run(Process.INFLATON, 64, 27)),
    OBSERVATORY(Station.OBSERVATORY, 10, 96, 80, 96,
            new Run(Process.CLOCK, 13, 175),
            new Run(Process.ROD, 0, 289),
            new Run(Process.PLANCK, 4, 428),
            new Run(Process.GENESIS, 1, 564));

    record Reading(int a, int b) {}
    record Run(Process recipe, Reading target) {
        Run(Process recipe, int a, int b) { this(recipe, new Reading(a, b)); }
    }

    final Station station;
    final int tier;
    final int light;
    final int x, y, z;
    final List<Run> runs;
    final Megastructure frame;

    Frontier(Station station, int tier, int x, int y, int z, Run... runs) {
        this.station = station;
        this.tier = tier;
        light = Integer.parseInt(Technology.STAGES.get(tier - 1).color(), 16);
        this.x = x;
        this.y = y;
        this.z = z;
        this.runs = List.of(runs);
        frame = Megastructure.build(station, x, y, z);
    }

    static Frontier of(Station station) {
        if (station == null) return null;
        return switch (station) {
            case HALOSCOPE -> HALOSCOPE;
            case TPC -> TPC;
            case COLLIDER -> COLLIDER;
            case INFLATOR -> INFLATOR;
            case OBSERVATORY -> OBSERVATORY;
            default -> null;
        };
    }

    Reading measure(int n, int e, int s, int w) {
        return switch (this) {
            case HALOSCOPE -> new Reading((n - s) & 15, (e - w) & 15);
            case TPC -> new Reading(n + e - s - w, n + w - s - e);
            case COLLIDER -> new Reading(n * s - e * w, n + s - e - w);
            case INFLATOR -> new Reading(n + 2 * e + 4 * s + 8 * w, n + e + s + w);
            case OBSERVATORY -> new Reading((n * e + s * w) % 17, n * n + e * e + s * s + w * w);
        };
    }

    Process resolve(int n, int e, int s, int w) {
        var reading = measure(n, e, s, w);
        for (var run : runs) if (run.target.equals(reading)) return run.recipe;
        return null;
    }

    Run run(Process recipe) {
        for (var run : runs) if (run.recipe == recipe) return run;
        throw new IllegalArgumentException(recipe.name());
    }

    String previous() { return Technology.STAGES.get(tier - 2).id(); }
}
