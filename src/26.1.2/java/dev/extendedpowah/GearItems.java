package dev.extendedpowah;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemInstance;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.registries.holdersets.AnyHolderSet;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.bus.api.IEventBus;
import java.util.Optional;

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
            props.component(DataComponents.TOOL, drill((float) spec.rating())).attributes(FieldGear.attributes(spec));
            return new Item(props) {
                @Override
                public boolean mineBlock(net.minecraft.world.item.ItemStack stack, net.minecraft.world.level.Level level,
                                         net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos,
                                         net.minecraft.world.entity.LivingEntity owner) {
                    boolean mined = super.mineBlock(stack, level, state, pos, owner);
                    if (mined && owner instanceof net.minecraft.server.level.ServerPlayer player)
                        DrillMode.queue(stack, state, pos, player);
                    return mined;
                }

                @Override
                public boolean canPerformAction(ItemInstance stack, ItemAbility ability) {
                    return ability == ItemAbilities.SHEARS_DIG || ability == ItemAbilities.SHEARS_HARVEST || super.canPerformAction(stack, ability);
                }
            };
        }
        return new Item(props);
    }

    static Tool drill(float speed) {
        var all = new AnyHolderSet<>(BuiltInRegistries.BLOCK);
        return new Tool(List.of(new Tool.Rule(all, Optional.of(speed), Optional.of(true))), speed, 0, true);
    }
}
