package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;

import static dev.extendedpowah.TechnologyChecks.place;
import static java.math.BigInteger.*;

final class EnergyChecks {
    private static void block(ServerLevel level, BlockPos pos, String id) {
        var block = ((BlockItem) MachineEntity.item(id)).getBlock();
        var state = block.defaultBlockState();
        if (id.equals("mekanism:basic_energy_cube")) {
            var facing = net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
            var horizontal = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
            if (state.hasProperty(facing)) state = state.setValue(facing, Direction.NORTH);
            if (state.hasProperty(horizontal)) state = state.setValue(horizontal, Direction.NORTH);
        }
        level.setBlockAndUpdate(pos, state);
    }

    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 250, 2));
        for (var at : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(6, 2, 7)))
            if (!level.getBlockState(at).isAir()) level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        var cell = place(level, pos.east(2), "energy_cell_graviton");
        var cable = place(level, pos.east(), "energy_cable_graviton");
        var end = pos.east();
        var west = Direction.WEST;
        helper.assertTrue(EnergyProbe.has(level, end, west), "A cable exposes an FE port to external generators");
        helper.assertTrue(EnergyProbe.insert(level, end, Direction.EAST, 2400, false) == 0
                && cell.grid.stored().equals(Flux.EMPTY), "A cable cannot route a send back to its caller");
        helper.assertTrue(EnergyProbe.insert(level, end, west, 2400, true) == 2400
                && cell.grid.stored().equals(Flux.EMPTY), "Simulation does not credit downstream receivers");
        helper.assertTrue(EnergyProbe.insert(level, end, west, 2400, false) == 2400
                && cell.grid.stored().energy().equals(valueOf(2400))
                && cable.grid.stored().equals(Flux.EMPTY), "An unpowered single cable forwards FE without buffering");
        helper.assertTrue(EnergyProbe.extract(level, end, west, 3000, false) == 0,
                "Receiving cells cannot be drained through a cable");
        level.setBlockAndUpdate(cell.getBlockPos().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.assertTrue(EnergyProbe.insert(level, end, west, 10, false) == 0
                && EnergyProbe.extract(level, end, west, 3000, true) == 2400
                && EnergyProbe.extract(level, end, west, 600, false) == 600
                && cell.grid.stored().energy().equals(valueOf(1800)), "Extraction observes the current signal and rolls back simulations");
        level.setBlockAndUpdate(cell.getBlockPos().above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(end, ExtendedPowah.PIPE.get().defaultBlockState());
        helper.assertTrue(EnergyProbe.insert(level, end, west, 100, false) == 100, "Base quantum pipe accepts FE");
        place(level, end, "phase_pipe_graviton");
        place(level, pos, "universal_pipe_photon");
        helper.assertTrue(EnergyProbe.insert(level, pos, west, Integer.MAX_VALUE, false) == 32768,
                "Mixed cable paths respect the lowest FE transfer tier");
        var beforeLoop = cell.grid.stored();
        place(level, end.north(), "universal_pipe_graviton");
        place(level, pos.north(), "energy_cable_graviton");
        helper.assertTrue(EnergyProbe.insert(level, pos, west, 500, false) == 500
                && cell.grid.stored().energy().equals(beforeLoop.energy().add(valueOf(500))),
                "A cable ring charges a receiver only once");
        level.setBlockAndUpdate(end.north(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.north(), Blocks.AIR.defaultBlockState());
        place(level, end, "quark_pipe_graviton");
        helper.assertTrue(!EnergyProbe.has(level, end, west) && EnergyProbe.insert(level, pos, west, 100, false) == 0,
                "Quark pipes split power networks");
        place(level, end, "resource_vault");
        helper.assertTrue(!EnergyProbe.has(level, end, west), "A material vault does not swallow FE");
        for (var id : java.util.List.of("vacuum_extractor","ore_amplifier")) {
            var device = place(level, end, id);
            helper.assertTrue(EnergyProbe.insert(level, end, west, Integer.MAX_VALUE, false) == Integer.MAX_VALUE
                    && device.grid.stored().equals(new Flux(valueOf(Integer.MAX_VALUE), ZERO)), "External FE transfer " + id);
            for (int rank = 0; rank <= Extraction.MAX; rank++) {
                device.harvest.level = device.harvest.installed = rank;
                var cap = Extraction.power(rank);
                device.grid.setEnergy(cap.energy().subtract(ONE));
                helper.assertTrue(device.inputLimit().equals(cap)
                        && EnergyProbe.insert(level,end,west,Integer.MAX_VALUE,true) == 1
                        && device.grid.stored().energy().equals(cap.energy().subtract(ONE))
                        && EnergyProbe.insert(level,end,west,Integer.MAX_VALUE,false) == 1
                        && EnergyProbe.insert(level,end,west,1,false) == 0
                        && device.grid.stored().equals(new Flux(cap.energy(), ZERO)), "FE limit " + id + " " + rank);
            }
        }
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(end, Blocks.AIR.defaultBlockState());

        var receiver = pos.south(3);
        block(level, receiver, "ae2:energy_acceptor");
        block(level, receiver.south(), "ae2:energy_cell");
        var sender = place(level, receiver.east(2), "energy_cell_graviton");
        var line = place(level, receiver.east(), "energy_cable_graviton");
        level.setBlockAndUpdate(sender.getBlockPos().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        sender.grid.credit(new Flux(valueOf(500), valueOf(71)));
        helper.assertTrue(EnergyProbe.has(level, receiver, Direction.EAST), "AE2 exposes a receiver to the cable");
        helper.runAfterDelay(18, () -> {
            var storage = (appeng.blockentity.networking.EnergyCellBlockEntity) level.getBlockEntity(receiver.south());
            helper.assertTrue(sender.grid.stored().energy().compareTo(valueOf(500)) < 0
                    && sender.grid.stored().particles().equals(valueOf(71)) && storage.getAECurrentPower() > 0,
                    "AE2 receives FE without touching quarks");
        });
        line.tick(level);
        helper.assertTrue(line.getBlockState().getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(west)), "Cable joins the AE2 acceptor");

        var source = pos.east(5).south(6);
        String external = MachineEntity.hasItem("mekanism:basic_energy_cube") ? "mekanism:basic_energy_cube" : "powah:energy_cell_nitro";
        block(level, source, external);
        EnergyProbe.configureOutput(level, source);
        var intake = place(level, source.north(), "energy_cable_graviton");
        var sink = place(level, source.north(2), "energy_cell_graviton");
        level.setBlockAndUpdate(source.north().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.runAfterDelay(5, () -> {
            int sent = EnergyProbe.insert(level, source, Direction.SOUTH, 1000, false);
            helper.assertTrue(sent > 0, "External storage accepts initial FE " + external);
            PipeNetwork.pump(level, intake);
            helper.assertTrue(sink.grid.stored().energy().signum() > 0 && sink.grid.stored().energy().compareTo(valueOf(sent)) <= 0,
                    "A single powered cable pulls from external storage " + external);
        });
        var incoming = source.south();
        var fork = place(level, incoming, "energy_cable_graviton");
        var also = place(level, incoming.west(), "energy_cell_graviton");
        var supply = place(level, incoming.east(), "energy_cell_graviton");
        level.setBlockAndUpdate(incoming.east().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.runAfterDelay(10, () -> {
            var old = EnergyProbe.extract(level, source, Direction.NORTH, 10000, true);
            supply.grid.credit(new Flux(valueOf(1600), valueOf(40)));
            supply.output(level);
            int received = EnergyProbe.extract(level, source, Direction.NORTH, 10000, true) - old;
            helper.assertTrue(received > 0 && also.grid.stored().energy().signum() > 0
                    && also.grid.stored().energy().add(valueOf(received)).equals(valueOf(1600))
                    && also.grid.stored().particles().signum() == 0 && supply.grid.stored().particles().equals(valueOf(40)),
                    "Mixed endpoints share FE without losing energy or moving quarks " + external);
            fork.tick(level);
            helper.assertTrue(fork.getBlockState().getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(Direction.NORTH)),
                    "Cable visibly joins the external receiver");
        });
        if (MachineEntity.hasItem("mekanism:basic_universal_cable")) {
            var path = pos.above(5);
            for (int i = 0; i < 5; i++) level.setBlockAndUpdate(path.east(i), Blocks.AIR.defaultBlockState());
            var from = place(level, path, "energy_cell_graviton");
            level.setBlockAndUpdate(path.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            block(level, path.east(), "mekanism:basic_universal_cable");
            place(level, path.east(2), "phase_pipe_graviton");
            var to = place(level, path.east(3), "energy_cell_graviton");
            from.grid.credit(new Flux(valueOf(2048), valueOf(55)));
            helper.runAfterDelay(23, () -> helper.assertTrue(to.grid.stored().energy().signum() > 0
                    && to.grid.stored().energy().add(from.grid.stored().energy()).compareTo(valueOf(2048)) <= 0
                    && from.grid.stored().particles().equals(valueOf(55)),
                    "Mekanism universal cable and phase pipe exchange FE"));
        }
    }
}
