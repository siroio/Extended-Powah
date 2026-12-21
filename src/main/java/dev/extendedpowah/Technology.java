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
import java.util.stream.Stream;

import static java.math.BigInteger.TEN;

final class Technology {
    static final int GRAVITON = 5;
    enum Medium { POWER, QUARKS, ITEM, FLUID }
    record Stage(String id, String color, String finish, String material, int exponent, int power, int thermalExponent, int powahCoolant, String seed) {
        BigInteger limit(BigInteger amount) {
            return power >= STAGES.get(GRAVITON - 1).power() ? amount : amount.min(TEN.pow(power + 12));
        }
        BigInteger rate() { return TEN.pow(power); }
    }
    record CraftingMaterial(String item, int count) {}
    record Family(String id, String start, String kind, CraftingMaterial crafting, List<String> materials, String component,
                  String workshopStart, List<Double> workshopRatings, List<Integer> ratings) {
        boolean bulkFluid() { return kind.equals("bulk_fluid"); }
    }
    record Workshop(String id, String capacitor, long limit) {}
    private record Catalog(List<Stage> stages, List<Family> families, List<Workshop> workshop) {}
    private static final List<String> TRACES = List.of("sideband_photon", "drift_electron", "secondary_muon",
            "relic_bubble", "metric_fluctuation");
    private static final Catalog CATALOG = load();
    static final List<Stage> STAGES = List.copyOf(CATALOG.stages());
    private static final List<BigInteger> THERMAL_FACTORS = STAGES.stream().map(s -> TEN.pow(s.thermalExponent())).toList();
    static final List<Spec> ALL = CATALOG.families().stream().flatMap(Technology::variants).toList();
    static final List<Spec> ASSEMBLY = ALL.stream()
            .filter(spec -> spec.workshop() == null && spec.line().crafting() == null)
            .sorted(java.util.Comparator.comparingInt(spec -> spec.gear() ? 2 : spec.tier() > GRAVITON ? 1 : 0)).toList();
    private static final Map<String, Spec> BY_ID = ALL.stream().collect(Collectors.toUnmodifiableMap(Spec::id, Function.identity()));
    private static final Map<String, Spec> BY_INPUT = assemblyInputs();

    private static Map<String, Spec> assemblyInputs() {
        var inputs = ASSEMBLY.stream().collect(Collectors.toMap(Spec::input, Function.identity()));
        for (var spec : ALL) {
            if (spec.workshop() == CATALOG.workshop().getLast()) {
                inputs.put("extendedpowah:" + spec.id(), inputs.get(spec.line().start()));
            }
        }
        return Map.copyOf(inputs);
    }

    private static Stream<Spec> variants(Family family) {
        var stages = (family.bulkFluid() ? IntStream.of(GRAVITON) : IntStream.rangeClosed(1, STAGES.size()))
                .mapToObj(tier -> new Spec(family, tier));
        if (!family.kind().equals("factory") && !family.kind().equals("gear")) return stages;
        return Stream.concat(CATALOG.workshop().stream().map(rank -> new Spec(family, 0, rank)), stages);
    }

    private static Catalog load() {
        try (var input = new InputStreamReader(Technology.class.getResourceAsStream("/extendedpowah-progression.json"), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(input, Catalog.class);
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    static BigInteger thermalFactor(int tier) { return THERMAL_FACTORS.get(tier - 1); }
    static int powerBatch(int tier) {
        return tier >= GRAVITON ? Integer.MAX_VALUE : 1 << (10 + 5 * tier);
    }

    static int fluidBatch(int tier) {
        return tier >= GRAVITON ? Integer.MAX_VALUE : 1000 << (4 * (tier - 1));
    }
    static Spec byId(String id) { return BY_ID.get(id); }
    static Spec upgrade(String input) { return BY_INPUT.get(input); }

    record Spec(Family line, int tier, Workshop workshop) {
        Spec(Family line, int tier) { this(line, tier, null); }
        int workshopIndex() { return CATALOG.workshop().indexOf(workshop); }
        double rating() { return workshop == null ? line.ratings().get(tier - 1) : line.workshopRatings().get(workshopIndex()); }
        double gearGrade() { return workshop == null ? tier : (workshopIndex() + 1.0) / (CATALOG.workshop().size() + 1.0); }
        String rankId() { return workshop == null ? stage().id() : workshop.id(); }
        boolean gear() { return kind().equals("gear"); }
        boolean manufactured() { return line.materials() != null && (!kind().equals("factory") || tier > 1); }
        String family() { return line.id(); }
        String kind() { return line.kind(); }
        Stage stage() { return STAGES.get(tier - 1); }
        String id() {
            if (line.bulkFluid()) return family();
            return family() + "_" + rankId();
        }
        String input() {
            if (workshop != null) {
                int index = workshopIndex();
                if (index == 0) return gear() ? line.workshopStart() : line.start();
                return "extendedpowah:" + family() + "_" + CATALOG.workshop().get(index - 1).id();
            }
            return tier == 1 || line.bulkFluid() ? line.start() : "extendedpowah:" + family() + "_" + STAGES.get(tier - 2).id();
        }
        String catalyst() {
            if (workshop != null) return workshop.capacitor();
            if (line.crafting() != null) return line.crafting().item();
            if (line.bulkFluid()) return "extendedpowah:fluid_pipe_graviton";
            if (gear() && tier > GRAVITON) return "extendedpowah:" + TRACES.get(tier - GRAVITON - 1);
            return switch (family()) {
                case "crystal" -> stage().seed() == null ? stage().material() : stage().seed();
                case "plasma_source" -> "extendedpowah:crystal_block_" + stage().id();
                case "capacitor", "coolant_bucket" -> "extendedpowah:crystal_" + stage().id();
                default -> "extendedpowah:capacitor_" + stage().id();
            };
        }
        int minimumCoil() { return manufactured() || tier > GRAVITON ? tier - 1 : 0; }
        int catalystCount() {
            if (workshop != null) return 2;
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
            if (workshop != null || line.crafting() != null) return Flux.EMPTY;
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
        int batch(Medium medium) { return Technology.batch(medium, tier); }
    }

    static int batch(Medium medium, int tier) {
        if (tier >= GRAVITON) return Integer.MAX_VALUE;
        return switch (medium) {
            case ITEM -> 16 << (3 * (tier - 1));
            case FLUID -> fluidBatch(tier);
            default -> powerBatch(tier);
        };
    }
}
