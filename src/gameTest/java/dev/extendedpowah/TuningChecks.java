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
        verifyDrill(helper, player, spec, drill, menu);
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
        verifyVisor(helper, player);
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

    private static void verifyVisor(GameTestHelper helper, ServerPlayer player) {
        for (var spec : Technology.ALL) {
            if (!spec.family().equals("field_helmet")) continue;
            var helmet = new ItemStack(MachineEntity.item("extendedpowah:" + spec.id()));
            player.setItemInHand(InteractionHand.MAIN_HAND, helmet);
            var menu = new GearMenu(1, player.getInventory(), spec);
            helper.assertTrue(!menu.clickMenuButton(player, GearMenu.CHANGE_MODE) && Visor.selected(helmet) == Visor.OFF,
                    "Helmets start with the HUD disabled and require control 2");
            CONTROL.install(helmet, spec, 2);
            helper.assertTrue(menu.clickMenuButton(player, GearMenu.CHANGE_MODE) && menu.visor() == Visor.TOOL,
                    "Control 2 unlocks the tool module");
            helper.assertTrue(menu.clickMenuButton(player, GearMenu.CHANGE_MODE) && menu.visor() == Visor.OFF,
                    "Control 2 skips survey mode");
            CONTROL.install(helmet, spec, 4);
            helper.assertTrue(menu.clickMenuButton(player, GearMenu.CHANGE_MODE)
                    && menu.clickMenuButton(player, GearMenu.CHANGE_MODE) && menu.visor() == Visor.SURVEY,
                    "Control 4 unlocks the survey module");
            var higher = FieldGear.upgrade(helmet, new ItemStack(MachineEntity.item("extendedpowah:field_helmet_planck")));
            helper.assertTrue(Visor.selected(higher) == Visor.SURVEY && !higher.has(GearTuning.drillMode.get()),
                    "The selected module is preserved independently from the drill");
            CONTROL.install(helmet, spec, 1);
            helper.assertTrue(Visor.selected(helmet) == Visor.OFF, "An underpowered visor stays off");
        }
    }

    private static void verifyDrill(GameTestHelper helper, ServerPlayer player, Technology.Spec spec, ItemStack drill, GearMenu menu) {
        var level = helper.getLevel();
        var home = player.position();
        float pitch = player.getXRot(), yaw = player.getYRot();
        var pos = new net.minecraft.core.BlockPos(26, 130, 26);
        var stone = Blocks.STONE.defaultBlockState();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
            level.setBlock(pos.offset(x, 0, z), stone, 2);
        level.setBlock(pos.north(), Blocks.BEDROCK.defaultBlockState(), 2);
        level.setBlock(pos.west(), Blocks.CHEST.defaultBlockState(), 2);
        player.setPos(pos.getCenter().add(0, 1, 0));
        player.setXRot(90);
        player.setYRot(0);
        player.setShiftKeyDown(false);
        CONTROL.install(drill, spec, 2);
        helper.assertTrue(menu.clickMenuButton(player, GearMenu.CHANGE_MODE) && menu.mode() == DrillMode.PLANE,
                "Control 2 unlocks face mining");
        helper.assertTrue(player.mayInteract(level, pos.east()) && level.isLoaded(pos.east()), "Drill testing needs accessible terrain");
        var hit = player.pick(player.blockInteractionRange(), 1, false);
        helper.assertTrue(hit instanceof net.minecraft.world.phys.BlockHitResult target && target.getBlockPos().equals(pos),
                "The drill must target the top face " + hit.getLocation() + " vs " + pos);
        helper.assertTrue(player.gameMode.destroyBlock(pos) && level.getBlockState(pos).isAir(), "Survival mining accepts the central block");
        DrillMode.finish(player);
        helper.assertTrue(level.getBlockState(pos.east()).isAir() && level.getBlockState(pos.south().east()).isAir()
                && level.getBlockState(pos.north()).is(Blocks.BEDROCK) && level.getBlockState(pos.west()).is(Blocks.CHEST),
                "Horizontal cut " + level.getBlockState(pos.east()) + level.getBlockState(pos.south().east())
                        + level.getBlockState(pos.north()) + level.getBlockState(pos.west()));
        helper.assertTrue(menu.clickMenuButton(player, GearMenu.CHANGE_MODE) && menu.mode() == DrillMode.SINGLE,
                "Vein mode stays locked until control 4");
        helper.assertTrue(!menu.clickMenuButton(player, GearMenu.MODULE), "Expansion requires control four");
        CONTROL.install(drill, spec, 4);
        helper.assertTrue(menu.clickMenuButton(player, GearMenu.MODULE) && menu.module() == 1, "Wide module");
        level.setBlock(pos, stone, 2);
        level.setBlock(pos.east(2), stone, 2);
        menu.clickMenuButton(player, GearMenu.CHANGE_MODE);
        player.gameMode.destroyBlock(pos);
        DrillMode.finish(player);
        helper.assertTrue(level.getBlockState(pos.east(2)).isAir() && level.getBlockState(pos.west()).is(Blocks.CHEST),
                "Expanded face respects containers");
        menu.clickMenuButton(player, GearMenu.CHANGE_MODE);
        menu.clickMenuButton(player, GearMenu.CHANGE_MODE);
        helper.assertTrue(menu.clickMenuButton(player, GearMenu.CHANGE_MODE) && menu.clickMenuButton(player, GearMenu.CHANGE_MODE)
                && menu.mode() == DrillMode.VEIN, "Control 4 unlocks ore veins");
        var higher = Factory.upgrade(drill, new ItemStack(MachineEntity.item("extendedpowah:resonance_drill_basic")));
        helper.assertTrue(DrillMode.module(higher) == 1 && DrillMode.selected(higher) == DrillMode.VEIN, "The cutting mode survives a tier upgrade");
        for (int i = 0; i < 4; i++) level.setBlock(pos.east(i), Blocks.DIAMOND_ORE.defaultBlockState(), 2);
        level.setBlock(pos.east(4), Blocks.IRON_ORE.defaultBlockState(), 2);
        player.setShiftKeyDown(true);
        player.gameMode.destroyBlock(pos);
        DrillMode.finish(player);
        helper.assertTrue(level.getBlockState(pos.east()).is(Blocks.DIAMOND_ORE), "Sneaking suppresses extra mining");
        player.setShiftKeyDown(false);
        level.setBlock(pos, Blocks.DIAMOND_ORE.defaultBlockState(), 2);
        player.gameMode.destroyBlock(pos);
        DrillMode.finish(player);
        helper.assertTrue(level.getBlockState(pos.east(3)).isAir() && level.getBlockState(pos.east(4)).is(Blocks.IRON_ORE),
                "Vein mining only follows connected ore of the same kind");
        player.setPos(home);
        player.setXRot(pitch);
        player.setYRot(yaw);
    }
}
