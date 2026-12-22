package dev.extendedpowah;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class ResearchChecks {
    static void verify(GameTestHelper helper) {
        var player = GameTests.player(helper);
        var inventory = player.getInventory();
        inventory.clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BOOK));
        player.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(ExtendedPowah.ALLOY.get()));
        var menu = new ResearchMenu(77,inventory);
        menu.clickMenuButton(player,6);
        helper.assertTrue(!menu.clickMenuButton(player,26),"Branches must converge before focus");
        for (int i=0; i<ResearchMenu.TOPICS.size(); i++) {
            var topic = ResearchMenu.TOPICS.get(i);
            inventory.setItem(35,ItemBatch.stack(topic.goal()));
            menu.clickMenuButton(player,i);
            helper.assertTrue(menu.clickMenuButton(player,20+i) && !menu.clickMenuButton(player,20+i),
                    "One reward per topic: "+topic.id());
        }
        helper.assertTrue(ResearchMenu.progress(player)==2047 && ResearchMenu.progress(GameTests.player(helper))==0,
                "Progress belongs to the claimant");
    }
}
