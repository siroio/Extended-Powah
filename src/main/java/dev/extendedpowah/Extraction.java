package dev.extendedpowah;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

import static java.math.BigInteger.TEN;

final class Extraction {
    static final int BAND_LEVEL = 2;
    static final int FOCUS_LEVEL = 5;
    static final List<String> BANDS = List.of("all", "ores", "building", "organic", "crystals");
    record Rank(int energy, int roll, int factor, int lanes, String feed, int order) {}
    record Sample(String item, int band, int min) {}
    record Mineral(String result, List<String> inputs, String dust) {
        String product(boolean powder) { return powder && dust != null ? dust : result; }
    }
    record Route(String input, Mineral mineral) {}
    private record Table(List<Rank> ranks, List<Sample> pool, List<Mineral> ores) {}
    private static final Table DATA = load();
    static final List<Rank> RANKS = List.copyOf(DATA.ranks);
    static final int MAX = RANKS.size() - 1;
    static final List<Sample> POOL = List.copyOf(DATA.pool);
    static final List<Mineral> MINERALS = List.copyOf(DATA.ores);
    static final List<Route> ROUTES = MINERALS.stream().flatMap(m -> m.inputs.stream().map(id -> new Route(id, m))).toList();
    static final List<String> ITEMS = items();
    private static final List<Flux> POWER = RANKS.stream().map(rank -> new Flux(TEN.pow(rank.energy), TEN.pow(rank.energy - 8))).toList();
    private static final List<BigInteger> PACKETS = RANKS.stream().map(rank -> TEN.pow(rank.roll)).toList();
    private static final List<BigInteger> FACTORS = RANKS.stream().map(rank -> TEN.pow(rank.factor)).toList();

    private static Table load() {
        var gson = new Gson();
        try (var base = Extraction.class.getResourceAsStream("/extendedpowah-extraction.json");
             var extra = Extraction.class.getResourceAsStream("/extendedpowah-extraction-mekanism.json")) {
            var data = gson.fromJson(new InputStreamReader(base, StandardCharsets.UTF_8), Table.class);
            if (extra != null) {
                var added = gson.fromJson(new InputStreamReader(extra, StandardCharsets.UTF_8), Table.class);
                data.pool.addAll(added.pool);
                data.ores.addAll(added.ores);
            }
            if (data.pool.size() > Long.SIZE) throw new IllegalStateException("Extraction pool exceeds 64 entries");
            return data;
        } catch (IOException error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    private static List<String> items() {
        var ids = new java.util.LinkedHashSet<String>();
        for (var sample : POOL) ids.add(sample.item);
        for (var mineral : MINERALS) {
            ids.addAll(mineral.inputs);
            ids.add(mineral.result);
            if (mineral.dust != null) ids.add(mineral.dust);
        }
        return List.copyOf(ids);
    }

    static Flux power(int level) { return POWER.get(level); }
    static BigInteger amount(int level, boolean amplifier, boolean cosmos) {
        var base = (amplifier ? FACTORS : PACKETS).get(level);
        return cosmos ? base.shiftLeft(4) : base;
    }

    static String crystal(int level) { return "extendedpowah:crystal_" + Technology.STAGES.get(level - 1).id(); }

    static boolean supports(String item, int level, boolean amplifier) {
        if (amplifier) return ROUTES.stream().anyMatch(r -> r.input.equals(item));
        return level >= FOCUS_LEVEL && POOL.stream().anyMatch(s -> s.item.equals(item) && s.min <= level);
    }

    static long available(BulkStock stock, int level, int band, BigInteger amount) {
        long possible = 0;
        var limit = BulkStock.LIMIT.subtract(amount);
        for (int i = 0; i < POOL.size(); i++) {
            var sample = POOL.get(i);
            if (sample.min <= level && (band == 0 || sample.band == band) && stock.count(sample.item).compareTo(limit) <= 0)
                possible |= 1L << i;
        }
        return possible;
    }

    record Draw(long used, List<String> products) {}

    static Draw draw(long possible, long used, int lanes, String priority, IntUnaryOperator random) {
        var products = new ArrayList<String>(lanes);
        if (!priority.isEmpty()) {
            for (int i = 0; i < POOL.size(); i++) {
                if ((possible & (1L << i)) == 0 || !POOL.get(i).item.equals(priority)) continue;
                products.add(priority);
                possible &= ~(1L << i);
                break;
            }
        }
        long drawn = 0;
        while (products.size() < lanes && (possible & ~drawn) != 0) {
            long candidates = possible & ~used & ~drawn;
            if (candidates == 0) {
                used = 0;
                candidates = possible & ~drawn;
            }
            int ordinal = random.applyAsInt(Long.bitCount(candidates));
            while (ordinal-- > 0) candidates &= candidates - 1;
            int index = Long.numberOfTrailingZeros(candidates);
            used |= 1L << index;
            drawn |= 1L << index;
            products.add(POOL.get(index).item);
        }
        return new Draw(used, List.copyOf(products));
    }

    record Conversion(int index, String input, String output) {}

    static Conversion select(BulkStock stock, int cursor, String focus, boolean powder, BigInteger amount) {
        for (int n = 0; n < ROUTES.size(); n++) {
            int index = (cursor+n) % ROUTES.size();
            var route = ROUTES.get(index);
            if (!focus.isEmpty() && !focus.equals(route.input) || stock.count(route.input).signum() == 0) continue;
            String output = route.mineral.product(powder);
            if (stock.insert(output, amount, true).equals(amount)) return new Conversion(index, route.input, output);
        }
        return null;
    }

    static boolean hasOre(BulkStock stock, String focus) {
        for (var route : ROUTES)
            if ((focus.isEmpty() || focus.equals(route.input)) && stock.count(route.input).signum() > 0) return true;
        return false;
    }
}
