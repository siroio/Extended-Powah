package dev.extendedpowah;

final class FieldOptics {
    static boolean enabled(String setting, boolean externalRenderer) {
        return switch (setting) {
            case "off" -> false;
            case "on" -> true;
            default -> !externalRenderer;
        };
    }

    static double turns(double clock, double period, double age, double duration) {
        double t = Math.clamp(age / duration, 0, 1);
        return clock / period + t*t*(3 - 2*t);
    }

    static double envelope(double age, double duration) {
        if (age <= 0 || age >= duration) return 0;
        double progress = age / duration;
        double weight = progress < .57 ? progress / .57 : (1 - progress) / .43;
        return weight*weight*(3 - 2*weight);
    }
}
