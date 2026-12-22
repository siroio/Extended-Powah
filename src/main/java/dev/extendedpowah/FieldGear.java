package dev.extendedpowah;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.*;

final class FieldGear {
    private static final EntityTypeTest<Entity, ItemEntity> DROPS = EntityTypeTest.forClass(ItemEntity.class);

    static EquipmentSlot slot(String family) {
        return switch (family) {
            case "field_helmet" -> EquipmentSlot.HEAD;
            case "field_chestplate" -> EquipmentSlot.CHEST;
            case "field_leggings" -> EquipmentSlot.LEGS;
            case "field_boots" -> EquipmentSlot.FEET;
            default -> null;
        };
    }

    static ItemStack upgrade(ItemStack source, ItemStack result) {
        if (source.has(DataComponents.CUSTOM_NAME)) result.set(DataComponents.CUSTOM_NAME, source.get(DataComponents.CUSTOM_NAME));
        if (source.has(DataComponents.ENCHANTMENTS)) result.set(DataComponents.ENCHANTMENTS, source.get(DataComponents.ENCHANTMENTS));
        var spec = ExtendedPowah.spec(result.getItem());
        if (spec.family().equals("resonance_drill") && source.has(GearTuning.drillModule.get()))
            result.set(GearTuning.drillModule.get(), DrillMode.module(source));
        if (spec.family().equals("resonance_drill") && source.has(GearTuning.drillMode.get()))
            result.set(GearTuning.drillMode.get(), DrillMode.selected(source).ordinal());
        if (spec.family().equals("field_helmet") && source.has(GearTuning.visorMode.get()))
            result.set(GearTuning.visorMode.get(), Visor.selected(source).ordinal());
        for (var track : GearTuning.TRACKS) {
            int level = track.level(source);
            if (level > 0) track.install(result, spec, level);
        }
        return result;
    }

    static int defense(EquipmentSlot slot, double tier) {
        int base = switch (slot) {
            case HEAD, FEET -> 3;
            case CHEST -> 8;
            case LEGS -> 6;
            default -> throw new IllegalArgumentException(slot.name());
        };
        if (tier < 1) return Math.max(1, (int) (base * (.4 + .6 * tier)));
        return base + ((int) tier - 1) / 3;
    }

    static double toughness(double tier) {
        return tier < 1 ? 2 * tier : 2 + tier * .5;
    }

    static double rank(ItemStack stack, String family) {
        if (stack.isEmpty()) return 0;
        var spec = ExtendedPowah.spec(stack.getItem());
        return spec != null && spec.family().equals(family) ? spec.gearGrade() : 0;
    }

