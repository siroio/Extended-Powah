package dev.extendedpowah;

import java.math.BigInteger;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static java.math.BigInteger.*;

final class BulkStock {
    static final BigInteger LIMIT = TEN.pow(40);
    static final Set<String> ALLOWED = supported();
    private final Map<String, BigInteger> stock = new TreeMap<>();

    private static Set<String> supported() {
        var ids = new HashSet<>(Strata.SAMPLES);
        ids.addAll(Beamline.materials());
        ids.addAll(Extraction.ITEMS);
        ids.addAll(Components.ITEMS.keySet());
        return Set.copyOf(ids);
    }

    Set<String> keys() { return Set.copyOf(stock.keySet()); }
    BigInteger count(String item) { return stock.getOrDefault(item, ZERO); }

    BigInteger process(String input, String output, int yield, BigInteger limit) {
        if (input.equals(output) || yield <= 0 || !ALLOWED.contains(output)) return ZERO;
        var space = LIMIT.subtract(count(output)).divide(valueOf(yield));
        var used = extract(input, limit.min(space), false);
        if (used.signum() > 0) insert(output, used.multiply(valueOf(yield)), false);
        return used;
    }

    BigInteger insert(String item, BigInteger request, boolean simulate) {
        if (!ALLOWED.contains(item) || request.signum() <= 0) return ZERO;
        var before = count(item);
        var added = LIMIT.subtract(before).min(request);
        if (!simulate) stock.put(item, before.add(added));
        return added;
    }

    BigInteger extract(String item, BigInteger request, boolean simulate) {
        if (request.signum() <= 0) return ZERO;
        var before = count(item);
        var taken = before.min(request);
        if (!simulate && taken.signum() > 0) {
            if (before.equals(taken)) stock.remove(item);
            else stock.put(item, before.subtract(taken));
        }
        return taken;
    }
}
