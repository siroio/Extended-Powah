package dev.extendedpowah;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.math.BigInteger.*;

final class Fabrication {
    static final int MAX_TUNING = 13;
    record Part(String item, BigInteger amount, int seed) {}

    private final Technology.Spec spec;
    private final List<Part> parts;
    private final Map<String, BigInteger> stock = new HashMap<>();
    private final int duration;
    private final BigInteger total;
    private final Flux perItem;
    private BigInteger missing;
    private int work;

    Fabrication(Technology.Spec spec) {
        if (!spec.manufactured()) throw new IllegalArgumentException(spec.id());
        this.spec = spec;
        var inputs = new ArrayList<>(spec.line().materials());
        inputs.add(spec.stage().material());
        int exponent = 10 + spec.tier() * 2;
        var unit = TEN.pow(exponent);
        var bill = new ArrayList<Part>();
        for (int i = 0; i < inputs.size(); i++) {
            int weight = 16 >> i;
            bill.add(new Part(inputs.get(i), unit.multiply(valueOf(weight)), weight << (spec.tier() - 1)));
        }
        parts = List.copyOf(bill);
        total = parts.stream().map(Part::amount).reduce(ZERO, BigInteger::add);
        missing = total;
        duration = 1200 << (3 * (spec.tier() - 1));
        int energy = spec.stage().exponent() - exponent - 1;
        perItem = new Flux(TEN.pow(energy), TEN.pow(energy - 4));
    }

    Technology.Spec spec() { return spec; }
    List<Part> parts() { return parts; }
    int minimumCoil() { return spec.tier() - 1; }
    boolean ready() { return work == duration; }
    int work() { return work; }
    BigInteger missing() { return missing; }
    BigInteger stored(String item) { return stock.getOrDefault(item, ZERO); }
    Flux replicationCost() { return perItem.times(missing); }
    boolean powered(PowerGrid grid) { return missing.signum() == 0 || grid.stored().covers(perItem); }
    boolean seeded() { return parts.stream().allMatch(p -> stored(p.item()).compareTo(valueOf(p.seed())) >= 0); }

    static Flux tuningCost(int level) {
        return new Flux(TEN.pow(18 + 3 * level), TEN.pow(14 + 3 * level));
    }

    static int speed(int coil, int tuning) {
        return 1 << (2 * coil + tuning);
    }

    private BigInteger batch(int speed) {
        return total.multiply(valueOf(speed)).add(valueOf(duration - 1)).divide(valueOf(duration));
    }

    int ticksLeft(int coil, int tuning) {
        int speed = speed(coil, tuning);
        var batch = batch(speed);
        int replication = missing.add(batch).subtract(ONE).divide(batch).intValueExact();
        return replication + Math.ceilDiv(duration - work, speed);
    }

    int percent() {
        return total.subtract(missing).multiply(valueOf(50)).divide(total).intValue() + work * 50 / duration;
    }

    BigInteger accept(String item, BigInteger offered) {
        if (ready() || offered.signum() <= 0) return ZERO;
        for (var part : parts) {
            if (!part.item().equals(item)) continue;
            var accepted = offered.min(part.amount().subtract(stored(item)));
            if (accepted.signum() > 0) {
                stock.merge(item, accepted, BigInteger::add);
                missing = missing.subtract(accepted);
            }
            return accepted;
        }
        return ZERO;
    }

    void restoreWork(long saved) {
        if (saved >= duration) {
            work = duration;
            stock.clear();
            missing = ZERO;
        } else if (missing.signum() == 0) {
            work = Math.clamp(saved, 0, duration);
        }
    }

    boolean advance(PowerGrid grid, int coil, int tuning) {
        if (ready() || coil < minimumCoil()) return false;
        int speed = speed(coil, tuning);
        if (missing.signum() > 0) {
            if (!seeded()) return false;
            var available = grid.stored();
            var count = batch(speed).min(missing)
                    .min(available.energy().divide(perItem.energy()))
                    .min(available.particles().divide(perItem.particles()));
            if (count.signum() == 0 || !grid.spend(perItem.times(count))) return false;
            for (var part : parts) {
                count = count.subtract(accept(part.item(), count));
                if (count.signum() == 0) break;
            }
        } else {
            work = Math.min(duration, work + speed);
            if (ready()) stock.clear();
        }
        return true;
    }
}
