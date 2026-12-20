package dev.extendedpowah;

import com.mojang.authlib.GameProfile;
import mekanism.api.security.SecurityMode;
import mekanism.common.content.qio.QIODriveData;
import mekanism.common.content.qio.QIOFrequency;
import mekanism.common.tile.qio.TileEntityQIODriveArray;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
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

    static ServerPlayer player(GameTestHelper helper) {
        var level = helper.getLevel();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(java.util.UUID.randomUUID(), "assembly-test"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        NetworkRegistry.configureMockConnection(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    @GameTest(template = "empty")
    public static void recipeGuide(GameTestHelper helper) {
        var pages = RecipeGuide.all();
        helper.assertTrue(pages.size() == 236 && pages.stream().map(RecipeGuide::id).distinct().count() == 236,
                "Each assembly path, process, collision and orb recipe needs its own page");
        helper.assertTrue(pages.stream().allMatch(page -> !page.output().isEmpty() && !page.machines().isEmpty()
                && page.slots().stream().noneMatch(slot -> slot.stack().isEmpty())), "Missing guide ingredient");
        helper.assertTrue(pages.stream().filter(page -> page.parts().size() == 6).count() == 101, "Missing bulk quantities");
        helper.assertTrue(pages.stream().filter(page -> page.layers() > 0).count() == 64, "Missing phase requirement");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void optionalEquipment(GameTestHelper helper) {
        var mods = net.neoforged.fml.ModList.get();
        var manual = helper.getLevel().getRecipeManager().byKey(RecipeGuide.key("field_manual"));
        helper.assertTrue(manual.isPresent() == mods.isLoaded("patchouli"), "Manual must follow Patchouli availability");
        if (manual.isPresent()) {
            var book = manual.get().value().getResultItem(helper.getLevel().registryAccess());
            helper.assertTrue(book.is(MachineEntity.item("patchouli:guide_book")) && !book.getComponentsPatch().isEmpty(),
                    "Manual needs a book ID");
        }
        if (mods.isLoaded("curios")) CuriosChecks.verify(helper);
        helper.succeed();
    }

    private static final class CuriosChecks {
        static void verify(GameTestHelper helper) {
            var wearer = player(helper);
            var inventory = top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(wearer).orElseThrow();
            helper.assertTrue(!QuantumKey.shielded(wearer), "Empty slots must not block pulses");
            inventory.setEquippedCurio("charm", 0, MachineEntity.item("extendedpowah:quantum_key").getDefaultInstance());
            helper.assertTrue(QuantumKey.shielded(wearer), "Equipped key should protect the wearer");
            inventory.setEquippedCurio("charm", 0, ItemStack.EMPTY);
            helper.assertTrue(!QuantumKey.shielded(wearer), "Protection must end on removal");
        }
    }

    static void verifyStorage(GameTestHelper helper, net.minecraft.core.BlockPos pos) {
        var level = helper.getLevel();
        var block = net.minecraft.world.level.block.Block.byItem(MachineEntity.item("mekanism:qio_drive_array"));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        var holder = (TileEntityQIODriveArray) level.getBlockEntity(pos);
        holder.getDriveSlots().getFirst().setStack(new ItemStack(MachineEntity.item("mekanism:qio_drive_supermassive")));
        var frequency = new QIOFrequency("assembly", null, SecurityMode.PUBLIC);
        var drive = new QIODriveData.QIODriveKey(holder, 0);
        frequency.addDrive(drive);
        var storage = MachineEntity.qioStorage(frequency);
        var stack = new ItemStack(net.minecraft.world.item.Items.COPPER_INGOT);
        helper.assertTrue(storage.insert(stack, 10000, false) == 10000, "Cannot insert into QIO drive");
        helper.assertTrue(storage.extract(stack, 5000, true) == 5000 && frequency.getStored(stack) == 10000,
                "QIO simulation must not drain the drive");
        helper.assertTrue(storage.extract(stack, 7000, false) == 7000 && frequency.getStored(stack) == 3000,
                "Cannot overcount QIO withdrawal");
        helper.assertTrue(storage.extract(stack, Long.MAX_VALUE, false) == 3000 && frequency.getStored(stack) == 0,
                "QIO must stop at available stock");
        frequency.removeDrive(drive, true);
    }

    static ItemStack assemble(GameTestHelper helper, CraftingRecipe recipe, CraftingInput input) {
        return recipe.assemble(input, helper.getLevel().registryAccess());
    }

    static boolean hasRecipe(GameTestHelper helper, String name) {
        return helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath(ExtendedPowah.ID, "energizing/" + name)).isPresent();
    }
}
