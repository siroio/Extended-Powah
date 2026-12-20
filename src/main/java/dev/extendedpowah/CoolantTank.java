package dev.extendedpowah;

import java.math.BigInteger;

record CoolantTank(int tier, int ticks) {
    static final CoolantTank EMPTY = new CoolantTank(0, 0);
    static final int CAPACITY = 4000;
    private static final int TICKS_PER_MB = 20;

    static CoolantTank restore(long tier, long ticks) {
        if (tier <= 0 || tier > Technology.STAGES.size() || ticks <= 0 || ticks > CAPACITY * TICKS_PER_MB) return EMPTY;
        return new CoolantTank((int) tier, (int) ticks);
    }

    int amount() { return ticks / TICKS_PER_MB; }

    BigInteger factor() { return Technology.thermalFactor(tier); }

    CoolantTank fill(int incoming, int offered) {
        if (incoming < 1 || incoming > Technology.STAGES.size() || tier != 0 && tier != incoming) return this;
        int accepted = Math.min(offered, CAPACITY - Math.ceilDiv(ticks, TICKS_PER_MB));
        return accepted <= 0 ? this : new CoolantTank(incoming, ticks + accepted * TICKS_PER_MB);
    }

    CoolantTank drain(int requested) {
        int taken = Math.min(requested, amount());
        return taken <= 0 ? this : restore(tier, ticks - taken * TICKS_PER_MB);
    }

    CoolantTank advance() {
        return ticks <= 1 ? EMPTY : new CoolantTank(tier, ticks - 1);
    }
}
