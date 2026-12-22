package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

final class AfterglowChecks {
    static void verify(GameTestHelper helper, ServerLevel sea) {
        var origin = new BlockPos(64,50,64);
        for (int i=0; i<64 && !Afterglow.beacon(sea.getSeed(),origin); i++) origin=origin.east(16);
        var center = origin.offset(8,0,8);
        var protectedPos = center.west();
        sea.setBlock(protectedPos.above(),Blocks.GOLD_BLOCK.defaultBlockState(),2);
        for (int y=1; y<=24; y++) sea.setBlock(center.above(y),Blocks.AIR.defaultBlockState(),2);
        Afterglow.shape(sea,origin);
        helper.assertTrue(sea.getBlockState(center.above(5)).is(Blocks.SEA_LANTERN)
                && sea.getBlockState(protectedPos.above()).is(Blocks.GOLD_BLOCK),"Crystal spire preserves construction");
        helper.assertTrue(Afterglow.rich(sea,center) && !Afterglow.rich(sea,BlockPos.ZERO)
                && QuantumTravel.landing(sea,BlockPos.ZERO)!=null,"Protected arrival and distant bonus");
        boolean varied=false;
        for(int x=0;x<128;x++) varied |= Afterglow.relief(123,x,0) != Afterglow.relief(456,x,0);
        helper.assertTrue(varied,"Valley profile varies by seed");
        var pos = center.east(5).above(30);
        sea.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
        var loom = TechnologyChecks.place(sea,pos,"star_loom");
        loom.inventory.input.setItem(0,ItemBatch.stack(new Beamline.Part("casimir_plate",4)));
        loom.inventory.input.setItem(1,ItemBatch.stack(new Beamline.Part("ve_lens")));
        loom.grid.credit(Beamline.flux(256));
        helper.assertTrue(StarLoom.run(sea,loom,true).status().equals("success")
                && loom.inventory.auxiliary.getItem(0).getCount()==16,"Double harvest at distant spires");
    }
}
