package dev.extendedpowah;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import static java.math.BigInteger.*;

final class Throughput {
    private record Band(BigInteger start, BigInteger units, BigInteger rate) {}
    private static final List<Band> BANDS = bands();

    private static List<Band> bands() {
        var starts = List.of(ZERO, valueOf(64), valueOf(256), valueOf(1024), valueOf(4096),
                TEN.pow(6), TEN.pow(9), TEN.pow(12), TEN.pow(15), TEN.pow(18), TEN.pow(21),
                TEN.pow(24), TEN.pow(27), TEN.pow(30));
        var rates = List.of(ONE, valueOf(64), valueOf(1024), valueOf(16384), TEN.pow(6),
                TEN.pow(16), TEN.pow(36), TEN.pow(62), TEN.pow(102), TEN.pow(144),
                TEN.pow(190), TEN.pow(242), TEN.pow(302), TEN.pow(390));
        var bands = new ArrayList<Band>();
        var units = ZERO;
        for (int i = 0; i < starts.size(); i++) {
            if (i > 0) units = units.add(starts.get(i).subtract(starts.get(i-1)).multiply(rates.get(i-1)));
            bands.add(new Band(starts.get(i), units, rates.get(i)));
        }
        return List.copyOf(bands);
    }

    static BigInteger cost(BigInteger base, BigInteger count) {
        int i = 0;
        while (i+1 < BANDS.size() && count.compareTo(BANDS.get(i+1).start) > 0) i++;
        var band = BANDS.get(i);
        return band.units.add(count.subtract(band.start).multiply(band.rate)).multiply(base);
    }

    static BigInteger affordable(BigInteger base, BigInteger energy) {
        var units = energy.max(ZERO).divide(base);
        int i = 0;
        while (i+1 < BANDS.size() && units.compareTo(BANDS.get(i+1).units) > 0) i++;
        var band = BANDS.get(i);
        return band.start.add(units.subtract(band.units).divide(band.rate));
    }
}
