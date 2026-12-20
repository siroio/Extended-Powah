package dev.extendedpowah;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Collectors;

import static java.math.BigInteger.TEN;

final class Technology {
    enum Medium { POWER, QUARKS, ITEM, FLUID }
    record Stage(String id, String color, String finish, String material, int exponent, int power, int thermalExponent, int powahCoolant) {
        BigInteger limit(BigInteger amount) {
            return this == STAGES.getLast() ? amount : amount.min(TEN.pow(power + 12));
        }
        BigInteger rate() { return TEN.pow(power); }
    }
    record CraftingMaterial(String item, int count) {}
    record Family(String id, String start, String kind, CraftingMaterial crafting, List<String> materials, String component) {
        boolean bulkFluid() { return kind.equals("bulk_fluid"); }
    }
    private record Catalog(List<Stage> stages, List<Family> families) {}
    private static final Catalog CATALOG = load();
    static final List<Stage> STAGES = List.copyOf(CATALOG.stages());
    private static final List<BigInteger> THERMAL_FACTORS = STAGES.stream().map(s -> TEN.pow(s.thermalExponent())).toList();
    static final List<Spec> ALL = CATALOG.families().stream().flatMap(f ->
            IntStream.rangeClosed(f.bulkFluid() ? STAGES.size() : 1, STAGES.size()).mapToObj(t -> new Spec(f, t))).toList();
    static final List<Spec> ASSEMBLY = ALL.stream().filter(spec -> spec.line().crafting() == null).toList();
    private static final Map<String, Spec> BY_ID = ALL.stream().collect(Collectors.toUnmodifiableMap(Spec::id, Function.identity()));
    private static final Map<String, Spec> BY_INPUT = ASSEMBLY.stream().collect(Collectors.toUnmodifiableMap(Spec::input, Function.identity()));

    private static Catalog load() {
        try (var input = new InputStreamReader(Technology.class.getResourceAsStream("/extendedpowah-progression.json"), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(input, Catalog.class);
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    static BigInteger thermalFactor(int tier) { return THERMAL_FACTORS.get(tier - 1); }
    static int fluidBatch(int tier) {
        return tier == STAGES.size() ? Integer.MAX_VALUE : 1000 << (4 * (tier - 1));
    }
    static Spec byId(String id) { return BY_ID.get(id); }
    static Spec upgrade(String input) { return BY_INPUT.get(input); }

    record Spec(Family line, int tier) {
        boolean manufactured() { return line.materials() != null && (!kind().equals("factory") || tier > 1); }
        String family() { return line.id(); }
        String kind() { return line.kind(); }
        Stage stage() { return STAGES.get(tier - 1); }
        String id() { return line.bulkFluid() ? family() : family() + "_" + stage().id(); }
        String input() {
            return tier == 1 || line.bulkFluid() ? line.start() : "extendedpowah:" + family() + "_" + STAGES.get(tier - 2).id();
        }
        String catalyst() {
            if (line.crafting() != null) return line.crafting().item();
            if (line.bulkFluid()) return "extendedpowah:fluid_pipe_graviton";
            return switch (family()) {
                case "crystal" -> stage().material();
                case "plasma_source" -> "extendedpowah:crystal_block_" + stage().id();
                case "capacitor", "coolant_bucket" -> "extendedpowah:crystal_" + stage().id();
                default -> "extendedpowah:capacitor_" + stage().id();
            };
        }
        int catalystCount() {
            if (line.crafting() != null) return line.crafting().count();
            if (line.bulkFluid()) return 8;
            return switch (family()) {
                case "plasma_source", "coolant_bucket" -> 4;
                case "crystal" -> tier == 5 ? 8 : 1;
                default -> 1;
            };
        }
        int count() { return kind().equals("pipe") ? 8 : family().equals("magnetic_coil") ? 4 : 1; }
        int inputCount() { return tier == 1 ? 1 : count(); }
        Flux cost() {
            if (line.crafting() != null) return Flux.EMPTY;
            return new Flux(TEN.pow(stage().exponent()), TEN.pow(stage().exponent() - 4));
        }
        boolean carries(Medium medium) {
            return switch (family()) {
                case "universal_pipe" -> true;
                case "phase_pipe" -> medium == Medium.POWER || medium == Medium.QUARKS;
                case "energy_cable" -> medium == Medium.POWER;
                case "quark_pipe" -> medium == Medium.QUARKS;
                case "item_pipe" -> medium == Medium.ITEM;
                case "fluid_pipe" -> medium == Medium.FLUID;
                default -> false;
            };
        }
        int batch(Medium medium) {
            if (tier == STAGES.size()) return Integer.MAX_VALUE;
            return switch (medium) {
                case ITEM -> 16 << (3 * (tier - 1));
                case FLUID -> fluidBatch(tier);
                default -> Math.min(Integer.MAX_VALUE, 1 << (10 + 5 * tier));
            };
        }
    }
}
