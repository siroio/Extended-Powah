package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import static java.math.BigInteger.*;

final class AssemblyChecks {
    static void load(BarrelBlockEntity barrel, Technology.Spec spec) {
        barrel.clearContent();
        int slot = 2;
        for (var part : new Fabrication(spec).parts()) {
            var item = MachineEntity.item(part.item());
            int left = part.seed();
            while (left > 0) {
                int n = Math.min(left, new ItemStack(item).getMaxStackSize());
                barrel.setItem(slot++, new ItemStack(item, n));
                left -= n;
            }
        }
    }

    static void finish(GameTestHelper helper, MachineEntity machine, ServerPlayer player) {
        var job = machine.crafter.job;
        var level = helper.getLevel();
        helper.assertTrue(job != null && job.seeded() && !job.ready() && machine.grid.stored().equals(Flux.EMPTY)
                && player.getMainHandItem().isEmpty(), "The initial payment starts the job but cannot finish it");
        machine.grid.credit(job.replicationCost());
        Assembly.tick(level, machine);
        helper.assertTrue(job.missing().signum() == 0 && !job.ready(), "Replication and assembly need distinct ticks");
        Assembly.tick(level, machine);
        helper.assertTrue(job.ready() && machine.grid.stored().equals(Flux.EMPTY), "Fully accelerated job took more than two ticks");
        Assembly.operate(level, machine, player);
        helper.assertTrue(machine.crafter.job == null, "Manual collection must clear the output");
    }

    private static MachineEntity reload(ServerLevel level, MachineEntity machine) {
        var pos = machine.getBlockPos();
        var drop = Block.getDrops(machine.getBlockState(), level, pos, machine).getFirst();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        var restored = TechnologyChecks.place(level, pos, "assembly_matrix");
        restored.applyComponentsFromItemStack(drop);
        return restored;
    }

    private static void coils(ServerLevel level, BlockPos pos, String id) {
        for (var part : Assembly.FRAME) {
            if (part.kind() != AcceleratorLayout.Kind.COIL) continue;
            var block = Block.byItem(MachineEntity.item("extendedpowah:" + id));
            level.setBlockAndUpdate(pos.offset(part.x(), part.y(), part.z()), block.defaultBlockState());
        }
    }

