package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import owmii.powah.api.PowahAPI;

import java.math.BigInteger;

final class QuantumChecks {
    static void verify(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(QuantumKey.DESTINATION);
        helper.assertTrue(level != null, "Quantum Vacuum was not loaded");
        var landing = QuantumTravel.landing(level, BlockPos.ZERO);
        helper.assertTrue(landing != null && landing.getY() > 0, "No entry on the central island");
        helper.assertTrue(level.getBlockState(landing).isAir() && level.getBlockState(landing.above()).isAir(),
                "Landing needs two clear blocks");
        for (String name : new String[]{"quantum_key", "quantum_alloy", "cryogel", "photon_collector", "quantum_pipe", "particle_accelerator"}) {
            helper.assertTrue(GameTests.hasRecipe(helper, name), "Missing recipe " + name);
        }
        helper.assertTrue(PowahAPI.getHeatSource(ExtendedPowah.QUARK_CORE.get()) == 12000, "Missing powered heat source");
        var coolant = PowahAPI.getSolidCoolant(ExtendedPowah.CRYOGEL.get());
        helper.assertTrue(coolant != null && coolant.temperature() == -96, "Missing reactor coolant");
        verifyGrid(helper);
        var ore = BlockPos.betweenClosedStream(-16, 20, -16, 15, 96, 15)
                .anyMatch(pos -> level.getBlockState(pos).is(ExtendedPowah.QUANTUM_ORE.get()));
        helper.assertTrue(ore, "No mineable ore close to the landing");
    }

    private static void verifyGrid(GameTestHelper helper) {
        var level = helper.getLevel();
        var start = helper.absolutePos(new BlockPos(1, 1, 1));
        var pipe = start.east();
        var end = pipe.east();
        level.setBlockAndUpdate(start, ExtendedPowah.COLLECTOR.get().defaultBlockState());
        level.setBlockAndUpdate(pipe, ExtendedPowah.PIPE.get().defaultBlockState());
        level.setBlockAndUpdate(end, ExtendedPowah.PRESS.get().defaultBlockState());
        level.setBlockAndUpdate(start.below(), ExtendedPowah.TACHYON_CORE.get().defaultBlockState());
        var collector = (MachineEntity) level.getBlockEntity(start);
        var press = (MachineEntity) level.getBlockEntity(end);
        collector.grid = new PowerGrid(Flux.EMPTY, BigInteger.TEN.pow(80), 0);
        collector.collect(level, 20);
        var expected = Flux.NORMAL.times(BigInteger.TEN.pow(80));
        helper.assertTrue(expected.equals(press.grid.stored()), "Loss during pipe transfer");
        var saved = press.saveWithFullMetadata(level.registryAccess());
        var restored = (MachineEntity) BlockEntity.loadStatic(end, press.getBlockState(), saved, level.registryAccess());
        helper.assertTrue(restored != null && expected.equals(restored.grid.stored()), "Balance lost during save");
        var drop = Block.getDrops(press.getBlockState(), level, end, press).getFirst();
        var placed = new MachineEntity(end, press.getBlockState());
        placed.applyComponentsFromItemStack(drop);
        helper.assertTrue(expected.equals(placed.grid.stored()), "Balance lost when moving press");
        level.setBlockAndUpdate(pipe, Blocks.AIR.defaultBlockState());
        collector.collect(level, 40);
        helper.assertTrue(expected.equals(press.grid.stored()), "Transfer over a broken pipe");
        level.setBlockAndUpdate(start.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pipe, ExtendedPowah.PIPE.get().defaultBlockState());
        collector.grid.refill(1);
        collector.collect(level, 600);
        helper.assertTrue(collector.grid.coolant() == 1, "Unpowered collector outside the Quantum Vacuum consumed coolant");
    }
}
