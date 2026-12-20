package dev.extendedpowah;

final class PhotonCycle {
    static final int PERIOD = 600;

    static boolean strikes(long tick) {
        return tick % PERIOD == 0;
    }

    static int warning(long tick) {
        int remaining = PERIOD - (int) (tick % PERIOD);
        return remaining <= 100 && remaining % 20 == 0 ? remaining / 20 : 0;
    }

    static boolean exposed(long tick, long graceEnd, boolean openSky) {
        return strikes(tick) && tick >= graceEnd && openSky;
    }
}
