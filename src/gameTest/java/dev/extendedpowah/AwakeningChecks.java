package dev.extendedpowah;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

import static dev.extendedpowah.FieldBank.Channel.*;
import static dev.extendedpowah.TechnologyChecks.place;
import static java.math.BigInteger.*;

final class AwakeningChecks {
    private static void expect(GameTestHelper helper, ServerLevel level, MachineEntity machine, boolean commit, String status) {
        var actual = LineOperations.run(level,machine,commit).status();
        helper.assertTrue(actual.equals(status), "Dense expected " + status + " but got " + actual);
    }

    private static MachineEntity move(GameTestHelper helper, ServerLevel level, MachineEntity machine, String id) {
        var pos = machine.getBlockPos();
        var state = machine.getBlockState();
        var data = machine.saveWithFullMetadata(level.registryAccess());
        var saved = (MachineEntity) BlockEntity.loadStatic(pos,state,data,level.registryAccess());
        var drop = Block.getDrops(state,level,pos,machine).getFirst();
        level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());
        var restored = place(level,pos,id);
        restored.applyComponentsFromItemStack(drop);
        for (var copy : java.util.List.of(saved,restored))
            helper.assertTrue(copy.dense.equals(machine.dense) && copy.awakened == machine.awakened
                    && copy.grid.stored().equals(machine.grid.stored()), "Dense block and drop state " + id);
        return restored;
    }

    static void verify(GameTestHelper helper, ServerLevel level, ServerPlayer player,
                       MachineEntity loom, MachineEntity star, MachineEntity seed) {
        var pos = loom.getBlockPos();
        var pipe = pos.north();
        var target = pipe.east();
        level.getChunkAt(target);
        level.getChunkAt(pos.south());
        level.setBlockAndUpdate(pos.above(),Blocks.LODESTONE.defaultBlockState());
        var sink = place(level,target,"star_loom");
        level.setBlockAndUpdate(target.above(),Blocks.BEACON.defaultBlockState());
        var cell = place(level,pos.below(),"field_cell");
        var bank = cell.fields;
        expect(helper,level,loom,true,"dense_signal");
        level.setBlockAndUpdate(pos.south(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        expect(helper,level,loom,true,"dense_seed");
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var crown = loom.inventory.auxiliary.removeItem(0,1);
        MachineControls.crown(level,player,seed,crown);
        helper.assertTrue(seed.growth == 4 && crown.isEmpty(),"Pay the crafted crown " + seed.growth + " " + crown + " access=" + seed.control.allowed(player,seed));
        star.growth = 3;
        expect(helper,level,loom,true,"dense_star");
        star.growth = 4;
        var start = DenseFlux.START.energy();
        loom.grid.setEnergy(start.subtract(ONE));
        expect(helper,level,loom,true,"dense_start");
        helper.assertTrue(loom.grid.stored().energy().equals(start.subtract(ONE)),"One FE short preserves the balance");
        loom.grid.setEnergy(ZERO);
        place(level,pos.south(),"phase_pipe_planck");
        place(level,seed.getBlockPos().south(),"phase_pipe_planck");
        expect(helper,level,seed,true,"success");
        helper.assertTrue(seed.grid.stored().equals(Beamline.flux(1400)),"Crown still outputs ordinary FE and Q");
        seed.output(level);
        helper.assertTrue(loom.grid.stored().energy().equals(TEN.pow(1400)) && seed.grid.stored().equals(Flux.EMPTY),
                "Crowned seed powers the loom through ordinary pipes");
        level.setBlockAndUpdate(pos.south(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        var initial = loom.grid.stored();
        expect(helper,level,loom,true,"dense_fields");
        for (var channel : java.util.List.of(ANTIMATTER,GRAVITY,VACUUM)) bank.receive(channel,15);
        expect(helper,level,loom,true,"dense_shard");
        loom.inventory.input.setItem(0,ItemBatch.stack(new Beamline.Part("horizon_shard",15)));
        expect(helper,level,loom,false,"ready");
        helper.assertTrue(loom.grid.stored().equals(initial) && loom.dense.equals(DenseFlux.EMPTY)
                && bank.stored(GRAVITY).intValueExact() == 15 && loom.inventory.input.getItem(0).getCount() == 15,
                "Missing inputs and diagnosis never spend");
        for (int i=1; i<=15; i++) {
            expect(helper,level,loom,true,"success");
            if (i==2) loom = move(helper,level,loom,"star_loom");
            helper.assertTrue(loom.dense.stage() == i%5 && loom.dense.output().coefficient() == i/5*4
                    && loom.grid.stored().energy().equals(initial.energy().subtract(start.multiply(valueOf((i+4)/5))))
                    && loom.grid.stored().particles().equals(initial.particles()), "Exchange " + i);
        }
        for (var channel : java.util.List.of(ANTIMATTER,GRAVITY,VACUUM))
            helper.assertTrue(bank.stored(channel).signum()==0,"Spent 15 units " + channel);
        helper.assertTrue(loom.inventory.input.isEmpty(),"Spent 15 shards");
        place(level,pipe,"phase_pipe_inflaton");
        expect(helper,level,loom,true,"dense_pipe");
        place(level,pipe,"phase_pipe_planck");
        place(level,pipe.above(),"universal_pipe_planck");
        place(level,pipe.north().above(),"phase_pipe_planck");
        place(level,pipe.north(),"universal_pipe_planck");
        var before = loom.dense;
        var far = pos.offset(160000,0,0);
        var offline = new MachineEntity(far,loom.getBlockState());
        offline.setLevel(level);
        offline.loadState(loom.contents());
        expect(helper,level,offline,true,"unloaded");
        helper.assertTrue(!level.isLoaded(far) && offline.dense.equals(before),"Offline buffers stay intact and unloaded");
        var broken = loom.contents();
        broken.putString("denseFlux",before.encode().replace(":12:",":-4:"));
        offline.loadState(broken);
        helper.assertTrue(offline.dense.equals(DenseFlux.EMPTY) && offline.grid.stored().equals(loom.grid.stored()),
                "Corrupt dense data cannot affect the ordinary grid");
        sink.dense = DenseFlux.EMPTY.receive(before.output());
        expect(helper,level,loom,true,"dense_full");
        sink.dense = DenseFlux.EMPTY;
        sink.control.owner = "other";
        expect(helper,level,loom,true,"dense_owner");
        sink.control.owner = "";
        var branch = pipe.north().east(3);
        place(level,pipe.north().east(),"phase_pipe_planck");
        place(level,pipe.north().east(2),"universal_pipe_planck");
        var other = place(level,branch,"star_loom");
        level.setBlockAndUpdate(branch.above(),Blocks.BEACON.defaultBlockState());
        var secondSeed = place(level,branch.south(),"universe_seed");
        secondSeed.growth = 4;
        expect(helper,level,loom,false,"dense_send");
        helper.assertTrue(loom.dense.equals(before) && sink.dense.equals(DenseFlux.EMPTY),"Blocked routes keep charge");
        expect(helper,level,loom,true,"success");
        helper.assertTrue(loom.dense.equals(DenseFlux.EMPTY) && sink.dense.input().coefficient()==12,
                "Loop delivers the complete batch once");
        helper.assertTrue(other.dense.equals(DenseFlux.EMPTY),"Second eligible receiver gets no copy");
        var afterDelivery = loom.grid.stored();
        helper.assertTrue(afterDelivery.energy().equals(initial.energy().subtract(start.multiply(valueOf(3))))
                && afterDelivery.particles().equals(initial.particles()),"Dense delivery does not touch FE or Q");
        for (var channel : java.util.List.of(ANTIMATTER,GRAVITY,VACUUM)) bank.receive(channel,10);
        loom.inventory.input.setItem(0,ItemBatch.stack(new Beamline.Part("horizon_shard",10)));
        for (int i=0; i<10; i++) expect(helper,level,loom,true,"success");
        level.setBlockAndUpdate(pos.south().below(),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos.south(),Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWER,14));
        expect(helper,level,loom,true,"success");
        expect(helper,level,loom,true,"dense_empty");
        level.setBlockAndUpdate(branch.below(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        expect(helper,level,other,true,"dense_low");
        helper.assertTrue(loom.dense.equals(DenseFlux.EMPTY) && other.dense.input().coefficient()==8
                && sink.dense.input().coefficient()==12 && !secondSeed.awakened,"Funded receiver skipped, eight preserved");
        var removed = sink;
        sink = move(helper,level,sink,"star_loom");
        expect(helper,level,removed,true,"unloaded");
        expect(helper,level,sink,true,"dense_signal");
        level.setBlockAndUpdate(target.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        expect(helper,level,sink,false,"dense_ready");
        helper.assertTrue(sink.dense.input().coefficient()==12 && !seed.awakened,"Diagnosis preserves 12 units");
        expect(helper,level,sink,true,"success");
        expect(helper,level,sink,true,"dense_done");
        helper.assertTrue(sink.dense.input().coefficient()==2 && seed.awakened,"Exactly one awakening");
        var quest = level.getServer().getAdvancements().get(ModIds.key("frontier/awakening"));
        helper.assertTrue(quest != null && player.getAdvancements().getOrStartProgress(quest).isDone(),"Awakening recorded");
        seed = move(helper,level,seed,"universe_seed");
        expect(helper,level,seed,true,"success");
        helper.assertTrue(seed.grid.stored().equals(new Flux(TEN.pow(2048),TEN.pow(2044))),"Restored output");
        seed = move(helper,level,seed,"universe_seed");
        helper.assertTrue(seed.awakened && seed.grid.stored().equals(Beamline.flux(2048)),"Awakened charge survives a move");
        System.out.println("AWAKENING rounds=3 sent=12 paid=10 remaining="+sink.dense.input().coefficient()+" FE=10^2048 Q=10^2044");
    }
}
