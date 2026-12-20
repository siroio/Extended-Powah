package dev.extendedpowah;

import java.math.BigInteger;

import static java.math.BigInteger.*;

record Flux(BigInteger energy, BigInteger particles) {
    static final Flux EMPTY = new Flux(ZERO, ZERO);
    static final Flux NORMAL = new Flux(valueOf(60_000_000), valueOf(6_000));
    static final Flux OVERDRIVE = NORMAL.times(valueOf(4));
    static final Flux KEI = new Flux(TEN.pow(20), TEN.pow(16));
    static final Flux GAI = new Flux(TEN.pow(24), TEN.pow(20));
    static final Flux HIGGS = new Flux(TEN.pow(36), TEN.pow(32));
    static final Flux POLARIZATION = new Flux(TEN.pow(72), TEN.pow(68));

    Flux {
        if (energy.signum() < 0 || particles.signum() < 0) throw new IllegalArgumentException("Negative balance");
    }

    Flux plus(Flux other) {
        return new Flux(energy.add(other.energy), particles.add(other.particles));
    }

    Flux times(BigInteger multiplier) {
        return new Flux(energy.multiply(multiplier), particles.multiply(multiplier));
    }

    boolean covers(Flux cost) {
        return energy.compareTo(cost.energy) >= 0 && particles.compareTo(cost.particles) >= 0;
    }

    Flux minus(Flux cost) {
        return new Flux(energy.subtract(cost.energy), particles.subtract(cost.particles));
    }
}
