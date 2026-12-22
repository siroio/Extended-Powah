package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import owmii.powah.api.PowahAPI;
import owmii.powah.block.Blcks;
import owmii.powah.block.Tier;
import owmii.powah.item.Itms;
import owmii.powah.lib.block.IInventoryHolder;

import java.math.BigInteger;
import java.util.List;

final class QuantumChecks {
    static void verify(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(QuantumKey.DESTINATION);
        helper.assertTrue(level != null, "Quantum Vacuum was not loaded");
        var landing = QuantumTravel.landing(level, BlockPos.ZERO);
        helper.assertTrue(landing != null && landing.getY() > 0, "No entry on the central island");
        helper.assertTrue(level.getBlockState(landing).isAir() && level.getBlockState(landing.above()).isAir(),
                "Landing needs two clear blocks");
        for (String name : new String[]{"quantum_key", "quantum_alloy", "cryogel", "photon_collector", "quantum_pipe",
                "particle_accelerator", "photon_capsule", "magnetic_coil", "tachyon_core", "assembly_matrix"}) {
            helper.assertTrue(GameTests.hasRecipe(helper, name), "Missing recipe " + name);
        }
        for (String name : List.of("field_conduit", "field_cell", "field_probe", "spacetime_controller"))
            helper.assertTrue(GameTests.hasRecipeId(helper, name), "Missing crafting recipe " + name);
        helper.assertTrue(PowahAPI.getHeatSource(ExtendedPowah.QUARK_CORE.get()) == 12000, "Missing powered heat source");
        var coolant = PowahAPI.getSolidCoolant(ExtendedPowah.CRYOGEL.get());
        helper.assertTrue(coolant != null && coolant.temperature() == -96, "Missing reactor coolant");
        BeamlineChecks.verify(helper);
        TechnologyChecks.verify(helper);
        verifyGrid(helper);
        verifyAccelerator(helper);
        verifyTravel(helper);
        verifyAdjacentLoop(helper);
        StellarChecks.verify(helper);
        ConsoleChecks.verify(helper);
        FrontierChecks.verify(helper);
        CompressionChecks.verify(helper);
        FieldChecks.verify(helper);
        RefineryChecks.verify(helper);
        ResearchChecks.verify(helper);
        ControlChecks.verify(helper);
        CosmicChecks.verify(helper);
        HarvestChecks.verify(helper);
        EnergyChecks.verify(helper);
        FlowChecks.verify(helper);
        TransportChecks.verify(helper);
        var ore = BlockPos.betweenClosedStream(-16, 20, -16, 15, 96, 15)
                .anyMatch(pos -> level.getBlockState(pos).is(ExtendedPowah.QUANTUM_ORE.get()));
        helper.assertTrue(ore, "No mineable ore close to the landing");
    }

    private static void verifyTravel(GameTestHelper helper) {
        var player = GameTests.player(helper);
        var home = helper.absolutePos(new BlockPos(2, 2, 3));
        var overworld = helper.getLevel();
        overworld.setBlockAndUpdate(home.below(), Blocks.STONE.defaultBlockState());
        player.teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        QuantumTravel.useKey(player);
        helper.assertTrue(player.level().dimension().equals(QuantumKey.DESTINATION), "Key did not enter the vacuum");
        QuantumTravel.useKey(player);
        helper.assertTrue(player.level().dimension().equals(overworld.dimension()), "Key did not return to overworld");
        helper.assertTrue(player.blockPosition().equals(home), "Return anchor was lost");
        var commands = overworld.getServer().getCommands();
        var command = commands.getDispatcher().getRoot().getChild("quantumreturn");
        helper.assertTrue(command.canUse(player.createCommandSourceStack()), "Return command missing at login");
        QuantumTravel.useKey(player);
        commands.performPrefixedCommand(player.createCommandSourceStack(), "quantumreturn");
        helper.assertTrue(player.level().dimension().equals(overworld.dimension())
                && player.blockPosition().equals(home), "Emergency return failed");
        QuantumTravel.useKey(player, true);
        var cosmos = overworld.getServer().getLevel(QuantumTravel.COSMOS);
        helper.assertTrue(cosmos != null && player.level() == cosmos, "The anchor enters the artificial universe");
        var pos = new BlockPos(0, 130, 0);
        var drill = TechnologyChecks.place(cosmos, pos, "strata_drill");
        var vault = TechnologyChecks.place(cosmos, pos.east(), "resource_vault");
        TechnologyChecks.place(cosmos, pos.below(), "quark_core");
        drill.sample = "minecraft:raw_iron";
        drill.grid.credit(Strata.QUARK.cost);
        helper.assertTrue(LineOperations.run(cosmos, drill, true).status().equals("success")
                && vault.vault.take(drill.sample, BulkStock.LIMIT).equals(Strata.QUARK.yield().shiftLeft(4)),
                "The artificial universe multiplies real drill deposits by sixteen");
        commands.performPrefixedCommand(player.createCommandSourceStack(), "quantumreturn");
        helper.assertTrue(player.level() == overworld && player.blockPosition().equals(home), "An anchor can be lost safely");
        QuantumTravel.useKey(player, true);
        QuantumTravel.useKey(player, true);
        helper.assertTrue(player.level() == overworld && player.blockPosition().equals(home), "The anchor returns to its origin");
    }