    static MachineEntity prepare(GameTestHelper helper, MachineEntity machine, ServerPlayer player, BarrelBlockEntity barrel) {
        var level = helper.getLevel();
        var pos = machine.getBlockPos();
        player.getInventory().clearContent();
        var spec = Technology.byId("battery_gluon");
        load(barrel, spec);
        var battery = new ItemStack(MachineEntity.item(spec.input()));
        battery.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, Battery.write(battery, Flux.GAI.energy()));
        var catalyst = new ItemStack(MachineEntity.item(spec.catalyst()));
        player.setItemInHand(InteractionHand.MAIN_HAND, battery);
        player.setItemInHand(InteractionHand.OFF_HAND, catalyst);
        machine.grid = new PowerGrid(spec.cost(), ONE, 0);
        coils(level, pos, "magnetic_coil_photon");
        var corner = pos.offset(-3, 1, -3);
        level.setBlockAndUpdate(corner, ExtendedPowah.COIL.get().defaultBlockState());
        Assembly.operate(level, machine, player);
        helper.assertTrue(machine.crafter.job == null && barrel.getItem(2).getCount() == 32,
                "All eight coils must reach the required tier");
        coils(level, pos, "magnetic_coil_photon");
        var missing = barrel.removeItem(2, 1);
        Assembly.operate(level, machine, player);
        helper.assertTrue(machine.crafter.job == null && barrel.getItem(2).getCount() == 31 && !battery.isEmpty()
                && !catalyst.isEmpty() && machine.grid.stored().equals(spec.cost()), "One missing seed must leave every input intact");
        barrel.getItem(2).grow(missing.getCount());
        barrel.setItem(26, new ItemStack(Items.DIRT));
        Assembly.operate(level, machine, player);
        var job = machine.crafter.job;
        helper.assertTrue(job != null && job.seeded() && barrel.getItem(2).isEmpty() && barrel.getItem(26).is(Items.DIRT),
                "Only matching ingredients should be removed");
        barrel.setItem(2, new ItemStack(Items.REDSTONE, 32));
        player.setShiftKeyDown(true);
        Assembly.operate(level, machine, player);
        player.setShiftKeyDown(false);
        helper.assertTrue(barrel.getItem(2).getCount() == 32, "Inspecting totals must not consume the next batch");
        var extra = new ItemStack(Items.REDSTONE, 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, extra);
        var before = job.replicationCost();
        Assembly.operate(level, machine, player);
        helper.assertTrue(extra.isEmpty() && before.minus(job.replicationCost()).equals(
                new Flux(TEN.pow(9), TEN.pow(5)).times(valueOf(64))), "Extra raw material must replace paid synthesis one for one");
        var amount = job.missing();
        Assembly.tick(level, machine);
        helper.assertTrue(amount.equals(job.missing()), "Unpowered replication must pause");
        machine.grid.credit(job.replicationCost());
        level.setBlockAndUpdate(corner, Blocks.AIR.defaultBlockState());
        Assembly.tick(level, machine);
        helper.assertTrue(amount.equals(job.missing()) && machine.grid.stored().equals(job.replicationCost()), "Broken frame must pause");
        coils(level, pos, "magnetic_coil_photon");
        Assembly.tick(level, machine);
        helper.assertTrue(job.missing().compareTo(amount) < 0, "Restoring the frame must restart the job");
        machine = reload(level, machine);
        helper.assertTrue(job.missing().equals(machine.crafter.job.missing())
                && machine.grid.stored().equals(job.replicationCost()), "Rebuilding the matrix must preserve material progress and power");
        job = machine.crafter.job;
        var alloy = new ItemStack(ExtendedPowah.ALLOY.get(), Fabrication.MAX_TUNING + 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, alloy);
        for (int i = 0; i < Fabrication.MAX_TUNING; i++) {
            machine.grid.credit(Fabrication.tuningCost(i));
            Assembly.operate(level, machine, player);
            helper.assertTrue(machine.crafter.tuning == i + 1 && machine.grid.stored().equals(job.replicationCost()),
                    "Each upgrade has a separate price and must preserve the active job");
        }
        Assembly.operate(level, machine, player);
        helper.assertTrue(alloy.getCount() == 1 && machine.crafter.tuning == Fabrication.MAX_TUNING, "Max tuning must not waste alloy");
        player.getInventory().clearContent();
        Assembly.tick(level, machine);
        Assembly.tick(level, machine);
        helper.assertTrue(job.ready(), "Tuning must accelerate existing jobs");
        machine = reload(level, machine);
        helper.assertTrue(machine.crafter.job.ready() && machine.crafter.tuning == Fabrication.MAX_TUNING,
                "An unclaimed product and overclock must survive relocation");
        Assembly.operate(level, machine, player);
        helper.assertTrue(Battery.read(player.getMainHandItem()).equals(Flux.GAI.energy()) && machine.crafter.job == null,
                "The relocated product must retain its charge");
        coils(level, pos, "magnetic_coil_graviton");
        verifyAutomatic(helper, machine, barrel);
        return machine;
    }

    private static void verifyAutomatic(GameTestHelper helper, MachineEntity machine, BarrelBlockEntity barrel) {
        var level = helper.getLevel();
        var pos = machine.getBlockPos();
        var spec = Technology.byId("solar_panel_graviton");
        load(barrel, spec);
        barrel.setItem(0, new ItemStack(MachineEntity.item(spec.input())));
        barrel.setItem(1, new ItemStack(MachineEntity.item(spec.catalyst())));
        barrel.setItem(26, new ItemStack(Items.GLASS, 4));
        machine.grid = new PowerGrid(spec.cost(), ONE, 0);
        level.setBlockAndUpdate(pos.above(), Blocks.BARREL.defaultBlockState());
        var output = (BarrelBlockEntity) level.getBlockEntity(pos.above());
        Assembly.poll(level, machine);
        helper.assertTrue(machine.crafter.job == null, "Automatic input requires a redstone signal");
        level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        Assembly.poll(level, machine);
        helper.assertTrue(machine.crafter.job != null && barrel.getItem(0).isEmpty() && barrel.getItem(1).isEmpty()
                && barrel.getItem(26).getCount() == 4, "Automatic input must only take one batch");
        machine.grid.credit(machine.crafter.job.replicationCost());
        for (int i = 0; i < output.getContainerSize(); i++) output.setItem(i, new ItemStack(Items.STONE, 64));
        Assembly.tick(level, machine);
        Assembly.tick(level, machine);
        helper.assertTrue(machine.crafter.job.ready() && output.getItem(0).is(Items.STONE), "Full output must keep the finished product");
        output.clearContent();
        Assembly.poll(level, machine);
        Assembly.poll(level, machine);
        helper.assertTrue(output.countItem(MachineEntity.item("extendedpowah:" + spec.id())) == 1 && machine.crafter.job == null,
                "Automatic collection must deliver exactly one product");
        output.clearContent();
        for (int batch = 0; batch < 2; batch++) {
            load(barrel, spec);
            barrel.setItem(0, new ItemStack(MachineEntity.item(spec.input())));
            barrel.setItem(1, new ItemStack(MachineEntity.item(spec.catalyst())));
            machine.grid.credit(spec.cost());
            if (batch == 0) {
                Assembly.poll(level, machine);
                machine.grid.credit(machine.crafter.job.replicationCost());
            }
        }
        var ticker = machine.block().getTicker(level, machine.getBlockState(), ExtendedPowah.MACHINE.get());
        ticker.tick(level, pos, machine.getBlockState(), machine);
        ticker.tick(level, pos, machine.getBlockState(), machine);
        helper.assertTrue(machine.crafter.job != null && !machine.crafter.job.ready() && barrel.getItem(0).isEmpty(),
                "A stocked automatic matrix starts its next batch on the completion tick");
        machine.grid.credit(machine.crafter.job.replicationCost());
        ticker.tick(level, pos, machine.getBlockState(), machine);
        ticker.tick(level, pos, machine.getBlockState(), machine);
        helper.assertTrue(output.countItem(MachineEntity.item("extendedpowah:" + spec.id())) == 2
                && machine.crafter.job == null && machine.grid.stored().equals(Flux.EMPTY), "Two continuous batches need four ticks");
        output.clearContent();
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState());
    }
}
