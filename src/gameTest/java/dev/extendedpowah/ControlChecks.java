package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.math.BigInteger;
import static dev.extendedpowah.TechnologyChecks.place;

final class ControlChecks {
    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = GameTests.player(helper);
        var pos = helper.absolutePos(new BlockPos(1,214,1));
        player.setPos(pos.getCenter().add(0,1,0));
        var anchor = place(level,pos,"impact_crusher_photon");
        var other = place(level,pos.east(),"assembly_matrix");
        var privateNode = place(level,pos.west(),"resource_vault");
        var owner = player.getUUID().toString();
        anchor.control.owner = other.control.owner = owner;
        privateNode.control.owner = java.util.UUID.randomUUID().toString();
        anchor.control.mode = 3;
        anchor.grid.credit(new Flux(BigInteger.TEN.pow(9), BigInteger.ZERO));
        anchor.inventory.input.setItem(0,new ItemStack(Items.RAW_IRON,16));
        anchor.tick(level);
        other.control.run(level,other,true);
        Assembly.poll(level,other);
        long tick = level.getGameTime();
        helper.assertTrue(anchor.control.state(tick)==1 && anchor.grid.consumed.signum()>0
                && other.control.state(tick)==2,"Real processing and empty assembly appear in separate groups");
        var menu = new ControlMenu(85,player.getInventory(),anchor);
        helper.assertTrue(menu.data.get(70)==1 && menu.data.get(71)==1 && menu.data.get(95)>0
                && menu.data.get(10)==2,"Only accessible machines contribute to totals");
        menu.clickMenuButton(player,15);
        helper.assertTrue(!anchor.control.run(level,anchor,true) && other.control.override==1
                && privateNode.control.override==0,"Stop cannot change a different owner's machine");
        menu.clickMenuButton(player,14);
        helper.assertTrue(anchor.control.run(level,anchor,false),"Temporary start overrides the rule");
        menu.clickMenuButton(player,19);
        helper.assertTrue(anchor.control.mode==3 && anchor.control.override==0 && other.control.mode==0
                && other.control.override==0,"Restore all original rules");
        other.control.owner = privateNode.control.owner;
        menu.clickMenuButton(player,15);
        helper.assertTrue(other.control.override==0,"Recheck ownership on every operation");
        var far = pos.offset(160000,0,0);
        var unloaded = new MachineEntity(far,anchor.getBlockState());
        unloaded.setLevel(level);
        helper.assertTrue(!unloaded.control.allowed(player,unloaded) && unloaded.control.read(level,unloaded)==null,
                "A detached target must not be probed or controlled");
        helper.assertTrue(!level.isLoaded(far) && ResourceVault.find(level,far)==null && !level.isLoaded(far),
                "Absent chunks remain unloaded");
        player.setPos(pos.getCenter().add(20,0,0));
        helper.assertTrue(!menu.clickMenuButton(player,14) && anchor.control.override==1,"Invalid anchor distance");
    }
}
