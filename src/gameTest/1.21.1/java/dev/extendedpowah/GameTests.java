package dev.extendedpowah;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ExtendedPowah.ID)
@PrefixGameTestTemplate(false)
public final class GameTests {
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void quantumVacuum(GameTestHelper helper) {
        QuantumChecks.verify(helper);
        helper.succeed();
    }

    static boolean hasRecipe(GameTestHelper helper, String name) {
        return helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath(ExtendedPowah.ID, "energizing/" + name)).isPresent();
    }
}
