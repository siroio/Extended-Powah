package dev.extendedpowah;

import java.math.BigInteger;
import java.util.function.IntUnaryOperator;

import static java.math.BigInteger.*;

final class PowerGrid {
    static final int TANK_SIZE = 64;
    private static final BigInteger FE_LIMIT = valueOf(Integer.MAX_VALUE);
    static final BigInteger HIGGS_BOOST = TEN.pow(12);
    private Flux stored;
    private BigInteger multiplier;
    BigInteger produced = ZERO, consumed = ZERO;
    private int coolant;

    PowerGrid() {
        this(Flux.EMPTY, ONE, 0);
    }

    PowerGrid(Flux stored, BigInteger multiplier, int coolant) {
        this.stored = stored;
        this.multiplier = multiplier.max(ONE);
        this.coolant = Math.clamp(coolant, 0, TANK_SIZE);
    }

    Flux stored() { return stored; }
    BigInteger multiplier() { return multiplier; }
    int coolant() { return coolant; }

    void setEnergy(BigInteger energy) {
        stored = new Flux(energy, stored.particles());
    }

    void credit(Flux incoming) {
        stored = stored.plus(incoming);
        produced = produced.add(incoming.energy());
    }

    Flux transfer(PowerGrid destination, Flux request) {
        if (destination == this) return Flux.EMPTY;
        var moved = new Flux(stored.energy().min(request.energy()), stored.particles().min(request.particles()));
        stored = stored.minus(moved);
        destination.stored = destination.stored.plus(moved);
        return moved;
    }

    boolean cool() {
        if (coolant == 0) return false;
        coolant--;
        return true;
    }

    boolean refill(int amount) {
        if (amount <= 0 || amount > TANK_SIZE - coolant) return false;
        coolant += amount;
        return true;
    }

    boolean harvest(PowerGrid press, boolean overdrive, boolean selfCooled) {
        return harvest(press, overdrive, selfCooled, false);
    }

    boolean harvest(PowerGrid press, boolean overdrive, boolean selfCooled, boolean higgs) {
        return harvest(press, overdrive, selfCooled, higgs, ONE);
    }

    boolean harvest(PowerGrid press, boolean overdrive, boolean selfCooled, boolean higgs, BigInteger boost) {
        int cost = selfCooled ? 0 : (overdrive ? 4 : 1);
        if (coolant < cost) return false;
        coolant -= cost;
        var pulse = (overdrive ? Flux.OVERDRIVE : Flux.NORMAL).times(boost);
        press.credit(pulse.times(higgs ? multiplier.multiply(HIGGS_BOOST) : multiplier));
        return true;
    }

    Flux upgradeCost() {
        return Flux.OVERDRIVE.times(multiplier);
    }

    boolean upgrade(PowerGrid press) {
        if (!press.spend(upgradeCost())) return false;
        multiplier = multiplier.multiply(TEN);
        return true;
    }

    boolean spend(Flux cost) {
        if (!stored.covers(cost)) return false;
        consumed = consumed.add(cost.energy());
        stored = stored.minus(cost);
        return true;
    }

    int export(IntUnaryOperator receiver) {
        int offer = stored.energy().min(FE_LIMIT).intValueExact();
        if (offer == 0) return 0;
        int accepted = Math.clamp(receiver.applyAsInt(offer), 0, offer);
        if (accepted > 0) stored = stored.minus(new Flux(valueOf(accepted), ZERO));
        return accepted;
    }

    static BigInteger readAmount(byte[] bytes) {
        return bytes.length == 0 ? ZERO : new BigInteger(bytes).max(ZERO);
    }

    static String compact(BigInteger amount) {
        String digits = amount.toString();
        if (digits.length() <= 8) return digits;
        return digits.charAt(0) + "." + digits.substring(1, 3) + "e" + (digits.length() - 1);
    }
}
