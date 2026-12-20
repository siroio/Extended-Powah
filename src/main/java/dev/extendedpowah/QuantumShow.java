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
            case COLLISION -> collision(tick, out);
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

    private static void collision(int tick, Emitter out) {
        if (tick < 72) {
            double t = tick / 72.0;
            double angle = TAU * (t + 3 * t * t);
            for (int i = 0; i < 4; i++) {
                for (int tail = 0; tail < 5; tail++) {
                    double phase = angle + i * PI / 2 - tail * (0.04 + 0.08 * t);
                    double x = cos(phase);
                    double z = sin(phase);
                    double r = min(10 / max(abs(x), abs(z)), 16 / (abs(x) + abs(z)));
                    out.emit(tail == 0 ? Light.GOLD : Light.CYAN, r * x, 4.65, r * z);
                    out.emit(tail == 0 ? Light.STAR : Light.MAGENTA, r * x, -4.65, -r * z);
                }
            }
        } else if (tick < 82) {
            double y = 4.65 * (82 - tick) / 10;
            for (int i = 0; i < 8; i++) {
                double r = i % 2 == 0 ? 9.25 : 10.25;
                double phase = i * PI / 4;
                polar(out, Light.CYAN, r, phase, y);
                polar(out, Light.MAGENTA, r, phase, -y);
                polar(out, Light.SPARK, r, phase, y);
            }
        } else if (tick < IMPACT) {
            double remaining = (IMPACT - tick) / 18.0;
            for (int i = 0; i < 4; i++) {
                for (int trail = 0; trail < 6; trail++) {
                    double r = min(9.3, 9.3 * remaining + 0.24 * trail);
                    double y = 0.7 + 0.8 * (1 - remaining);
                    polar(out, Light.CYAN, r, i * PI / 2, y);
                    polar(out, Light.MAGENTA, r, (i + 0.5) * PI / 2, -y);
                }
            }
        } else {
            int age = tick - IMPACT;
            if (age < 20) {
                wave(out, Light.GOLD, 0.5 + 0.8 * age, 1.5, age * 0.08, 32);
                wave(out, Light.CYAN, 0.5 + 0.65 * age, -1.5, -age * 0.08, 16);
            }
            for (int i = 0; i < 6; i++) {
                double angle = i * TAU / 6 + age * 0.34;
                double r = 0.2 + 1.5 * sin(age * PI / 44);
                polar(out, i % 2 == 0 ? Light.STAR : Light.VIOLET, r, angle, 0.7 + age * 0.31);
                polar(out, Light.MAGENTA, r, -angle, -0.7 - age * 0.15);
            }
            out.emit(Light.SPARK, 0, 1.5, 0);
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
