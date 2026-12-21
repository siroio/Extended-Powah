package dev.extendedpowah;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.math.BigInteger.*;

final class Fabrication {
    static final int MAX_TUNING = 18;
    record Part(String item, BigInteger amount) {}
    interface Source {
        long extract(String item, long requested);
    }

    private final Technology.Spec spec;
    private final List<Part> parts;
    private final Map<String, BigInteger> stock = new HashMap<>();
    private final long duration;
    private final BigInteger total;
    private BigInteger missing;
    private long work;

    Fabrication(Technology.Spec spec) {
        if (!spec.manufactured()) throw new IllegalArgumentException(spec.id());
        this.spec = spec;
        var inputs = new ArrayList<>(spec.line().materials());
        inputs.add(spec.stage().material());
        inputs.add(spec.line().component());
        int exponent = 10 + spec.tier() * 2;
        var unit = TEN.pow(exponent);
        var bill = new ArrayList<Part>();
        for (int i = 0; i < inputs.size(); i++) {
            int weight = Math.max(1, 16 >> i);
            bill.add(new Part(inputs.get(i), unit.multiply(valueOf(weight))));
        }
        parts = List.copyOf(bill);
        total = parts.stream().map(Part::amount).reduce(ZERO, BigInteger::add);
        missing = total;
        duration = 1200L << (3 * (spec.tier() - 1));
    }

    Technology.Spec spec() { return spec; }
    List<Part> parts() { return parts; }
    int minimumCoil() { return spec.minimumCoil(); }
    boolean ready() { return work == duration; }
    long work() { return work; }
    BigInteger missing() { return missing; }
    BigInteger stored(String item) { return stock.getOrDefault(item, ZERO); }
    boolean withdraw(Source source) {
        if (missing.signum() == 0) return false;
        var before = missing;
        for (var part : parts) {
            var outstanding = part.amount().subtract(stored(part.item()));
            if (outstanding.signum() == 0) continue;
            long request = outstanding.min(valueOf(Long.MAX_VALUE)).longValueExact();
            long received = source.extract(part.item(), request);
            if (received > 0) accept(part.item(), valueOf(received));
        }
        return !before.equals(missing);
    }

    static Flux tuningCost(int level) {
        return new Flux(TEN.pow(18 + 3 * level), TEN.pow(14 + 3 * level));
    }

    static long speed(int coil, int tuning) {
        return 1L << (2 * coil + tuning);
    }

    long ticksLeft(int coil, int tuning) {
        return Math.ceilDiv(duration - work, speed(coil, tuning));
    }

    int percent() {
        return total.subtract(missing).multiply(valueOf(50)).divide(total).intValue() + (int) (work * 50 / duration);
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
        if (missing.signum() == 0) work = Math.clamp(saved, 0, duration);
    }

    void restoreProduct() {
        work = duration;
        stock.clear();
        missing = ZERO;
    }

    boolean legacyFinished(long saved) { return saved == duration; }

    boolean advance(int coil, int tuning) {
        if (ready() || coil < minimumCoil() || missing.signum() > 0) return false;
        work = Math.min(duration, work + speed(coil, tuning));
        if (ready()) stock.clear();
        return true;
    }
}
