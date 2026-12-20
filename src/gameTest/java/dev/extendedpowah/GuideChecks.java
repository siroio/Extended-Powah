package dev.extendedpowah;

import net.minecraft.gametest.framework.GameTestHelper;

final class GuideChecks {
    static void verify(GameTestHelper helper, int expected) {
        var pages = RecipeGuide.all();
        helper.assertTrue(pages.size() == expected && pages.stream().map(RecipeGuide::id).distinct().count() == expected,
                "Each assembly path, process, collision and orb recipe needs its own page");
        helper.assertTrue(pages.stream().allMatch(page -> !page.output().isEmpty() && !page.machines().isEmpty()
                && page.slots().stream().noneMatch(slot -> slot.stack().isEmpty())), "Missing guide ingredient");
        helper.assertTrue(pages.stream().filter(page -> page.parts().size() == 6).count() == 101, "Missing bulk quantities");
        helper.assertTrue(pages.stream().filter(page -> page.layers() > 0).count() == 64, "Missing phase requirement");
        helper.assertTrue(pages.stream().allMatch(page -> page.labels().stream().allMatch(label ->
                label.x() >= 0 && label.y() >= 0 && label.y() + 9 <= RecipeGuide.HEIGHT)), "Caption outside the guide");
        helper.assertTrue(pages.stream().filter(page -> page.id().startsWith("assembly/from_"))
                .count() == 5, "Every Nitro processor needs a direct Photon upgrade");
    }
}
