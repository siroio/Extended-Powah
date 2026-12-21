package dev.extendedpowah;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.bus.api.IEventBus;

import java.util.List;

final class GearItems {
    static void register(IEventBus bus) {}

    static Item create(Technology.Spec spec, Item.Properties props) {
        props.stacksTo(1).fireResistant();
        var slot = FieldGear.slot(spec.family());
        if (slot != null) {
            var asset = ResourceKey.create(EquipmentAssets.ROOT_ID, ModIds.key("field_" + spec.rankId()));
            var suit = Equippable.builder(slot).setAsset(asset).setEquipSound(SoundEvents.ARMOR_EQUIP_NETHERITE)
                    .setDamageOnHurt(false).build();
            props.component(DataComponents.EQUIPPABLE, suit).attributes(FieldGear.attributes(spec));
        }
        if (spec.family().equals("phase_blade"))
            props.sword(ToolMaterial.NETHERITE, 3, -2.4F).attributes(FieldGear.attributes(spec))
                    .component(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        if (spec.family().equals("resonance_drill")) {
            var blocks = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK);
            float speed = (float) spec.rating();
            var insufficient = spec.workshop() == null ? BlockTags.INCORRECT_FOR_NETHERITE_TOOL
                    : spec.workshopIndex() < 4 ? BlockTags.INCORRECT_FOR_IRON_TOOL : BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
            var tool = new Tool(List.of(Tool.Rule.deniesDrops(blocks.getOrThrow(insufficient)),
                    Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_PICKAXE), speed),
                    Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_AXE), speed),
                    Tool.Rule.minesAndDrops(blocks.getOrThrow(BlockTags.MINEABLE_WITH_SHOVEL), speed)), 1, 0, true);
            props.component(DataComponents.TOOL, tool).attributes(FieldGear.attributes(spec));
        }
        return new Item(props);
    }
}
