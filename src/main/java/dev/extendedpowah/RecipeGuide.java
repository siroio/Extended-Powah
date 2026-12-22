package dev.extendedpowah;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

record RecipeGuide(String id, List<ItemStack> inputs, List<ItemStack> machines, ItemStack output,
                   String cost, List<Fabrication.Part> parts, int coil, int layers) {
    static final int WIDTH = 164;
    static final int HEIGHT = 80;
    static final String CATEGORY = "production";
    static final Component TITLE = Component.translatable("guide.extendedpowah.production");
    enum Role { INPUT, MACHINE, OUTPUT }
    record Slot(int x, int y, Role role, List<ItemStack> choices) {
        ItemStack stack() { return choices.getFirst(); }
    }
    record Label(int x, int y, Component text) {}
    private record Orb(int energy, int count, List<String> ingredients) {}

    static ItemStack icon() {
        return ExtendedPowah.MATRIX.toStack();
    }

    private static ItemStack stack(String id, int amount) {
        return new ItemStack(MachineEntity.item(id), amount);
    }

    private static List<ItemStack> family(String name) {
        return Technology.ALL.stream().filter(spec -> spec.family().equals(name))
                .map(spec -> stack("extendedpowah:" + spec.id(), 1)).toList();
    }

    private static String price(Flux flux) {
        int leading = flux.energy().toString().charAt(0) - '0';
        String cost = "10^" + (flux.energy().toString().length() - 1) + " FE + 10^" + (flux.particles().toString().length() - 1) + " Q";
        return leading > 1 ? leading + " × (" + cost + ")" : cost;
    }

    private static RecipeGuide assembly(Technology.Spec spec, String input, String path) {
        var job = spec.manufactured() ? new Fabrication(spec) : null;
        return new RecipeGuide("assembly/" + path,
                List.of(stack(input, spec.inputCount()), stack(spec.catalyst(), spec.catalystCount())),
                List.of(icon()), Assembly.product(spec), price(spec.cost()), job == null ? List.of() : job.parts(),
                spec.minimumCoil(), PhaseControl.program(spec, MachineEntity::hasItem).size());
    }

    private static RecipeGuide collision(String input, String output, Flux cost) {
        return new RecipeGuide("accelerator/" + output, List.of(stack("extendedpowah:" + input, 1)),
                List.of(ExtendedPowah.PRESS.toStack()), stack("extendedpowah:" + output, 1),
                price(cost), List.of(), 0, 0);
    }

    private static RecipeGuide amplify(Extraction.Route route, boolean powder) {
        var id = (powder ? "powder/" : "amplify/") + route.input().replace(':', '/');
        return new RecipeGuide(id, List.of(stack(route.input(), 1)), List.of(stack("extendedpowah:ore_amplifier", 1)),
                stack(route.mineral().product(powder), 1), "Lv.0  " + price(Extraction.power(0)), List.of(), 0, 0);
    }

    static List<RecipeGuide> all() {
        var pages = new ArrayList<RecipeGuide>();
        for (var sample : Extraction.POOL)
            pages.add(new RecipeGuide("extract/" + sample.item().replace(':', '/'), List.of(),
                    List.of(stack("extendedpowah:vacuum_extractor", 1)), stack(sample.item(), 1),
                    "Lv." + sample.min() + "  " + price(Extraction.power(sample.min())), List.of(), 0, 0));
        for (var route : Extraction.ROUTES) {
            pages.add(amplify(route, false));
            if (route.mineral().dust() != null) pages.add(amplify(route, true));
        }
        for (var id : Strata.SAMPLES)
            pages.add(new RecipeGuide("strata/" + id.replace(':', '/'), List.of(),
                    List.of(stack("extendedpowah:strata_drill", 1)), stack(id, 1),
                    price(Strata.QUARK.fee(id)), List.of(), 0, 0));
        for (var recipe : Beamline.Process.values()) {
            var plan = Stellar.from(recipe);
            var product = ItemBatch.stack(recipe.outputs.getFirst());
            var station = stack("extendedpowah:" + recipe.station.id, 1);
            var id = "beamline/" + recipe.name().toLowerCase(java.util.Locale.ROOT);
            pages.add(new RecipeGuide(id, recipe.inputs.stream().map(ItemBatch::stack).toList(),
                    List.of(station), product, price(recipe.cost), plan == null ? List.of() : plan.parts, 0, 0));
        }
        for (var program : CosmicProgram.ALL)
            pages.add(new RecipeGuide("cosmos/" + program.name().toLowerCase(java.util.Locale.ROOT),
                    program.inputs.stream().map(ItemBatch::stack).toList(), List.of(stack("extendedpowah:spacetime_controller", 1)),
                    ItemBatch.stack(program.product), price(program.cost), List.of(), 0, 0));
        for (var id : Beamline.materials()) {
            pages.add(new RecipeGuide("synthesis/" + id.replace(':', '/'),
                    MatterSynthesis.REAGENTS.stream().map(ItemBatch::stack).toList(),
                    List.of(stack("extendedpowah:dirac_core", 1)), stack(id, 1),
                    price(Beamline.SYNTHESIS), List.of(), 0, 0));
        }
        for (var spec : Technology.ASSEMBLY)
            pages.add(assembly(spec, spec.input(), spec.input().endsWith("_nitro") && spec.input().startsWith("extendedpowah:")
                    ? "from_" + spec.input().substring(14) : spec.id()));
        for (var recipe : Industry.RECIPES) {
            if (!MachineEntity.hasItem(recipe.input()) || !MachineEntity.hasItem(recipe.output())) continue;
            var part = Components.ITEMS.get(recipe.output());
            var machines = family(recipe.machine());
            if (part != null) machines = machines.subList(part.minimum(),machines.size());
            pages.add(new RecipeGuide(recipe.machine() + "/" + recipe.input().replace(':', '/'),
                    List.of(stack(recipe.input(), 1)), machines, stack(recipe.output(), recipe.count()),
                    Industry.fee(recipe.machine()) + " FE", List.of(), 0, 0));
        }
        pages.add(collision("quantum_ore", "quark_core", Flux.KEI));
        pages.add(collision("quark_core", "tachyon_particle", Flux.GAI));
        pages.add(collision("tachyon_core", "higgs_core", Flux.HIGGS));
        pages.add(new RecipeGuide("accelerator/antiproton_trap", List.of(stack("extendedpowah:crystal_block_graviton", 1)),
                List.of(stack("extendedpowah:particle_accelerator_graviton", 1)), ExtendedPowah.ANTIPROTON.toStack(),
                price(Flux.POLARIZATION), List.of(), 0, 0));
        pages.add(new RecipeGuide("assembly/vacuum_resonator",
                List.of(ExtendedPowah.ANTIPROTON.toStack(), ExtendedPowah.POSITRON.toStack()), List.of(icon()),
                ExtendedPowah.RESONATOR.toStack(), "5 × (" + price(Flux.POLARIZATION) + ")", List.of(), 5, 5));
        try (var reader = new InputStreamReader(RecipeGuide.class.getResourceAsStream(
                "/assets/extendedpowah/guide/energizing.json"), StandardCharsets.UTF_8)) {
            var recipes = new Gson().fromJson(reader, new TypeToken<Map<String, Orb>>() {});
            for (var part : Components.PARTS) if (part.station().equals("orb"))
                recipes.put(part.id(),new Orb(part.energy(),part.count(),part.inputs()));
            var orbs = Stream.concat(Stream.of(stack("powah:energizing_orb", 1)), family("energizing_orb").stream()).toList();
            recipes.forEach((id, recipe) -> pages.add(new RecipeGuide("orb/" + id,
                    recipe.ingredients().stream().map(item -> stack(item, 1)).toList(), orbs,
                    stack("extendedpowah:" + id, recipe.count()), recipe.energy() + " FE", List.of(), 0, 0)));
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        return List.copyOf(pages);
    }

    private Beamline.Process line() {
        return id.startsWith("beamline/") ? Beamline.Process.valueOf(id.substring(9).toUpperCase(java.util.Locale.ROOT)) : null;
    }

    private boolean harvest() {
        return id.startsWith("extract/") || id.startsWith("amplify/") || id.startsWith("powder/");
    }

    List<Slot> slots() {
        var slots = new ArrayList<Slot>();
        for (int i = 0; i < inputs.size(); i++)
            slots.add(new Slot(3 + i % 3 * 19, 3 + i / 3 * 19, Role.INPUT, List.of(inputs.get(i))));
        var recipe = line();
        slots.add(new Slot(recipe == null ? 82 : 62, 4, Role.MACHINE, machines));
        if (recipe != null) {
            for (int i = 1; i < recipe.outputs.size(); i++)
                slots.add(new Slot(143 - 19 * i, 4, Role.OUTPUT, List.of(ItemBatch.stack(recipe.outputs.get(i)))));
            if (recipe.station == Beamline.Station.SPLITTER)
                slots.add(new Slot(81, 4, Role.MACHINE, List.of(stack("extendedpowah:beam_receiver", 1))));
        }
        slots.add(new Slot(143, 4, Role.OUTPUT, List.of(output)));
        if (harvest())
            slots.add(new Slot(62, 4, Role.MACHINE, List.of(stack("extendedpowah:resource_vault", 1))));
        if (id.startsWith("strata/")) {
            slots.add(new Slot(4, 4, Role.MACHINE, List.of(output)));
            slots.add(new Slot(23, 4, Role.MACHINE, List.of(stack("extendedpowah:quark_core", 1))));
            slots.add(new Slot(42, 4, Role.MACHINE, List.of(stack("extendedpowah:resource_vault", 1))));
        }
        if (id.startsWith("cosmos/")) {
            slots.add(new Slot(62, 4, Role.MACHINE, List.of(stack("extendedpowah:field_cell", 1))));
            if (id.equals("cosmos/cosmos")) slots.add(new Slot(102, 4, Role.MACHINE, List.of(stack("extendedpowah:universe_seed", 1))));
        }
        if (id.endsWith("_scan")) slots.add(new Slot(4, 60, Role.MACHINE,
                List.of(stack("extendedpowah:flavor_detector", 1))));
        if (id.equals("assembly/vacuum_resonator"))
            slots.add(new Slot(4, 51, Role.MACHINE, List.of(stack("extendedpowah:energy_cell_graviton", 4))));
        for (int i = 0; i < parts.size(); i++) {
            var part = parts.get(i);
            int weight = part.amount().divide(java.math.BigInteger.TEN.pow(exponent())).intValueExact();
            slots.add(new Slot(4 + i * 27, 39, Role.INPUT, List.of(stack(part.item(), weight))));
        }
        return slots;
    }

    private int exponent() {
        if (line() != null && Frontier.of(line().station) == null) return 20;
        return parts.getLast().amount().toString().length() - 1;
    }

    List<Label> labels() {
        var captions = new ArrayList<Label>();
        var recipe = line();
        captions.add(new Label(id.equals("cosmos/cosmos") ? 126 : recipe != null && recipe.outputs.size() == 3 ? 87 : 111, 8, Component.literal("→")));
        if (id.startsWith("cosmos/")) {
            var program = CosmicProgram.valueOf(id.substring(7).toUpperCase(java.util.Locale.ROOT));
            for (int row = 0; row < 2; row++) {
                var fields = new StringBuilder();
                for (var channel : FieldBank.CHANNELS.subList(3 * row, 3 * row + 3))
                    fields.append(channel.symbol).append(" ").append(program.required(channel)).append("  ");
                captions.add(new Label(4, 56 + row * 12, Component.literal(fields.toString())));
            }
        }
        var spec = machines.isEmpty() ? null : ExtendedPowah.spec(machines.getFirst().getItem());
        if (spec != null && spec.kind().equals("factory")) {
            captions.add(new Label(4, 40, Component.translatable("guide.extendedpowah.base_rate")));
            captions.add(new Label(4, 52, Component.translatable("guide.extendedpowah.extra_rate")));
        }
        if (harvest()) {
            String mode = id.substring(0, id.indexOf('/'));
            var initial = Extraction.RANKS.getFirst();
            captions.add(new Label(4, 40, Component.translatable("guide.extendedpowah." + mode)));
            captions.add(new Label(4, 52, Component.translatable("guide.extendedpowah.vacuum_yield",
                    mode.equals("extract") ? initial.roll() : initial.factor())));
            captions.add(new Label(4, 64, Component.translatable("guide.extendedpowah.vacuum_bonus")));
        }
        if (id.startsWith("strata/")) {
            captions.add(new Label(4, 42, Component.translatable("guide.extendedpowah.drill")));
            captions.add(new Label(4, 56, Component.translatable("guide.extendedpowah.drill_lot")));
        }
        var facility = recipe == null ? null : Frontier.of(recipe.station);
        if (facility != null) {
            var target = facility.run(recipe).target();
            captions.add(new Label(4, 58, Component.translatable("guide.extendedpowah.readout", target.a(), target.b())));
            if (!parts.isEmpty()) captions.add(new Label(4, 70, Component.translatable("guide.extendedpowah.shipment", exponent())));
        } else if (recipe != null && recipe.station == Beamline.Station.RECOMBINER) {
            captions.add(new Label(4, 59, Component.translatable("guide.extendedpowah.route", LineUpgrade.ROUTES.indexOf(recipe) + 1)));
            captions.add(new Label(4, 70, Component.translatable("guide.extendedpowah." + id.substring(9))));
        } else if (recipe != null && !parts.isEmpty()) {
            captions.add(new Label(4, 58, Component.translatable("guide.extendedpowah." + id.substring(9))));
            captions.add(new Label(4, 70, Component.translatable("guide.extendedpowah.stellar_bill")));
        } else if (recipe != null) {
            captions.add(new Label(4, inputs.size() > 3 ? 60 : 40, Component.translatable("guide.extendedpowah." + id.substring(9))));
            if (recipe.station == Beamline.Station.SPLITTER)
                captions.add(new Label(4, 54, Component.translatable("guide.extendedpowah.both")));
        }
        if (id.startsWith("synthesis/")) {
            captions.add(new Label(4, 40, Component.translatable("guide.extendedpowah.sample")));
            captions.add(new Label(4, 54, Component.translatable("guide.extendedpowah.lot")));
        }
        if (facility != null && inputs.size() > 3)
            captions.add(new Label(62, 25, Component.literal(cost.replace("10^", "E").replace(" + ", " "))));
        else captions.add(new Label(4, inputs.size() > 3 ? 46 : 26, Component.literal(cost)));
        if (id.equals("accelerator/antiproton_trap"))
            captions.add(new Label(4, 40, Component.literal("129 × 129 × 49")));
        if (id.equals("assembly/vacuum_resonator")) {
            captions.add(new Label(4, 39, Component.translatable("guide.extendedpowah.resonator")));
            captions.add(new Label(25, 55, Component.translatable("guide.extendedpowah.cells")));
        }
        if (!parts.isEmpty() && recipe == null) {
            captions.add(new Label(4, 59, Component.translatable("guide.extendedpowah.bill", exponent(), coil)));
            if (layers > 0) captions.add(new Label(4, 70, Component.translatable("guide.extendedpowah.layers", layers)));
        }
        if (parts.isEmpty() && coil > 0 && !id.equals("assembly/vacuum_resonator"))
            captions.add(new Label(4, 40, ConsoleMenu.label("coil", coil)));
        return captions;
    }
}
