package dev.extendedpowah;

final class SpectralFinish {
    static final int PERIOD = 32;
    private static final int ANIMATED_PIXEL_BUDGET = 65_536;
    private final int tier;
    private final int shadow;
    private final int tint;
    private final boolean item;
    private final boolean gate;
    private final boolean crystal;
    private final boolean panel;
    private final boolean casing;

    SpectralFinish(int tier, String texture) {
        this.tier = tier;
        tint = Integer.parseInt(Technology.STAGES.get(tier - 1).color(), 16);
        shadow = switch (tier) {
            case 1 -> 0x1035b8;
            case 2 -> 0x007572;
            case 3 -> 0x4221b8;
            case 4 -> 0xc73510;
            case 5 -> 0x940959;
            case 6 -> 0x005a76;
            case 7 -> 0x2416a0;
            case 8 -> 0x9e1030;
            case 9 -> 0x60238a;
            case 10 -> 0xc47516;
            default -> throw new IllegalArgumentException("tier " + tier);
        };
        item = texture.startsWith("item/");
        gate = texture.startsWith("item/ender_gate_");
        crystal = texture.startsWith("item/crystal_") || texture.endsWith("_crystal_block");
        panel = texture.equals("block/solar_panel_top");
        casing = texture.startsWith("block/energy_cell_") || texture.startsWith("block/ender_cell_")
                || texture.startsWith("block/energizing_orb") || texture.startsWith("model/tile/reactor_block_");
    }

    static int frames(int width, int height) {
        int count = PERIOD / 2;
        while (count > 1 && (long) width * height * count > ANIMATED_PIXEL_BUDGET) count /= 2;
        return count;
    }

    int shade(int argb, double u, double v, double time) {
        int alpha = argb & 0xff000000;
        if (alpha == 0) return argb;
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        int peak = Math.max(r, Math.max(g, b));
        int minimum = Math.min(r, Math.min(g, b));
        int middle = r + g + b - peak - minimum;
        int chroma = peak - minimum;
        double wave = wave(u - 0.5, v - 0.5, time);
        if (panel) {
            double cell = Math.max(0, (peak - 10) / 26.0);
            return alpha | blend(0x030916, tint, cell * (0.40 + 0.54 * wave));
        }
        if (!crystal && chroma < 16 && peak < 92) {
            double metal = Math.clamp((peak - 15) / 36.0, 0.0, 1.0);
            return alpha | blend(argb, tint, metal * (casing ? 0.27 + 0.43 * wave : 0.11 + 0.20 * wave));
        }
        double value = peak / 255.0;
        if (item || crystal) {
            value = (0.65 * peak + 0.26 * middle + 0.09 * minimum) / 255.0;
            if (tier == 2 || tier == 5) value *= 1.20;
            if (gate && g > r * 2 && g > b * 1.7) value *= 0.68;
        } else {
            value *= 1.18;
        }
        double energy = value + wave * (0.12 + 0.37 * value);
        int body = blend(0x050b1e, shadow, energy * 2.4);
        int light = blend(body, tint, (energy - 0.31) * 2.35);
        return alpha | blend(light, 0xf6ffff, (energy - 0.72) * 2.18);
    }

    private double wave(double x, double y, double time) {
        return switch (tier) {
            case 1 -> band(0.77 * x + 0.62 * y - time);
            case 2 -> Math.max(band(Math.abs(x) + 0.59 * y - time), 0.60 * band(Math.abs(x) - 0.59 * y + time));
            case 3 -> {
                double phase = 0.92 * x - 0.41 * y + time;
                yield Math.max(band(phase), 0.50 * band(phase - 0.22));
            }
            case 4 -> band(1.38 * Math.sqrt(x * x + y * y) - time);
            case 6 -> band(1.7 * y + 0.35 * Math.sin(6 * x) - time);
            case 7 -> Math.max(band(x + time), band(y - time) * 0.7);
            case 8 -> band(1.9 * (Math.abs(x) + Math.abs(y)) - time);
            case 9 -> band(2.45 * (x * x - y * y) + time);
            case 10 -> Math.max(band(x + y - time), band(x - y + time));
            default -> band(1.70 * Math.sqrt(x * x + y * y) + 0.28 * (x - y) + time);
        };
    }

    private static double band(double phase) {
        double distance = Math.abs(phase - Math.rint(phase));
        double t = Math.max(0.0, 1.0 - 4.7 * distance);
        return t * t * (3.0 - 2.0 * t);
    }

    private static int blend(int from, int to, double amount) {
        int fraction = Math.clamp((int) (amount * 256), 0, 256);
        int redBlue = (from & 0xff00ff) * (256 - fraction) + (to & 0xff00ff) * fraction;
        int green = (from & 0x00ff00) * (256 - fraction) + (to & 0x00ff00) * fraction;
        return ((redBlue >>> 8) & 0xff00ff) | ((green >>> 8) & 0x00ff00);
    }
}
