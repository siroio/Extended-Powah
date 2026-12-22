package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import top.theillusivec4.curios.api.CuriosApi;

import static dev.extendedpowah.TechnologyChecks.place;

final class FieldGearChecks {
    private static ItemStack gear(String id) {
        return MachineEntity.item("extendedpowah:" + id).getDefaultInstance();
    }

    private static double bonus(ItemStack stack, EquipmentSlot slot, Holder<Attribute> stat) {
        double[] total = { 0 };
        stack.forEachModifier(slot, (attribute, modifier) -> {
            if (attribute.equals(stat)) total[0] += modifier.amount();
        });
        return total[0];
    }

    private static void workbench(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipes = level.getServer().getRecipeManager();
        var iron = new ItemStack(Items.IRON_INGOT);
        var casing = new ItemStack(MachineEntity.item("powah:dielectric_casing"));
        int count = 0;
        for (var spec : Technology.ALL) {
            if (!spec.gear() || spec.workshop() == null) continue;
            var part = new ItemStack(MachineEntity.item(spec.input()));
            if (spec.workshopIndex() > 0) {
                var source = ExtendedPowah.spec(part.getItem());
                GearTuning.OUTPUT.install(part, source, 2);
                GearTuning.CONTROL.install(part, source, 1);
            }
            part.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Arc"));
            var capacitor = new ItemStack(MachineEntity.item(spec.catalyst()));
            var grid = CraftingInput.of(3, 3, java.util.List.of(iron, new ItemStack(MachineEntity.item(spec.component())), iron,
                    capacitor, part, capacitor, iron, casing, iron));
            var match = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
            var result = GameTests.assemble(helper, match.value(), grid);
            helper.assertTrue(result.is(MachineEntity.item("extendedpowah:" + spec.id()))
                    && result.getHoverName().getString().equals("Arc"), "Workbench " + spec.id());
            if (spec.workshopIndex() > 0)
                helper.assertTrue(GearTuning.OUTPUT.level(result) == 2 && GearTuning.CONTROL.level(result) == 1,
                        "Crafting preserves calibration " + spec.id());
            count++;
        }
        helper.assertTrue(count == 77, "All workshop gear");
    }

