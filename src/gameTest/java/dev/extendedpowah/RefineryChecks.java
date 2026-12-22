package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static dev.extendedpowah.TechnologyChecks.place;

final class RefineryChecks {
    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(8, 225, 8));
        var machine = place(level,pos,"field_refinery");
        var bank = place(level,pos.below(),"field_cell").fields;
        var vault = place(level,pos.north(),"resource_vault").vault;
        bank.expand();
        bank.receive(FieldBank.Channel.DEGENERACY,bank.scale(7));
        level.setBlock(pos.above(), Blocks.REDSTONE_WIRE.defaultBlockState(), 2);
        for (var step : FieldIndustry.ROUTES) {
            int signal = step.ordinal()+1;
            var casing = switch (signal) {
                case 1,2 -> Blocks.IRON_BLOCK;
                case 3,4 -> Blocks.OBSIDIAN;
                case 5,6 -> Blocks.TINTED_GLASS;
                default -> ExtendedPowah.HIGGS_CORE.get();
            };
            level.setBlock(pos.east(),casing.defaultBlockState(),2);
            level.setBlock(pos.west(),casing.defaultBlockState(),2);
            level.setBlock(pos.above(),Blocks.REDSTONE_WIRE.defaultBlockState().setValue(BlockStateProperties.POWER,signal),2);
            int slot = 0;
            for (var input : step.inputs) machine.inventory.input.setItem(slot++,ItemBatch.stack(input));
            machine.grid.credit(step.power);
            if (signal == 7) {
                machine.research = 1 << 6;
                SettlementChecks.verify(helper,level,machine,vault,BulkCharge.FOCUS,"focus_stock");
            }
            var before = bank.stored(FieldBank.Channel.DEGENERACY);
            helper.assertTrue(FieldIndustry.run(level,machine,false).status().equals("ready")
                    && before.equals(bank.stored(FieldBank.Channel.DEGENERACY)), "Preview " + step + " " + FieldIndustry.run(level,machine,false).status() + " signal " + level.getBestNeighborSignal(pos));
            var actual = LineOperations.run(level,machine,true).status();
            helper.assertTrue(actual.equals("success")
                    && machine.inventory.input.isEmpty() && machine.grid.stored().equals(signal == 7 ?
                            new Flux(step.power.energy().shiftRight(1),step.power.particles().shiftRight(1)) : Flux.EMPTY)
                    && machine.inventory.auxiliary.getItem(0).is(ItemBatch.stack(step.outputs.getFirst()).getItem()), "Refining " + step + " " + actual + " " + machine.inventory + " " + machine.grid.stored());
            machine.inventory.auxiliary.clearContent();
        }
        SettlementChecks.empty(helper,vault,BulkCharge.FOCUS);
        helper.assertTrue(bank.stored(FieldBank.Channel.DEGENERACY).signum()==0,"Seven scaled debits");
    }
}
