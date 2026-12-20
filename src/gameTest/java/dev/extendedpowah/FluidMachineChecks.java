package dev.extendedpowah;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;

import static dev.extendedpowah.BulkLiquid.Kind.*;
import static dev.extendedpowah.TechnologyChecks.place;

final class FluidMachineChecks {
    private static void checkStarterGenerator(GameTestHelper helper, ServerLevel level, BlockPos pos,
                                              ServerPlayer player, Item bucket, String id) {
        player.getInventory().clearContent();
        var filled = new ItemStack(bucket);
        player.setItemInHand(InteractionHand.MAIN_HAND, filled);
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), filled);
        var source = place(level, pos, id);
        helper.assertTrue(new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(source.getBlockState()),
                "Wooden pickaxe cannot recover " + id);
        var recipes = level.getServer().getRecipeManager();
        for (int slot = 0; slot < 4; slot++) {
            var items = new ArrayList<ItemStack>();
            for (int i = 0; i < 4; i++) items.add(new ItemStack(i == slot ? bucket : Items.COBBLESTONE));
            var input = CraftingInput.of(2, 2, items);
            var match = recipes.getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
            helper.assertTrue(player.getRecipeBook().contains(match.id()), "Bucket did not unlock " + id);
            var result = GameTests.assemble(helper, match.value(), input);
            helper.assertTrue(result.is(source.getBlockState().getBlock().asItem()) && result.getCount() == 1,
                    "Wrong inventory crafting result for " + id);
            var remaining = match.value().getRemainingItems(input);
            helper.assertTrue(remaining.get(slot).is(Items.BUCKET) && remaining.get(slot).getCount() == 1
                    && remaining.stream().filter(s -> !s.isEmpty()).count() == 1, "Wrong bucket return for " + id);
            if (slot == 0) {
                player.setItemInHand(InteractionHand.MAIN_HAND, remaining.get(slot));
                Equipment.use(level, source, player);
                helper.assertTrue(player.getInventory().countItem(bucket) == 1 && source.stock().amount() == Long.MAX_VALUE - 1000,
                        "The returned bucket cannot draw from " + id);
            }
        }
        player.getInventory().clearContent();
    }

    static void verify(GameTestHelper helper, ServerLevel level, BlockPos pos, ServerPlayer player) {
        checkStarterGenerator(helper, level, pos.above(24), player, Items.WATER_BUCKET, "infinite_water_generator");
        checkStarterGenerator(helper, level, pos.above(27), player, Items.LAVA_BUCKET, "infinite_lava_generator");
        var water = place(level, pos, "infinite_water_generator");
        var pipe = place(level, pos.east(), "fluid_pipe_graviton");
        var tank = place(level, pos.east(2), "quantum_fluid_tank");
        helper.assertTrue(!new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(tank.getBlockState()),
                "Quantum tank lost its diamond tool requirement");
        pipe.tick(level);
        helper.assertTrue(pipe.getBlockState().getValue(BlockStateProperties.WEST)
                && pipe.getBlockState().getValue(BlockStateProperties.EAST), "Disconnected water pipe");
        water.tick(level);
        helper.assertTrue(tank.stock().equals(new BulkLiquid(WATER, Long.MAX_VALUE)), "Water clipped before reaching the tank");
        helper.assertTrue(water.stock().amount() == 0 && !water.contents().contains("fluidAmount"), "Generator accumulated fluid");
        var drop = net.minecraft.world.level.block.Block.getDrops(tank.getBlockState(), level, tank.getBlockPos(), tank).getFirst();
        var restored = place(level, pos.east(5), "quantum_fluid_tank");
        restored.applyComponentsFromItemStack(drop);
        helper.assertTrue(restored.stock().equals(tank.stock()), "Tank did not retain Long.MAX_VALUE");
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        Equipment.use(level, tank, player);
        helper.assertTrue(tank.stock().amount() == Long.MAX_VALUE - 1000
                && player.getInventory().countItem(Items.WATER_BUCKET) == 1, "Water bucket extraction changed the wrong amount");
        water.tick(level);
        helper.assertTrue(tank.stock().amount() == Long.MAX_VALUE - 1000, "Second tick call in one game tick refilled the source");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
        Equipment.use(level, tank, player);
        helper.assertTrue(player.getMainHandItem().is(Items.LAVA_BUCKET) && tank.stock().kind() == WATER, "Mixed lava and water");

        var lavaPos = pos.above(3);
        var lava = place(level, lavaPos, "infinite_lava_generator");
        place(level, lavaPos.east(), "universal_pipe_graviton");
        var a = place(level, lavaPos.east(2), "quantum_fluid_tank");
        var b = place(level, lavaPos.west(), "quantum_fluid_tank");
        lava.tick(level);
        helper.assertTrue(a.stock().kind() == LAVA && b.stock().kind() == LAVA
                && a.stock().amount() > 0 && a.stock().amount() == Long.MAX_VALUE - b.stock().amount()
                && lava.stock().amount() == 0, "Splitting Long.MAX_VALUE lost or duplicated lava");

        var slowPos = pos.above(6);
        var limited = place(level, slowPos, "infinite_water_generator");
        place(level, slowPos.east(), "fluid_pipe_photon");
        var sink = place(level, slowPos.east(2), "quantum_fluid_tank");
        limited.tick(level);
        helper.assertTrue(sink.stock().amount() == 1000 && limited.stock().amount() == Long.MAX_VALUE - 1000,
                "Wrong transfer limit through a photon pipe");
        var from = new PipeNetwork.Port(slowPos, Direction.WEST, 5);
        var dest = new PipeNetwork.Port(tank.getBlockPos(), Direction.EAST, 5);
        helper.assertTrue(Transfer.move(level, from, dest, Technology.Medium.FLUID, Integer.MAX_VALUE) == 1000
                && tank.stock().amount() == Long.MAX_VALUE && limited.stock().amount() == Long.MAX_VALUE - 2000,
                "A nearly full reservoir accepted too much through the external API");
        helper.assertTrue(Transfer.move(level, from, dest, Technology.Medium.FLUID, Integer.MAX_VALUE) == 0
                && limited.stock().amount() == Long.MAX_VALUE - 2000, "Rejected fluid was still withdrawn");

        for (int i = 0; i < 2; i++) {
            var spot = pos.above(9 + 3 * i);
            var source = place(level, spot, i == 0 ? "infinite_water_generator" : "infinite_lava_generator");
            level.setBlockAndUpdate(spot.west(), Blocks.CAULDRON.defaultBlockState());
            source.tick(level);
            helper.assertTrue(level.getBlockState(spot.west()).is(i == 0 ? Blocks.WATER_CAULDRON : Blocks.LAVA_CAULDRON)
                    && source.stock().amount() == Long.MAX_VALUE - 1000, "Vanilla cauldron rejected the fluid");
        }
        for (int i = 0; i < 2; i++) {
            var spot = pos.above(16 + 4 * i);
            var source = place(level, spot, i == 0 ? "infinite_water_generator" : "infinite_lava_generator");
            var target = spot.east(2);
            place(level, spot.east(), "fluid_pipe_graviton");
            if (i == 0) place(level, target.below(), "plasma_source_graviton");
            var block = (net.minecraft.world.item.BlockItem) MachineEntity.item(
                    i == 0 ? "powah:thermo_generator_nitro" : "powah:magmator_nitro");
            level.setBlockAndUpdate(target, block.getBlock().defaultBlockState());
            source.tick(level);
            helper.assertTrue(source.stock().amount() < Long.MAX_VALUE, "Powah input rejected the supplied fluid");
            TechnologyChecks.verifyPowahOutput(helper, level, target);
        }
        player.getInventory().clearContent();
    }
}