    static ItemAttributeModifiers attributes(Technology.Spec spec) {
        double tier = spec.gearGrade();
        var builder = ItemAttributeModifiers.builder();
        var slot = slot(spec.family());
        var id = ModIds.key(spec.family());
        if (slot == null) {
            boolean blade = spec.family().equals("phase_blade");
            builder.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(id, blade ? spec.rating() : 4 + tier, ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            builder.add(Attributes.ATTACK_SPEED, new AttributeModifier(id, blade ? -2.4 + .1 * tier : -2.8, ADD_VALUE), EquipmentSlotGroup.MAINHAND);
            if (blade) builder.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(id, .3 * tier, ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        } else {
            var group = EquipmentSlotGroup.bySlot(slot);
            builder.add(Attributes.ARMOR, new AttributeModifier(id, defense(slot, tier), ADD_VALUE), group);
            builder.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, toughness(tier), ADD_VALUE), group);
            builder.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, .02 * tier, ADD_VALUE), group);
            switch (slot) {
                case HEAD -> {
                    builder.add(Attributes.OXYGEN_BONUS, new AttributeModifier(id, spec.rating(), ADD_VALUE), group);
                    builder.add(Attributes.SUBMERGED_MINING_SPEED, new AttributeModifier(id, .1 * tier, ADD_VALUE), group);
                }
                case CHEST -> builder.add(Attributes.MAX_HEALTH, new AttributeModifier(id, spec.rating(), ADD_VALUE), group);
                case LEGS -> builder.add(Attributes.MOVEMENT_SPEED, new AttributeModifier(id, spec.rating() / 100.0, ADD_MULTIPLIED_BASE), group);
                case FEET -> builder.add(Attributes.SAFE_FALL_DISTANCE, new AttributeModifier(id, spec.rating(), ADD_VALUE), group);
            }
        }
        return builder.build();
    }

    static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) DrillMode.finish(player);
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 5 == 0)
            update(player, player.tickCount);
    }

    static void update(ServerPlayer player, int tick) {
        double reach = 0, magnet = 0, healing = 0;
        double attackReach = 0, health = 0;
        int limit = 0;
        boolean active = player.isAlive() && !player.isSpectator();
        var handler = CuriosApi.getCuriosInventory(player);
        if (active && handler.isPresent()) {
            for (var curio : handler.get().findCurios(stack -> {
                var spec = ExtendedPowah.spec(stack.getItem());
                return spec != null && spec.gear();
            })) {
                var spec = ExtendedPowah.spec(curio.stack().getItem());
                double power = GearTuning.OUTPUT.equippedValue(spec, curio.stack());
                double control = GearTuning.CONTROL.equippedValue(spec, curio.stack());
                switch (spec.family()) {
                    case "reach_bracelet" -> {
                        reach = Math.max(reach, power);
                        attackReach = Math.max(attackReach, control);
                    }
                    case "gravity_ring" -> {
                        magnet = Math.max(magnet, power);
                        limit = Math.max(limit, (int) control);
                    }
                    case "vitality_necklace" -> {
                        healing = Math.max(healing, power);
                        health = Math.max(health, control);
                    }
                }
            }
        }
        modify(player, Attributes.BLOCK_INTERACTION_RANGE, "reach_bracelet", reach);
        modify(player, Attributes.ENTITY_INTERACTION_RANGE, "bracelet_targeting", attackReach);
        modify(player, Attributes.MAX_HEALTH, "necklace_health", health);
        boolean flight = active && rank(player.getItemBySlot(EquipmentSlot.HEAD), "field_helmet") >= Technology.GRAVITON
                && rank(player.getItemBySlot(EquipmentSlot.CHEST), "field_chestplate") >= Technology.GRAVITON
                && rank(player.getItemBySlot(EquipmentSlot.LEGS), "field_leggings") >= Technology.GRAVITON
                && rank(player.getItemBySlot(EquipmentSlot.FEET), "field_boots") >= Technology.GRAVITON;
        modify(player, NeoForgeMod.CREATIVE_FLIGHT, "field_flight", flight ? 1 : 0);
        if (healing > 0 && tick % 40 == 0 && player.getHealth() < player.getMaxHealth()) player.heal((float) healing);
        if (magnet > 0 && !player.isShiftKeyDown()) collect(player, magnet, limit);
    }

    private static void modify(ServerPlayer player, Holder<Attribute> attribute, String name, double amount) {
        var stat = player.getAttribute(attribute);
        if (stat == null) return;
        var id = ModIds.key(name);
        var before = stat.getModifier(id);
        if (before != null && before.amount() == amount) return;
        if (before != null) stat.removeModifier(id);
        if (amount > 0) stat.addTransientModifier(new AttributeModifier(id, amount, ADD_VALUE));
    }

    private static void collect(ServerPlayer player, double radius, int limit) {
        var nearby = new ArrayList<ItemEntity>(limit);
        player.level().getEntities(DROPS, player.getBoundingBox().inflate(radius),
                item -> item.isAlive() && !item.hasPickUpDelay() && item.distanceToSqr(player) <= radius * radius
                        && (item.getTarget() == null || item.getTarget().equals(player.getUUID())),
                nearby, limit);
        for (var drop : nearby) drop.playerTouch(player);
    }
}
