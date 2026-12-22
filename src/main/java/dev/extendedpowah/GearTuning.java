package dev.extendedpowah;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Supplier;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.*;

enum GearTuning {
    OUTPUT("output", "minecraft:redstone"),
    CONTROL("control", "minecraft:copper_ingot");

    static final List<GearTuning> TRACKS = List.of(values());
    static final List<String> CAPACITORS = List.of("powah:capacitor_basic", "powah:capacitor_niotic",
            "extendedpowah:capacitor_photon", "extendedpowah:capacitor_graviton", "extendedpowah:capacitor_planck");
    static final int MAX = CAPACITORS.size();

    final String id;
    final String material;
    private Supplier<DataComponentType<Integer>> component;
    static Supplier<DataComponentType<Integer>> drillModule;
    static Supplier<DataComponentType<Integer>> drillMode;
    static Supplier<DataComponentType<Integer>> visorMode;

    GearTuning(String id, String material) {
        this.id = id;
        this.material = material;
    }

    static void register(IEventBus bus) {
        DeferredRegister<DataComponentType<?>> types = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ExtendedPowah.ID);
        for (var track : TRACKS)
            track.component = types.register("gear_" + track.id, () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.intRange(0, MAX)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        drillModule = types.register("drill_module", () -> DataComponentType.<Integer>builder()
                .persistent(Codec.intRange(0, 2)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        drillMode = types.register("drill_mode", () -> DataComponentType.<Integer>builder()
                .persistent(Codec.intRange(0, DrillMode.MODES.size() - 1)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        visorMode = types.register("visor_mode", () -> DataComponentType.<Integer>builder()
                .persistent(Codec.intRange(0, Visor.MODES.size() - 1)).networkSynchronized(ByteBufCodecs.VAR_INT).build());
        types.register(bus);
    }

    int level(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(component.get(), 0), 0, MAX);
    }

    int button(int current) {
        return ordinal() * MAX + current;
    }

    static int cost(int current) {
        return 4 << current;
    }

    String stat(Technology.Spec spec) {
        if (this == OUTPUT) return spec.family();
        return switch (spec.family()) {
            case "phase_blade", "reach_bracelet" -> "attack_reach";
            case "gravity_ring" -> "pickup_limit";
            case "vitality_necklace" -> "field_chestplate";
            case "field_helmet" -> "underwater";
            case "field_chestplate" -> "stability";
            case "field_leggings" -> "sneaking";
            case "field_boots" -> "jump";
            default -> "reach_bracelet";
        };
    }

    double value(Technology.Spec spec, int level) {
        double base = spec.rating();
        if (this == OUTPUT) {
            return switch (spec.family()) {
                case "frame_projector" -> base + Math.ceil(base / 5) * level;
                case "flux_probe" -> base + 2 * level;
                default -> Math.round(base * (5 + level) * 20) / 100.0;
            };
        }
        return switch (spec.family()) {
            case "gravity_ring" -> 32 + 8 * level;
            case "vitality_necklace" -> 2 * level;
            case "field_helmet" -> .15 * level;
            case "field_chestplate" -> .04 * level;
            case "field_leggings" -> .10 * level;
            case "field_boots" -> .03 * level;
            default -> .5 * level;
        };
    }

    double equippedValue(Technology.Spec spec, ItemStack stack) {
        return value(spec, level(stack));
    }

    void install(ItemStack stack, Technology.Spec spec, int level) {
        if (level < 1 || level > MAX) throw new IllegalArgumentException("Calibration level " + level);
        stack.set(component.get(), level);
        if (this == OUTPUT && spec.family().equals("resonance_drill")) {
            stack.set(DataComponents.TOOL, GearItems.drill((float) value(spec, level)));
            return;
        }
        var stat = this == OUTPUT ? switch (spec.family()) {
            case "phase_blade" -> Attributes.ATTACK_DAMAGE;
            case "field_helmet" -> Attributes.OXYGEN_BONUS;
            case "field_chestplate" -> Attributes.MAX_HEALTH;
            case "field_leggings" -> Attributes.MOVEMENT_SPEED;
            case "field_boots" -> Attributes.SAFE_FALL_DISTANCE;
            default -> null;
        } : switch (spec.family()) {
            case "resonance_drill", "frame_projector", "flux_probe" -> Attributes.BLOCK_INTERACTION_RANGE;
            case "phase_blade" -> Attributes.ENTITY_INTERACTION_RANGE;
            case "field_helmet" -> Attributes.SUBMERGED_MINING_SPEED;
            case "field_chestplate" -> Attributes.KNOCKBACK_RESISTANCE;
            case "field_leggings" -> Attributes.SNEAKING_SPEED;
            case "field_boots" -> Attributes.JUMP_STRENGTH;
            default -> null;
        };
        if (stat == null) return;
        var slot = FieldGear.slot(spec.family());
        var group = slot == null ? EquipmentSlotGroup.MAINHAND : EquipmentSlotGroup.bySlot(slot);
        double bonus = value(spec, level) - value(spec, 0);
        var modifier = new AttributeModifier(ModIds.key(spec.family() + "_" + id),
                stat == Attributes.MOVEMENT_SPEED ? bonus / 100 : bonus,
                stat == Attributes.MOVEMENT_SPEED ? ADD_MULTIPLIED_BASE : ADD_VALUE);
        var modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers.withModifierAdded(stat, modifier, group));
    }
}
