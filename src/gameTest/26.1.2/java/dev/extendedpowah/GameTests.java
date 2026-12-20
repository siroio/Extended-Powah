package dev.extendedpowah;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = ExtendedPowah.ID)
public final class GameTests {
    private static final Identifier NAME = Identifier.fromNamespaceAndPath(ExtendedPowah.ID, "quantum_vacuum");

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, NAME, () -> helper -> {
            QuantumChecks.verify(helper);
        });
    }

    @SubscribeEvent
    public static void tests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(NAME);
        var empty = Identifier.fromNamespaceAndPath(ExtendedPowah.ID, "empty");
        event.registerTest(NAME, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, NAME),
                new TestData<>(environment, empty, 200, 0, true)));
    }

    static net.minecraft.server.level.ServerPlayer player(GameTestHelper helper) {
        return helper.makeMockServerPlayerInLevel();
    }

    static void verifyStorage(GameTestHelper helper, net.minecraft.core.BlockPos pos) {
        GuideChecks.verify(helper, 232);
        helper.assertTrue(MachineEntity.qio(helper.getLevel(), pos, "mekanism:qio_dashboard") == null,
                "Absent QIO must never supply any material");
    }

    static ItemStack assemble(GameTestHelper helper, CraftingRecipe recipe, CraftingInput input) {
        return recipe.assemble(input);
    }

    static boolean hasRecipe(GameTestHelper helper, String name) {
        var id = Identifier.fromNamespaceAndPath(ExtendedPowah.ID, "energizing/" + name);
        return helper.getLevel().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id)).isPresent();
    }
}
