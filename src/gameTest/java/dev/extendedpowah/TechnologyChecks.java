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
}
