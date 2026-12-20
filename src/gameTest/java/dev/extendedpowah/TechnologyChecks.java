package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.math.BigInteger;

final class TechnologyChecks {
    static MachineEntity place(ServerLevel level, BlockPos pos, String id) {
        var block = ((BlockItem) MachineEntity.item("extendedpowah:" + id)).getBlock();
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        return (MachineEntity) level.getBlockEntity(pos);
    }

    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 24, 3));
        var machine = place(level, pos, "assembly_matrix");
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        verifyPipes(helper, level, pos.above(8));
        var frame = Assembly.FRAME;
        helper.assertTrue(frame.size() == 60, "Unexpected assembly footprint");
        for (var part : frame)
            level.setBlockAndUpdate(pos.offset(part.x(), part.y(), part.z()), Accelerator.block(part.kind()).defaultBlockState());
        var corner = pos.offset(3, 0, 3);
        for (var spec : Technology.ALL) {
            player.getInventory().clearContent();
            var input = new ItemStack(MachineEntity.item(spec.input()), spec.inputCount());
            var catalyst = new ItemStack(MachineEntity.item(spec.catalyst()), spec.catalystCount());
            player.setItemInHand(InteractionHand.MAIN_HAND, input);
            machine.grid = new PowerGrid(spec.cost(), BigInteger.ONE, 0);
            Assembly.operate(level, machine, player);
            helper.assertTrue(machine.grid.stored().equals(spec.cost()) && !input.isEmpty(), "Crafted without catalyst");
            player.setItemInHand(InteractionHand.OFF_HAND, catalyst);
            level.setBlockAndUpdate(corner, Blocks.AIR.defaultBlockState());
            Assembly.operate(level, machine, player);
            helper.assertTrue(machine.grid.stored().equals(spec.cost()) && !catalyst.isEmpty(), "Broken assembly spent resources");
            level.setBlockAndUpdate(corner, ExtendedPowah.QUARK_CORE.get().defaultBlockState());
            Assembly.operate(level, machine, player);
            var output = MachineEntity.item("extendedpowah:" + spec.id());
            helper.assertTrue(player.getInventory().countItem(output) == spec.count(), "Wrong output " + spec.id());
            helper.assertTrue(machine.grid.stored().equals(Flux.EMPTY) && input.isEmpty() && catalyst.isEmpty(), "Wrong cost " + spec.id());
        }
    }

    private static void verifyPipes(GameTestHelper helper, ServerLevel level, BlockPos pos) {
        var cell = place(level, pos, "energy_cell_graviton");
        var dual = pos.east();
        place(level, dual, "universal_pipe_graviton");
        var assembly = place(level, dual.east(), "assembly_matrix");
        var side = place(level, dual.north(), "particle_accelerator_graviton");
        var amount = BigInteger.TEN.pow(320).add(BigInteger.TWO);
        var half = amount.shiftRight(1);
        var peak = new Flux(amount, amount);
        cell.grid.credit(peak);
        PipeNetwork.push(level, cell);
        helper.assertTrue(assembly.grid.stored().equals(new Flux(half, half)), "Incorrect split at fork");
        helper.assertTrue(side.grid.stored().equals(assembly.grid.stored()) && cell.grid.stored().equals(Flux.EMPTY),
                "Fork lost resources or hit a transfer cap");
        level.setBlockAndUpdate(dual.north(), Blocks.AIR.defaultBlockState());
        assembly.grid = new PowerGrid();
        cell.grid.credit(peak);
        place(level, dual, "energy_cable_photon");
        PipeNetwork.push(level, cell);
        helper.assertTrue(assembly.grid.stored().equals(new Flux(BigInteger.TEN.pow(20), BigInteger.ZERO)), "Low tier leaked quarks");
        place(level, dual, "quark_pipe_graviton");
        PipeNetwork.push(level, cell);
        helper.assertTrue(assembly.grid.stored().particles().equals(amount) && cell.grid.stored().energy().signum() > 0, "Quark throughput");
        place(level, dual, "phase_pipe_graviton");
        PipeNetwork.push(level, cell);
        helper.assertTrue(assembly.grid.stored().equals(peak), "Balance failed to drain");
        var battery = new ItemStack(MachineEntity.item("extendedpowah:battery_graviton"));
        Battery.exchange(assembly, battery, false);
        helper.assertTrue(Battery.read(battery).equals(amount), "Battery clipped charge");
        Battery.exchange(cell, battery, true);
        helper.assertTrue(Battery.read(battery).signum() == 0 && cell.grid.stored().energy().equals(amount), "Battery discharged incorrectly");
        helper.assertTrue(Transfer.exchange(battery, false, 7654) == 7654 && Transfer.exchange(battery, true, 9999) == 7654,
                "Battery is missing its NeoForge item capability");

        var start = pos.above(4);
        level.setBlockAndUpdate(start, Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(start.east(3), Blocks.BARREL.defaultBlockState());
        var source = (net.minecraft.world.Container) level.getBlockEntity(start);
        var target = (net.minecraft.world.Container) level.getBlockEntity(start.east(3));
        source.setItem(0, new ItemStack(net.minecraft.world.item.Items.COPPER_INGOT, 48));
        var pump = place(level, start.east(), "item_pipe_graviton");
        place(level, start.east(2), "universal_pipe_graviton");
        PipeNetwork.pump(level, pump);
        helper.assertTrue(target.isEmpty(), "Unpowered pipe extracted items");
        level.setBlockAndUpdate(start.east().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        PipeNetwork.pump(level, pump);
        helper.assertTrue(source.isEmpty() && target.getItem(0).getCount() == 48, "Powered item route did not transfer contents");
    }
}
