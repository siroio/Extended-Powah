package dev.extendedpowah;

import static java.lang.Math.*;

enum QuantumShow {
    COLLISION(144), CONDENSE(40), UPGRADE(30), HARVEST(14), TRANSIT(40), PULSE(24);

    enum Light { CYAN, MAGENTA, GOLD, VIOLET, STAR, SPARK }

    interface Emitter {
        void emit(Light light, double x, double y, double z);
    }

    static final int IMPACT = 100;
    final int duration;

    QuantumShow(int duration) {
        this.duration = duration;
    }

    void draw(int tick, Emitter out) {
        if (tick < 0 || tick >= duration) return;
        double t = (double) tick / duration;
        switch (this) {
            case COLLISION -> {}
            case CONDENSE -> orbit(t, out);
            case UPGRADE -> {
                for (int i = 0; i < 3; i++) {
                    double phase = t * 2 * TAU + i * TAU / 3;
                    double height = 0.6 + 2.5 * t;
                    polar(out, Light.GOLD, 1 - t, phase, height);
                    polar(out, Light.CYAN, 1 - t, phase - 0.25, height - 0.12);
                    if (tick % 3 == 0) polar(out, Light.STAR, 1 - t, phase, height);
                }
            }
            case HARVEST -> {
                polar(out, Light.GOLD, (1 - t) * 0.85, 5 * t, 0.62 + 3 * (1 - t));
                polar(out, Light.CYAN, (1 - t) * 0.85, PI + 5 * t, 0.62 + 3 * (1 - t));
                if (tick == duration - 1) wave(out, Light.SPARK, 0.7, 0.64, 0, 6);
            }
            case TRANSIT -> {
                double radius = 1.25 + sin(PI * t);
                for (int i = 0; i < 8; i++) {
                    double phase = i * TAU / 8 + t * TAU;
                    polar(out, Light.VIOLET, radius, phase, 3 * t);
                    polar(out, Light.CYAN, radius, -phase, 3 * (1 - t));
                    if (tick % 5 == 0) polar(out, Light.STAR, radius, phase, 0.1);
                }
            }
            case PULSE -> {
                wave(out, Light.GOLD, 17 - 15 * t, 14 * (1 - t), tick * 0.1, 24);
                wave(out, Light.CYAN, 16 - 15 * t, 15 * (1 - t), tick * 0.1, 12);
            }
        }
    }

    private static void orbit(double t, Emitter out) {
        double r = 1.65 * (1 - t);
        for (int i = 0; i < 3; i++) {
            for (int tail = 0; tail < 4; tail++) {
                double phase = 3 * TAU * t - tail * 0.13;
                double angle = i * TAU / 3;
                out.emit(tail == 0 ? Light.STAR : i == 0 ? Light.GOLD : Light.CYAN,
                        r * cos(phase) * cos(angle), 1.5 + r * sin(phase) * 0.5, r * cos(phase) * sin(angle));
            }
        }
    }

    private static void wave(Emitter out, Light light, double radius, double y, double phase, int count) {
        for (int i = 0; i < count; i++) polar(out, light, radius, phase + i * TAU / count, y);
    }

    private static void polar(Emitter out, Light light, double radius, double angle, double y) {
        out.emit(light, radius * cos(angle), y, radius * sin(angle));
    }
}