    private static void verifyAdjacentLoop(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(QuantumKey.DESTINATION);
        var start = new BlockPos(0, 146, 0);
        for (var pos : BlockPos.betweenClosed(start.north(), start.east().south().above())) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(start, ExtendedPowah.COLLECTOR.get().defaultBlockState());
        level.setBlockAndUpdate(start.east(), ExtendedPowah.PRESS.get().defaultBlockState());
        var collector = (MachineEntity) level.getBlockEntity(start);
        var press = (MachineEntity) level.getBlockEntity(start.east());
        collector.grid.refill(2);
        collector.collect(level, 600);
        helper.assertTrue(collector.grid.coolant() == 2, "A direct neighbor bypassed the pipe requirement");
        for (var side : List.of(start.north(), start.south())) {
            level.setBlockAndUpdate(side, ExtendedPowah.PIPE.get().defaultBlockState());
            level.setBlockAndUpdate(side.east(), ExtendedPowah.PIPE.get().defaultBlockState());
        }
        collector.collect(level, 600);
        helper.assertTrue(Flux.NORMAL.equals(press.grid.stored()), "Parallel routes must deliver one pulse");
        level.setBlockAndUpdate(start.above(), Blocks.STONE.defaultBlockState());
        collector.collect(level, 1200);
        helper.assertTrue(collector.grid.coolant() == 1, "Covered collector consumed coolant");
        for (var pos : BlockPos.betweenClosed(start.north(), start.east().south().above())) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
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
        verifyOrb(helper, press);
    }

