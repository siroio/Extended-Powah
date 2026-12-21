package dev.extendedpowah;

import com.mojang.authlib.GameProfile;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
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

    static void tickFluid(GameTestHelper helper, net.minecraft.core.BlockPos pos) {
        var level = helper.getLevel();
        level.getFluidState(pos).tick(level, pos, level.getBlockState(pos));
    }

    static ServerPlayer player(GameTestHelper helper) {
        var level = helper.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(java.util.UUID.randomUUID(), "assembly-test"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND) {
            @Override public boolean isMemoryConnection() { return true; }
        };
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    static void verifyStorage(GameTestHelper helper, net.minecraft.core.BlockPos pos) {
        GuideChecks.verify(helper, 705);
        GuideChecks.checkCharm(helper);
        var manual = helper.getLevel().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, ModIds.key("field_manual")));
        helper.assertTrue(manual.isPresent() == net.neoforged.fml.ModList.get().isLoaded("patchouli"),
                "Manual must follow Patchouli availability");
        helper.assertTrue(MachineEntity.qio(helper.getLevel(), pos, "mekanism:qio_dashboard") == null,
                "Absent QIO must never supply any material");
    }

    static ItemStack assemble(GameTestHelper helper, CraftingRecipe recipe, CraftingInput input) {
        return recipe.assemble(input);
    }

    static boolean hasRecipe(GameTestHelper helper, String name) {
        return hasRecipeId(helper, "energizing/" + name);
    }

    static boolean hasRecipeId(GameTestHelper helper, String name) {
        var id = Identifier.fromNamespaceAndPath(ExtendedPowah.ID, name);
        return helper.getLevel().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id)).isPresent();
    }
}
