package dev.extendedpowah;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

enum Degeneracy {
    AXION(Frontier.HALOSCOPE, 2, Beamline.Process.NEUTRALINO),
    NEUTRALINO(Frontier.TPC, 11, Beamline.Process.GRAVITINO),
    GRAVITINO(Frontier.COLLIDER, 3, Beamline.Process.INFLATON),
    INFLATON(Frontier.INFLATOR, 10, Beamline.Process.PLANCK),
    PLANCK(Frontier.OBSERVATORY, 7, Beamline.Process.GENESIS);

    enum Kind { BANK, CORE, SENSOR, COIL }
    record Part(int x, int y, int z, Kind kind) {}

    static final int PERIOD = 60;
    static final int SENSOR_X = 18;
    static final int SENSOR_Y = 6;
    static final List<Part> FRAME = frame();

    final int tier;
    final int west;
    final int east;
    final String trace;
    final List<Beamline.Part> fuel;
    final Flux ignition;
    final Flux output;
    final int ignitionFE, ignitionQ, outputFE, outputQ;

    Degeneracy(Frontier line, int west, Beamline.Process target) {
        tier = line.tier;
        this.west = west;
        east = 15 - west;
        trace = line.runs.get(2).recipe().outputs.get(1).id();
        fuel = List.of(new Beamline.Part("neutron_lamella"), new Beamline.Part("quark_plasma"), new Beamline.Part(trace));
        ignition = line.runs.getFirst().recipe().cost;
        output = target.cost.times(BigInteger.TEN);
        ignitionFE = ignition.energy().toString().length() - 1;
        ignitionQ = ignition.particles().toString().length() - 1;
        outputFE = output.energy().toString().length() - 1;
        outputQ = output.particles().toString().length() - 1;
    }

    boolean synchronizedAt(int left, int right) { return west == left && east == right; }

    private static List<Part> frame() {
        var parts = new ArrayList<Part>();
        for (int side : List.of(-1, 1)) {
            parts.add(new Part(side * 24, 0, 0, Kind.BANK));
            parts.add(new Part(side * SENSOR_X, 0, 0, Kind.CORE));
            parts.add(new Part(side * SENSOR_X, SENSOR_Y, 0, Kind.SENSOR));
            for (int sign : List.of(-1, 1)) {
                parts.add(new Part(side * 12, sign * 12, 0, Kind.COIL));
                parts.add(new Part(side * 12, 0, sign * 12, Kind.COIL));
                for (int z : List.of(-8, 8))
                    parts.add(new Part(side * 12, sign * 8, z, Kind.COIL));
            }
        }
        return List.copyOf(parts);
    }
}