    private static void verifyOrb(GameTestHelper helper, MachineEntity press) {
        var level = helper.getLevel();
        var pos = press.getBlockPos().above();
        level.setBlockAndUpdate(pos, Blcks.ENERGIZING_ORB.get().defaultBlockState());
        var orb = (IInventoryHolder) level.getBlockEntity(pos);
        var input = List.of(ExtendedPowah.TACHYON.get(), ExtendedPowah.PHOTON.get(),
                ExtendedPowah.QUARK_CORE.get().asItem(), ExtendedPowah.ALLOY.get(), Itms.CAPACITOR_NITRO.get(), Items.NETHER_STAR);
        for (int slot = 0; slot < input.size(); slot++) orb.setStackInSlot(slot + 1, new ItemStack(input.get(slot)));
        level.setBlockAndUpdate(press.getBlockPos().below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        var before = press.grid.stored();
        press.export(level);
        helper.assertTrue(orb.getStack(0).is(ExtendedPowah.TACHYON_CORE.get().asItem()), "Orb did not create tachyon core");
        helper.assertTrue(press.grid.stored().equals(before.minus(new Flux(BigInteger.valueOf(2_000_000_000), BigInteger.ZERO))),
                "Orb energy debit does not match recipe");
        var remaining = press.grid.stored();
        level.setBlockAndUpdate(pos, Blcks.ENERGY_CELL.get(Tier.NITRO).defaultBlockState());
        var factory = helper.absolutePos(new BlockPos(3, 118, 3));
        FactoryChecks.verify(helper, factory);
        helper.runAfterDelay(30, () -> {
            FactoryChecks.network(helper, factory);
            helper.assertTrue(remaining.energy().compareTo(press.grid.stored().energy()) > 0, "Nitro cell did not accept FE");
            helper.assertTrue(remaining.particles().equals(press.grid.stored().particles()), "FE export spent quarks");
            helper.succeed();
        });
    }

    private static void verifyAccelerator(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(QuantumKey.DESTINATION);
        var center = new BlockPos(0, 128, 0);
        level.setBlockAndUpdate(center.east(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(center, ExtendedPowah.PRESS.get().defaultBlockState());
        var machine = (MachineEntity) level.getBlockEntity(center);
        machine.grid = new PowerGrid(Flux.GAI, BigInteger.ONE, 0);
        helper.assertTrue(!Accelerator.formTachyon(level, machine), "Empty site produced a tachyon");
        helper.assertTrue(Flux.GAI.equals(machine.grid.stored()), "Construction failure consumed resources");
        for (var part : AcceleratorLayout.PARTS) {
            var target = center.offset(part.x(), part.y(), part.z());
            level.setBlockAndUpdate(target, Accelerator.block(part.kind()).defaultBlockState());
        }
        helper.assertTrue(Accelerator.inspect(level, center).missing() == 0, "Complete ring not recognized");
        var corner = center.offset(8, 0, -8);
        level.setBlockAndUpdate(corner, Blocks.AIR.defaultBlockState());
        var failure = Accelerator.inspect(level, center);
        helper.assertTrue(failure.missing() == 1 && corner.equals(failure.first()), "Wrong repair target");
        helper.assertTrue(!Accelerator.formTachyon(level, machine), "Damaged ring still produced a tachyon");
        level.setBlockAndUpdate(corner, ExtendedPowah.QUARK_CORE.get().defaultBlockState());
        helper.assertTrue(Accelerator.formTachyon(level, machine), "Intact accelerator failed");
        helper.assertTrue(Flux.EMPTY.equals(machine.grid.stored()), "Wrong tachyon cost");
        helper.assertTrue(!Accelerator.formTachyon(level, machine), "Accelerator spent the same quarks twice");
        machine.grid = new PowerGrid(Flux.HIGGS, BigInteger.ONE, 0);
        helper.assertTrue(!Accelerator.formHiggs(level, machine), "Higgs core must need the outer rings");
        helper.assertTrue(Flux.HIGGS.equals(machine.grid.stored()), "Missing outer rings must cost nothing");
        for (var part : AcceleratorLayout.GIANT) {
            var target = center.offset(part.x(), part.y(), part.z());
            level.setBlockAndUpdate(target, Accelerator.block(part.kind()).defaultBlockState());
        }
        var outer = center.offset(-52, 0, 52);
        level.setBlockAndUpdate(outer, ExtendedPowah.QUARK_CORE.get().defaultBlockState());
        helper.assertTrue(!Accelerator.formHiggs(level, machine), "Outer pillars must use tachyon cores");
        level.setBlockAndUpdate(outer, ExtendedPowah.TACHYON_CORE.get().defaultBlockState());
        helper.assertTrue(Accelerator.formHiggs(level, machine), "Outer rings did not unlock the Higgs core");
        helper.assertTrue(Flux.EMPTY.equals(machine.grid.stored()), "Wrong Higgs cost");
        var collider = TechnologyChecks.place(level, center, "particle_accelerator_graviton");
        collider.grid.credit(Flux.POLARIZATION);
        helper.assertTrue(Accelerator.trapAntiprotons(level, collider), "The Graviton collider must trap antiprotons");
        helper.assertTrue(collider.grid.stored().equals(Flux.EMPTY), "The collider must pay exactly one pulse");
        collider.grid.credit(Flux.POLARIZATION);
        level.setBlockAndUpdate(outer, Blocks.AIR.defaultBlockState());
        helper.assertTrue(!Accelerator.trapAntiprotons(level, collider) && collider.grid.stored().equals(Flux.POLARIZATION),
                "A damaged outer ring cannot trap particles or charge for the attempt");
        for (var part : AcceleratorLayout.GIANT) {
            level.setBlockAndUpdate(center.offset(part.x(), part.y(), part.z()), Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
    }
}
