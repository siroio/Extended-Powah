package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

import static dev.extendedpowah.FieldBank.Channel.*;
import static dev.extendedpowah.TechnologyChecks.place;

final class FieldChecks {
    static void verify(GameTestHelper helper) {
        var legacy = new net.minecraft.nbt.CompoundTag();
        legacy.putLong("field/DE", 41);
        var bank = new FieldBank(4096);
        bank.load(legacy);
        helper.assertTrue(bank.stored(DEGENERACY).intValueExact() == 41, "Legacy long migration");
        for (int i = 0; i < 3; i++) bank.expand();
        var huge = java.math.BigInteger.TEN.pow(192);
        bank.receive(ANTIMATTER, huge);
        bank.save(legacy);
        var copy = new FieldBank(4096);
        copy.load(legacy);
        var cost = new java.math.BigInteger[]{java.math.BigInteger.ONE, huge, huge, huge, huge, huge};
        helper.assertTrue(!copy.exchange(cost, NEGATIVE, huge, true) && copy.stored(ANTIMATTER).equals(huge)
                && copy.stored(DEGENERACY).intValueExact() == 41, "Failed six-way debit is atomic after reload");
        for (var channel : FieldBank.CHANNELS) copy.receive(channel, huge);
        helper.assertTrue(copy.exchange(cost, NEGATIVE, huge, true) && copy.stored(ANTIMATTER).equals(huge)
                && copy.stored(NEGATIVE).equals(huge), "Large atomic settlement");
        var level = helper.getLevel();
        var pos = new BlockPos(0, 157, 0);
        for (var block : BlockPos.betweenClosed(pos, pos.offset(3, 1, 1)))
            level.setBlock(block, Blocks.AIR.defaultBlockState(), 2);
        var cell = place(level, pos, "field_cell");
        var pulsar = place(level, pos.east(3), "pulsar_core");
        var core = place(level, pos.east(2).above(), "dirac_core");
        var neighbor = place(level, pos.east().above(), "field_cell");
        neighbor.fields.receive(NEGATIVE, 7);
        var rule = cell.control;
        rule.owner = "test";
        rule.input = 12;
        rule.mode = 3;
        rule.digits = 7;
        rule.source = 6;
        helper.assertTrue(!rule.run(level, cell, true), "Missing sensor cannot start production");
        rule.source = 0;
        rule.input = 7;
        rule.sampleAt = 0;
        cell.fields.receive(DEGENERACY, 4093);
        helper.assertTrue(rule.run(level, cell, false), "Stored DE starts automatic collection");
        rule.mode = 4;
        helper.assertTrue(!rule.run(level, cell, false) && rule.run(level, cell, true), "Redstone interlock");
        pulsar.fields.receive(DEGENERACY, 8);
        core.fields.receive(ANTIMATTER, 4);
        place(level, pos.east(), "field_conduit");
        helper.assertTrue(LineOperations.run(level, cell, true).status().equals("field_disconnected")
                && neighbor.fields.stored(NEGATIVE).intValueExact() == 7, "Cells cannot drain adjacent storage or cross a gap");
        place(level, pos.east(2), "field_conduit");
        for (int i = 1; i <= 3; i++) place(level, pos.east(i).south(), "field_conduit");
        helper.assertTrue(LineOperations.run(level, cell, false).status().equals("field_ready")
                && pulsar.fields.stored(DEGENERACY).intValueExact() == 8, "Inspection never drains a source");
        helper.assertTrue(LineOperations.run(level, cell, true).status().equals("success")
                && cell.fields.stored(DEGENERACY).intValueExact() == 4096 && cell.fields.stored(ANTIMATTER).intValueExact() == 4
                && pulsar.fields.stored(DEGENERACY).intValueExact() == 5 && core.fields.stored(ANTIMATTER).intValueExact() == 0
                && cell.fields.stored(NEGATIVE).intValueExact() == 0, "Loops preserve excess and transfer independent channels once");
        helper.assertTrue(LineOperations.run(level, cell, true).status().equals("field_idle"), "Full cells apply backpressure");
        var drop = net.minecraft.world.level.block.Block.getDrops(cell.getBlockState(), level, pos, cell).getFirst();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        var restored = place(level, pos, "field_cell");
        restored.applyComponentsFromItemStack(drop);
        helper.assertTrue(restored.control.mode == 4 && restored.control.digits == 7 && restored.control.input == 7,
                "Moving a cell preserves its sensor rule");
        helper.assertTrue(restored.fields.stored(DEGENERACY).intValueExact() == 4096 && restored.fields.stored(ANTIMATTER).intValueExact() == 4,
                "Moving a cell preserves its fields");
        for (var channel : FieldBank.CHANNELS) restored.fields.receive(channel, FieldBank.CELL_LIMIT);
        level.setBlock(pos.east(), Blocks.AIR.defaultBlockState(), 2);
        helper.assertTrue(LineOperations.run(level, restored, true).status().equals("field_idle")
                && LineOperations.run(level, restored, false).status().equals("field_disconnected"),
                "Saturated storage skips automatic searches but an explicit diagnostic still reports the cut");
        restored.fields.debit(DEGENERACY, 1);
        place(level, pos.east(), "field_conduit");
        helper.assertTrue(LineOperations.run(level, restored, true).status().equals("success")
                && pulsar.fields.stored(DEGENERACY).intValueExact() == 4, "A single free unit restarts collection immediately");
    }
}
