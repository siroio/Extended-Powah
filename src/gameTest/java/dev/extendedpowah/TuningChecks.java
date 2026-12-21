package dev.extendedpowah;

import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import top.theillusivec4.curios.api.CuriosApi;

import static dev.extendedpowah.GearTuning.*;

final class TuningChecks {
    static void verify(GameTestHelper helper, ServerPlayer player) {
        var inventory = player.getInventory();
        var spec = Technology.byId("resonance_drill_starter");
        var drill = new ItemStack(MachineEntity.item("extendedpowah:" + spec.id()));
        drill.set(DataComponents.CUSTOM_NAME, Component.literal("Rig"));
        player.setItemInHand(InteractionHand.MAIN_HAND, drill);
        var menu = new GearMenu(37, inventory, spec);
        var capacitor = MachineEntity.item(CAPACITORS.getFirst());
        inventory.setItem(9, new ItemStack(capacitor, 2));
        inventory.setItem(10, new ItemStack(Items.REDSTONE, 3));
        helper.assertTrue(!menu.clickMenuButton(player, 0) && !menu.clickMenuButton(player, -1)
                && !menu.clickMenuButton(player, 10) && !menu.clickMenuButton(player, 4)
                && inventory.getItem(9).getCount() == 2 && OUTPUT.level(drill) == 0, "No charge on missing stock or invalid level");
        inventory.setItem(11, new ItemStack(Items.REDSTONE, 2));
        helper.assertTrue(menu.clickMenuButton(player, 0) && !menu.clickMenuButton(player, 0)
                && inventory.getItem(10).isEmpty() && inventory.getItem(11).getCount() == 1
                && inventory.getItem(9).getCount() == 1 && menu.level(OUTPUT) == 1
                && Math.abs(drill.getDestroySpeed(Blocks.OAK_LEAVES.defaultBlockState()) - 4.8) < .001,
                "One payment across two stacks improves every drill head");
        inventory.setItem(12, new ItemStack(Items.COPPER_INGOT, 4));
        helper.assertTrue(menu.clickMenuButton(player, 5) && inventory.getItem(9).isEmpty()
                && inventory.getItem(12).isEmpty() && menu.level(CONTROL) == 1, "Independent reach upgrade");
        for (int step = 1; step < MAX; step++) {
            inventory.setItem(9, new ItemStack(MachineEntity.item(CAPACITORS.get(step))));
            inventory.setItem(11, new ItemStack(Items.REDSTONE, cost(step)));
            helper.assertTrue(menu.clickMenuButton(player, OUTPUT.button(step))
                    && inventory.getItem(9).isEmpty() && inventory.getItem(11).isEmpty(), "Output step " + step);
        }
        helper.assertTrue(!menu.canUpgrade(OUTPUT) && OUTPUT.level(drill) == MAX && CONTROL.level(drill) == 1
                && drill.getDestroySpeed(Blocks.OBSIDIAN.defaultBlockState()) == 8, "Maximum output and independent paths");
        var ops = helper.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
        var encoded = ItemStack.CODEC.encodeStart(ops, drill).getOrThrow();
        var restored = ItemStack.CODEC.parse(ops, encoded).getOrThrow();
        helper.assertTrue(OUTPUT.level(restored) == 5 && CONTROL.level(restored) == 1
                && restored.isCorrectToolForDrops(Blocks.GLASS.defaultBlockState())
                && restored.getDestroySpeed(Blocks.HAY_BLOCK.defaultBlockState()) == 8, "A saved drill keeps both upgrades");
        var next = Factory.upgrade(drill, new ItemStack(MachineEntity.item("extendedpowah:resonance_drill_basic")));
        helper.assertTrue(OUTPUT.level(next) == MAX && CONTROL.level(next) == 1
                && next.getDestroySpeed(Blocks.COBWEB.defaultBlockState()) == 10
                && next.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()) && next.getHoverName().getString().equals("Rig"),
                "Tier replacement preserves both levels and recalculates mining speed");
        player.setItemInHand(InteractionHand.MAIN_HAND, drill.copy());
        helper.assertTrue(!menu.stillValid(player) && !menu.clickMenuButton(player, 6), "Swapping in a copy invalidates the session");
        for (var gear : Technology.ALL) {
            if (!gear.gear()) continue;
            var stack = new ItemStack(MachineEntity.item("extendedpowah:" + gear.id()));
            for (var track : TRACKS) {
                for (int n = 1; n <= MAX; n++) {
                    track.install(stack, gear, n);
                    helper.assertTrue(track.level(stack) == n && track.value(gear, n) > track.value(gear, n - 1),
                            gear.id() + " " + track.id + " level " + n);
                }
            }
            if (gear.family().equals("phase_blade")) {
                double[] damage = {0};
                stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
                    if (attribute.equals(Attributes.ATTACK_DAMAGE)) damage[0] += modifier.amount();
                });
                helper.assertTrue(damage[0] == 2 * gear.rating(), "Recalibration never duplicates a blade modifier");
            }
        }
        var curios = CuriosApi.getCuriosInventory(player).orElseThrow();
        var necklace = new ItemStack(MachineEntity.item("extendedpowah:vitality_necklace_photon"));
        CONTROL.install(necklace, Technology.byId("vitality_necklace_photon"), 2);
        double base = player.getAttributeValue(Attributes.MAX_HEALTH);
        curios.setEquippedCurio("necklace", 0, necklace);
        FieldGear.update(player, 5);
        helper.assertTrue(player.getAttributeValue(Attributes.MAX_HEALTH) == base + 4, "Accessory control applies in Curios");
        curios.setEquippedCurio("necklace", 0, ItemStack.EMPTY);
        FieldGear.update(player, 10);
        helper.assertTrue(player.getAttributeValue(Attributes.MAX_HEALTH) == base, "Accessory control ends when removed");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
}