    private static void universalDrills(GameTestHelper helper) {
        int drills = 0;
        for (var spec : Technology.ALL) {
            if (!spec.family().equals("resonance_drill")) continue;
            var drill = gear(spec.id());
            for (var block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
                var state = block.defaultBlockState();
                if (!drill.isCorrectToolForDrops(state) || drill.getDestroySpeed(state) != spec.rating())
                    helper.assertTrue(false, spec.id() + " cannot mine " + block);
            }
            helper.assertTrue(drill.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHEARS_DIG),
                    "Shear harvest for " + spec.id());
            drills++;
        }
        helper.assertTrue(drills == 17, "All workshop and assembly drills support every registered block");
    }

    static void verify(GameTestHelper helper) {
        universalDrills(helper);
        workbench(helper);
        var player = GameTests.player(helper);
        var level = helper.getLevel();
        player.setGameMode(GameType.SURVIVAL);
        TuningChecks.verify(helper, player);
        var center = new BlockPos(0, 194, 0);
        player.setPos(1.5, 194, 0.5);
        float speed = 0;
        var curios = CuriosApi.getCuriosInventory(player).orElseThrow();
        var baseReach = player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE);
        for (var stage : Technology.STAGES) {
            String suffix = "_" + stage.id();
            var drill = gear("resonance_drill" + suffix);
            float current = drill.getDestroySpeed(Blocks.OBSIDIAN.defaultBlockState());
            helper.assertTrue(current > speed && drill.isCorrectToolForDrops(Blocks.ANCIENT_DEBRIS.defaultBlockState())
                    && drill.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()) == current
                    && drill.getDestroySpeed(Blocks.DIRT.defaultBlockState()) == current, "Multi-tool " + suffix);
            speed = current;
            for (var slot : new String[]{"ring", "bracelet", "necklace"}) {
                String kind = switch (slot) { case "ring" -> "gravity"; case "bracelet" -> "reach"; default -> "vitality"; };
                var item = gear(kind + "_" + slot + suffix);
                curios.setEquippedCurio(slot, 0, item);
                helper.assertTrue(curios.isEquipped(item.getItem()), "Curios " + slot + suffix);
            }
            player.setItemSlot(EquipmentSlot.HEAD, gear("field_helmet" + suffix));
            player.setItemSlot(EquipmentSlot.CHEST, gear("field_chestplate" + suffix));
            player.setItemSlot(EquipmentSlot.LEGS, gear("field_leggings" + suffix));
            player.setItemSlot(EquipmentSlot.FEET, gear("field_boots" + suffix));
            FieldGear.update(player, 0);
            int tier = Technology.STAGES.indexOf(stage) + 1;
            var blade = gear("phase_blade" + suffix);
            helper.assertTrue(!drill.isDamageableItem() && !blade.isDamageableItem()
                    && bonus(blade, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE)
                       == Technology.byId("phase_blade" + suffix).rating()
                    && bonus(blade, EquipmentSlot.MAINHAND, Attributes.ENTITY_INTERACTION_RANGE) == .3 * tier, "Blade " + suffix);
            helper.assertTrue(bonus(player.getItemBySlot(EquipmentSlot.HEAD), EquipmentSlot.HEAD, Attributes.OXYGEN_BONUS) == tier
                    && bonus(player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST, Attributes.MAX_HEALTH) == 2 * tier
                    && bonus(player.getItemBySlot(EquipmentSlot.LEGS), EquipmentSlot.LEGS, Attributes.MOVEMENT_SPEED) == (4 * tier) / 100.0
                    && bonus(player.getItemBySlot(EquipmentSlot.FEET), EquipmentSlot.FEET, Attributes.SAFE_FALL_DISTANCE) == 4 * tier,
                    "Field armor abilities " + suffix);
            for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                var piece = player.getItemBySlot(slot);
                helper.assertTrue(bonus(piece, slot, Attributes.ARMOR) == FieldGear.defense(slot, tier)
                        && !piece.isDamageableItem(), "Armor " + slot + suffix);
            }
            helper.assertTrue(player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE) == baseReach + tier,
                    "Reach progression without stacking " + suffix);
            helper.assertTrue((player.getAttributeValue(NeoForgeMod.CREATIVE_FLIGHT) > 0) == (tier >= 5),
                    "Flight threshold " + suffix);
        }
        player.setItemSlot(EquipmentSlot.HEAD, gear("field_helmet_higgs"));
        player.setHealth(3);
        var drop = new ItemEntity(level, 6, 194, 0, new ItemStack(Items.EMERALD, 2));
        level.addFreshEntity(drop);
        var delayed = new ItemEntity(level, 8, 194, 0, new ItemStack(Items.LAPIS_LAZULI));
        delayed.setPickUpDelay(40);
        level.addFreshEntity(delayed);
        player.setShiftKeyDown(true);
        FieldGear.update(player, 5);
        helper.assertTrue(!drop.isRemoved(), "Sneaking pauses the ring");
        player.setShiftKeyDown(false);
        FieldGear.update(player, 40);
        helper.assertTrue(player.getHealth() == 13 && drop.isRemoved() && !delayed.isRemoved(),
                "Planck recovery and pickup delay");
        helper.assertTrue(player.getAttributeValue(NeoForgeMod.CREATIVE_FLIGHT) == 0, "Weakest suit piece limits flight");
        var reserved = new ItemEntity(level, 5, 194, 0, new ItemStack(Items.DIAMOND));
        reserved.setTarget(new java.util.UUID(1, 1));
        level.addFreshEntity(reserved);
        var batch = new java.util.ArrayList<ItemEntity>();
        for (int i = 0; i < 40; i++) {
            var extra = new ItemEntity(level, 7, 194, 0, new ItemStack(Items.EMERALD));
            level.addFreshEntity(extra);
            batch.add(extra);
        }
        FieldGear.update(player, 45);
        helper.assertTrue(batch.stream().filter(ItemEntity::isRemoved).count() == 32 && !reserved.isRemoved(),
                "One magnet pass picks up at most 32 eligible drops and honors ownership");
        FieldGear.update(player, 50);
        helper.assertTrue(batch.stream().allMatch(ItemEntity::isRemoved) && !reserved.isRemoved() && !delayed.isRemoved(),
                "The next pass picks up the remainder without taking reserved drops");
        reserved.discard();
        delayed.discard();
        for (var slot : new String[]{"ring", "bracelet", "necklace"}) curios.setEquippedCurio(slot, 0, ItemStack.EMPTY);
        FieldGear.update(player, 80);
        helper.assertTrue(player.getHealth() == 13 && player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE) == baseReach,
                "Removing accessories must remove effects");
        var controller = place(level, center, "axion_haloscope");
        var line = Frontier.HALOSCOPE;
        var iron = line.frame.parts().stream().filter(p -> p.kind() == Megastructure.Kind.IRON).limit(5)
                .map(p -> center.offset(p.point().x(), p.point().y(), p.point().z())).toList();
        level.setBlockAndUpdate(iron.getFirst(), Blocks.GLASS.defaultBlockState());
        player.getInventory().setItem(2, new ItemStack(Items.IRON_BLOCK, 3));
        player.setItemInHand(InteractionHand.MAIN_HAND, gear("frame_projector_basic"));
        var hit = new BlockHitResult(center.getCenter(), Direction.UP, center, false);
        var result = FieldTools.construct(level, player, center, line, 1, true);
        helper.assertTrue(result.placed() == 0 && player.getInventory().getItem(2).getCount() == 3, "Preview is free");
        var click = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, center, hit);
        MachineControls.use(click);
        helper.assertTrue(click.isCanceled() && player.getInventory().getItem(2).getCount() == 1
                && player.getMainHandItem().is(gear("frame_projector_basic").getItem()),
                "Basic projector places two blocks per use");
        result = FieldTools.construct(level, player, center, line, 256, false);
        helper.assertTrue(result.placed() == 1 && player.getInventory().getItem(2).isEmpty()
                && level.getBlockState(iron.getFirst()).is(Blocks.GLASS)
                && level.getBlockState(iron.get(3)).is(Blocks.IRON_BLOCK), "Only place real stock into empty cells");
        var other = place(level, center.east(9), "energy_cell_planck");
        controller.grid.credit(Beamline.GENERATION);
        other.grid.credit(Beamline.flux(1000));
        player.setItemInHand(InteractionHand.MAIN_HAND, gear("flux_probe_planck"));
        var probe = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, center, hit);
        MachineControls.use(probe);
        helper.assertTrue(probe.isCanceled() && controller.grid.stored().equals(Beamline.GENERATION), "Non-consuming probe");
        helper.assertTrue(FieldTools.survey(level, center, 8).balance().equals(Beamline.GENERATION), "Small survey");
        helper.assertTrue(FieldTools.survey(level, center, 20).balance().equals(Beamline.GENERATION.plus(Beamline.flux(1000))),
                "Arbitrary precision machine balance");
        for (var p : iron) level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(center.east(9), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
    }
}
