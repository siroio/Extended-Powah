package dev.extendedpowah;

import mekanism.common.lib.transmitter.ConnectionType;
import mekanism.common.tile.transmitter.TileEntityTransmitter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import static dev.extendedpowah.TechnologyChecks.place;
import static java.math.BigInteger.valueOf;

final class MekanismChecks {
    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(2, 305, 2));
        for (var pos : BlockPos.betweenClosed(origin.offset(-1, -1, -1), origin.offset(5, 2, 4)))
            if (!level.getBlockState(pos).isAir()) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());

        String id = "minecraft:raw_iron";
        var source = place(level, origin, "resource_vault");
        source.vault.store(id, valueOf(8), false);
        source.sample = id;
        var sink = place(level, origin.east(3), "resource_vault");
        place(level, origin.east(2), "item_pipe_graviton");
        pull(level, origin.east(), "mekanism:ultimate_logistical_transporter");

        var fluid = origin.south(3);
        var tank = place(level, fluid, "quantum_fluid_tank");
        TransportProbe.fluid(level, fluid, Fluids.WATER, 4000, false, false);
        var output = place(level, fluid.east(3), "quantum_fluid_tank");
        place(level, fluid.east(2), "fluid_pipe_graviton");
        pull(level, fluid.east(), "mekanism:ultimate_mechanical_pipe");

        helper.runAfterDelay(26, () -> {
            helper.assertTrue(sink.vault.count(id).equals(valueOf(8)) && source.vault.count(id).signum() == 0,
                    "Mekanism transporter must transfer iron once through the item pipe");
            helper.assertTrue(output.stock().amount() == 4000 && tank.stock().amount() == 0,
                    "Mekanism mechanical pipe must transfer water once through the fluid pipe");
            TransportChecks.connected(helper, origin.east(2), Direction.WEST);
            TransportChecks.connected(helper, fluid.east(2), Direction.WEST);
        });
    }

    private static void pull(ServerLevel level, BlockPos pos, String id) {
        var block = ((BlockItem) MachineEntity.item(id)).getBlock();
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        var transmitter = ((TileEntityTransmitter) level.getBlockEntity(pos)).getTransmitter();
        transmitter.setConnectionTypeRaw(Direction.WEST, ConnectionType.PULL);
        transmitter.setConnectionTypeRaw(Direction.EAST, ConnectionType.PUSH);
        transmitter.refreshConnections();
    }
}
