package dev.extendedpowah;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

final class GearItems {
    private static final List<Holder<ArmorMaterial>> MATERIALS = new ArrayList<>();

    static void register(IEventBus bus) {
        var materials = DeferredRegister.create(Registries.ARMOR_MATERIAL, ExtendedPowah.ID);
        for (var stage : Technology.STAGES) {
            int tier = MATERIALS.size() + 1;
            String id = "field_" + stage.id();
            MATERIALS.add(materials.register(id, () -> {
                var defense = new EnumMap<ArmorItem.Type, Integer>(ArmorItem.Type.class);
                for (var type : ArmorItem.Type.values())
                    if (type != ArmorItem.Type.BODY) defense.put(type, FieldGear.defense(type.getSlot(), tier));
                return new ArmorMaterial(defense, 16 + tier, SoundEvents.ARMOR_EQUIP_NETHERITE,
                        () -> Ingredient.EMPTY, List.of(new ArmorMaterial.Layer(ModIds.key(id))), 2 + tier * .5F, .02F * tier);
            }));
        }
        materials.register(bus);
    }

    static Item create(Technology.Spec spec, Item.Properties props) {
        props.stacksTo(1).fireResistant();
        var slot = FieldGear.slot(spec.family());
        if (slot != null) {
            var type = switch (slot) {
                case HEAD -> ArmorItem.Type.HELMET;
                case CHEST -> ArmorItem.Type.CHESTPLATE;
                case LEGS -> ArmorItem.Type.LEGGINGS;
                case FEET -> ArmorItem.Type.BOOTS;
                default -> throw new IllegalArgumentException(slot.name());
            };
            return new ArmorItem(MATERIALS.get(spec.tier() - 1), type, props.attributes(FieldGear.attributes(spec)));
        }
        if (spec.family().equals("phase_blade"))
            return new SwordItem(Tiers.NETHERITE, props.attributes(FieldGear.attributes(spec))
                    .component(DataComponents.UNBREAKABLE, new Unbreakable(true)));
        if (spec.family().equals("resonance_drill")) {
            float speed = spec.rating();
            var tool = new Tool(List.of(Tool.Rule.deniesDrops(BlockTags.INCORRECT_FOR_NETHERITE_TOOL),
                    Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_PICKAXE, speed),
                    Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_AXE, speed),
                    Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_SHOVEL, speed)), 1, 0);
            props.component(DataComponents.TOOL, tool).attributes(FieldGear.attributes(spec));
        }
        return new Item(props);
    }
}
