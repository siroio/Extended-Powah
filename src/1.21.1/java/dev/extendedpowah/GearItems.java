package dev.extendedpowah;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.registries.holdersets.AnyHolderSet;
import net.minecraft.world.item.ItemStack;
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
import java.util.Optional;

import java.util.HashMap;
import java.util.Map;
import java.util.EnumMap;
import java.util.List;

final class GearItems {
    private static final Map<String, Holder<ArmorMaterial>> MATERIALS = new HashMap<>();

    static void register(IEventBus bus) {
        var materials = DeferredRegister.create(Registries.ARMOR_MATERIAL, ExtendedPowah.ID);
        for (var spec : Technology.ALL) {
            if (!spec.family().equals("field_helmet")) continue;
            double tier = spec.gearGrade();
            String id = "field_" + spec.rankId();
            MATERIALS.put(spec.rankId(), materials.register(id, () -> {
                var defense = new EnumMap<ArmorItem.Type, Integer>(ArmorItem.Type.class);
                for (var type : ArmorItem.Type.values())
                    if (type != ArmorItem.Type.BODY) defense.put(type, FieldGear.defense(type.getSlot(), tier));
                return new ArmorMaterial(defense, 16 + spec.tier(), SoundEvents.ARMOR_EQUIP_NETHERITE,
                        () -> Ingredient.EMPTY, List.of(new ArmorMaterial.Layer(ModIds.key(id))), (float) FieldGear.toughness(tier), (float) (.02 * tier));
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
            return new ArmorItem(MATERIALS.get(spec.rankId()), type, props.attributes(FieldGear.attributes(spec)));
        }
        if (spec.family().equals("phase_blade"))
            return new SwordItem(Tiers.NETHERITE, props.attributes(FieldGear.attributes(spec))
                    .component(DataComponents.UNBREAKABLE, new Unbreakable(true)));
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
                public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
                    return ability == ItemAbilities.SHEARS_DIG || ability == ItemAbilities.SHEARS_HARVEST
                            || ability == ItemAbilities.PICKAXE_DIG || ability == ItemAbilities.AXE_DIG
                            || ability == ItemAbilities.SHOVEL_DIG || ability == ItemAbilities.HOE_DIG
                            || ability == ItemAbilities.SWORD_DIG || super.canPerformAction(stack, ability);
                }
            };
        }
        return new Item(props);
    }

    static Tool drill(float speed) {
        var all = new AnyHolderSet<>(BuiltInRegistries.BLOCK.asLookup());
        return new Tool(List.of(new Tool.Rule(all, Optional.of(speed), Optional.of(true))), speed, 0);
    }
}
