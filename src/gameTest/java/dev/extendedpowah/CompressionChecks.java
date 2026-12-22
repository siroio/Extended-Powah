package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.math.BigInteger;

import static dev.extendedpowah.TechnologyChecks.place;

final class CompressionChecks {
    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = new BlockPos(0, 194, 0);
        var player = GameTests.player(helper);
        var home = player.position();
        player.setPos(pos.getCenter().add(0, 1, 0));
        for (var mode : Degeneracy.values()) {
            var main = place(level, pos, "pulsar_core");
            var feed = main.inventory.input;
            feed.setItem(0, ItemBatch.stack(mode.fuel.getLast()));
            feed.setItem(1, ItemBatch.stack(new Beamline.Part("sideband_photon".equals(mode.trace) ? "relic_bubble" : "sideband_photon")));
            helper.assertTrue(LineOperations.run(level, main, true).status().equals("compression_mixed"), "Conflicting fuel grades");
            feed.setItem(1, ItemBatch.stack(mode.fuel.getFirst()));
            var grade = Technology.STAGES.get(mode.tier - 1).id();
            for (var part : Degeneracy.FRAME) {
                var at = pos.offset(part.x(),part.y(),part.z());
                switch (part.kind()) {
                    case SENSOR -> level.setBlock(at, ExtendedPowah.HIGGS_CORE.get().defaultBlockState(), 2);
                    case CORE -> place(level, at, "dirac_core");
                    case COIL -> place(level, at, "magnetic_coil_" + grade);
                    case BANK -> place(level, at, "energy_cell_" + grade);
                }
            }
            var west = (MachineEntity) level.getBlockEntity(pos.west(24));
            var east = (MachineEntity) level.getBlockEntity(pos.east(24));
            west.grid.credit(mode.ignition);
            east.grid.credit(mode.ignition.minus(new Flux(BigInteger.ZERO, BigInteger.ONE)));
            var damaged = pos.offset(12,8,-8);
            place(level, damaged, "magnetic_coil_graviton");
            var fault = LineOperations.run(level, main, true);
            helper.assertTrue(fault.status().equals("compression_coil") && damaged.equals(fault.fault()), "Undergrade coil location");
            place(level, damaged, "magnetic_coil_" + grade);
            tune(level, pos, mode.east, mode.west);
            helper.assertTrue(LineOperations.run(level, main, true).status().equals("compression_phase"), "Reversed phases cannot fire");
            tune(level, pos, mode.west, mode.east);
            helper.assertTrue(LineOperations.run(level, main, true).status().equals("compression_fuel"), "Trace cannot replace plasma");
            feed.setItem(2, ItemBatch.stack(mode.fuel.get(1)));
            var starved = LineOperations.run(level, main, true);
            helper.assertTrue(starved.status().equals("compression_bank") && east.getBlockPos().equals(starved.fault())
                    && west.grid.stored().equals(mode.ignition) && main.grid.stored().equals(Flux.EMPTY)
                    && !feed.getItem(2).isEmpty(), "One missing quark prevents any debit");
            east.grid.credit(new Flux(BigInteger.ZERO, BigInteger.ONE));
            var menu = new ConsoleMenu(12, player.getInventory(), main);
            helper.assertTrue(menu.burn() == mode && menu.clickMenuButton(player, 1)
                    && LineOperations.run(level,main,false).status().equals("ready")
                    && west.grid.stored().equals(mode.ignition) && east.grid.stored().equals(mode.ignition)
                    && !feed.getItem(0).isEmpty(), "Inspection leaves both banks and the fuel intact");
            helper.assertTrue(menu.clickMenuButton(player, 0) && feed.isEmpty() && west.grid.stored().equals(Flux.EMPTY)
                    && east.grid.stored().equals(Flux.EMPTY) && main.grid.stored().equals(mode.output), "Exact energy payout for " + grade);
            int bundles = 1 << (mode.tier - 6);
            helper.assertTrue(main.fields.stored(FieldBank.Channel.DEGENERACY).intValueExact() == bundles, "Only successful compression emits DE");
            for (int i = 0; i < 3; i++) feed.setItem(i, ItemBatch.stack(mode.fuel.get(i)));
            west.grid.credit(mode.ignition);
            east.grid.credit(mode.ignition);
            var restored = main.contents();
            main.grid = new PowerGrid();
            main.fields.debit(FieldBank.Channel.DEGENERACY, bundles);
            main.restore(restored);
            helper.assertTrue(main.fields.stored(FieldBank.Channel.DEGENERACY).intValueExact() == bundles, "Saved reactor charge");
            helper.assertTrue(LineOperations.run(level, main, true).status().equals("buffered")
                    && main.grid.stored().equals(mode.output) && west.grid.stored().equals(mode.ignition)
                    && !feed.getItem(0).isEmpty(), "Restored generator holds at most one burn");
            for (var part : Degeneracy.FRAME) {
                var at = pos.offset(part.x(),part.y(),part.z());
                if (part.kind() == Degeneracy.Kind.SENSOR) level.setBlock(at.above(), Blocks.AIR.defaultBlockState(), 2);
                level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
            }
            feed.clearContent();
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
        player.setPos(home);
    }

    private static void tune(ServerLevel level, BlockPos pos, int west, int east) {
        for (int sign : new int[]{-1,1}) {
            var wire = pos.offset(sign*18,7,0);
            level.setBlock(wire, Blocks.REDSTONE_WIRE.defaultBlockState()
                    .setValue(BlockStateProperties.POWER, sign < 0 ? west : east), 2);
        }
    }
}
