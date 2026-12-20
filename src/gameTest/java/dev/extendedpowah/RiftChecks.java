package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

final class RiftChecks {
    static void verify(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(RiftKey.DESTINATION);
        helper.assertTrue(level != null, "Storm Rift was not loaded");
        var landing = RiftTravel.landing(level, BlockPos.ZERO);
        helper.assertTrue(landing != null && landing.getY() > 0, "No entry on the central island");
        helper.assertTrue(level.getBlockState(landing).isAir() && level.getBlockState(landing.above()).isAir(),
                "Landing needs two clear blocks");
        helper.assertTrue(GameTests.hasRecipe(helper, "rift_key"), "Missing key recipe");
        var ore = BlockPos.betweenClosedStream(-16, 20, -16, 15, 96, 15)
                .anyMatch(pos -> level.getBlockState(pos).is(ExtendedPowah.STORM_ORE.get()));
        helper.assertTrue(ore, "No mineable ore close to the landing");
    }
}
