package dev.extendedpowah;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ExtendedPowah.ID)
@PrefixGameTestTemplate(false)
public final class GameTests {
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void quantumVacuum(GameTestHelper helper) {
        QuantumChecks.verify(helper);
    }

    static ItemStack assemble(GameTestHelper helper, CraftingRecipe recipe, CraftingInput input) {
        return recipe.assemble(input, helper.getLevel().registryAccess());
    }

    static boolean hasRecipe(GameTestHelper helper, String name) {
        return helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath(ExtendedPowah.ID, "energizing/" + name)).isPresent();
    }
}
