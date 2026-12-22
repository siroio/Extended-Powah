package dev.extendedpowah;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

final class Industry {
    record Product(String id) {}
    record Recipe(String machine, String input, String output, int count) {}
    private record Catalog(List<Product> products, List<Recipe> recipes) {}

    private static final Catalog DATA = load();
    static final List<Product> PRODUCTS = List.copyOf(DATA.products());
    static final List<Recipe> RECIPES = java.util.stream.Stream.concat(DATA.recipes().stream(),
            Components.PARTS.stream().filter(Components.Part::processed)
                    .map(p -> new Recipe(p.station(),p.inputs().getFirst(),p.item(),p.count()))).toList();
    private static final Map<String, Map<String, Recipe>> BY_MACHINE = RECIPES.stream().collect(
            Collectors.groupingBy(Recipe::machine, Collectors.toUnmodifiableMap(Recipe::input, Function.identity())));
    private static final List<BigInteger> CAPACITY = java.util.stream.IntStream.range(0, Technology.STAGES.size())
            .mapToObj(index -> BigInteger.TEN.pow(6 + index * 3)).toList();

    private static Catalog load() {
        try (var reader = new InputStreamReader(Industry.class.getResourceAsStream("/extendedpowah-industry.json"),
                StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, Catalog.class);
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    static boolean isProduct(String id) { return PRODUCTS.stream().anyMatch(p -> p.id().equals(id)); }
    static Recipe recipe(String machine, String item) { return BY_MACHINE.get(machine).get(item); }
    static long limit(Technology.Spec spec) {
        return capacity(spec).min(BigInteger.valueOf(Long.MAX_VALUE)).longValueExact();
    }

    static BigInteger capacity(Technology.Spec spec) {
        return spec.workshop() == null ? CAPACITY.get(spec.tier() - 1) : BigInteger.valueOf(spec.workshop().limit());
    }

    static BigInteger fee(String machine) {
        return BigInteger.valueOf(switch (machine) {
            case "electric_smelter" -> 2000;
            case "impact_crusher" -> 4000;
            case "rolling_mill" -> 8000;
            case "centrifuge" -> 16000;
            case "laser_etcher" -> 32000;
            default -> throw new IllegalArgumentException(machine);
        });
    }

    static long batches(Technology.Spec spec, BigInteger energy, int yield, long stock, long space) {
        return batches(spec, energy, yield, stock, space, false);
    }

    static long batches(Technology.Spec spec, BigInteger energy, int yield, long stock, long space, boolean resonant) {
        long limit = Math.min(resonant ? Long.MAX_VALUE : limit(spec), Math.min(stock, space / yield));
        return Throughput.affordable(fee(spec.family()), energy).min(BigInteger.valueOf(limit)).longValueExact();
    }
}
