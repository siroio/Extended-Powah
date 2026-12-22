package dev.extendedpowah;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

final class GuideChecks {
    private static void checkManual(GameTestHelper helper, ServerPlayer player) {
        var book = FieldManual.stack();
        var inventory = player.getInventory();
        if (!ModList.get().isLoaded("patchouli")) {
            helper.assertTrue(book.isEmpty(), "The optional guide must not be required to log in");
            return;
        }
        helper.assertTrue(!book.isEmpty() && book.is(MachineEntity.item("patchouli:guide_book"))
                && !book.getComponentsPatch().isEmpty(), "The creative tab needs the Extended Powah manual");
        int slot = inventory.findSlotMatchingItem(book);
        helper.assertTrue(slot >= 0, "The first login must grant the field manual");
        inventory.setItem(slot, ItemStack.EMPTY);
        FieldManual.deliver(player);
        helper.assertTrue(!inventory.contains(book), "Discarding the book must not grant another on login");

        var data = player.getPersistentData();
        data.remove(Player.PERSISTED_NBT_TAG);
        for (int i = 0; i < 36; i++) inventory.setItem(i, new ItemStack(Items.STONE));
        FieldManual.deliver(player);
        for (int i = 0; i < 36; i++)
            helper.assertTrue(inventory.getItem(i).is(Items.STONE), "Login may not displace an existing item");
        inventory.setItem(8, ItemStack.EMPTY);
        FieldManual.deliver(player);
        helper.assertTrue(inventory.findSlotMatchingItem(book) == 8, "A full inventory must defer the award");
        data.remove(Player.PERSISTED_NBT_TAG);
        inventory.setItem(7, ItemStack.EMPTY);
        FieldManual.deliver(player);
        helper.assertTrue(inventory.getItem(7).isEmpty(), "A crafted copy must count as the first manual");
        inventory.clearContent();
    }

    static void checkCharm(GameTestHelper helper) {
        var wearer = GameTests.player(helper);
        checkManual(helper, wearer);
        var inventory = top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(wearer).orElseThrow();
        helper.assertTrue(!PhotonPulse.shielded(wearer), "Empty slots must not block pulses");
        inventory.setEquippedCurio("charm", 0, MachineEntity.item("extendedpowah:quantum_key").getDefaultInstance());
        helper.assertTrue(PhotonPulse.shielded(wearer), "Equipped key should protect the wearer");
        inventory.setEquippedCurio("charm", 0, net.minecraft.world.item.ItemStack.EMPTY);
        helper.assertTrue(!PhotonPulse.shielded(wearer), "Protection must end on removal");
    }

    static void verify(GameTestHelper helper, int expected) {
        for (var mod : java.util.List.of("architectury", "geckolib", "curios"))
            helper.assertTrue(net.neoforged.fml.ModList.get().isLoaded(mod), "Required mod missing " + mod);
        var pages = RecipeGuide.all();
        helper.assertTrue(pages.stream().filter(page -> page.id().startsWith("extract/")).count() == Extraction.POOL.size()
                && pages.stream().filter(page -> page.id().startsWith("amplify/")).count() == Extraction.ROUTES.size()
                && pages.stream().filter(page -> page.id().startsWith("powder/")).count() == 10,
                "Raw materials, refined products and dust routes are separately searchable");
        var split = pages.stream().filter(page -> page.id().equals("beamline/separate")).findFirst().orElseThrow();
        helper.assertTrue(split.slots().stream().filter(slot -> slot.role() == RecipeGuide.Role.OUTPUT).count() == 3,
                "The viewer must expose both bunches and the spent cartridge");
        helper.assertTrue(pages.stream().filter(page -> page.id().startsWith("synthesis/")).count() == 16,
                "All synthesis samples need a lookup page");
        helper.assertTrue(pages.stream().filter(page -> page.id().startsWith("strata/")).count() == 26,
                "Every resource sample needs an acquisition route");
        helper.assertTrue(pages.stream().filter(page -> page.parts().size() == 3).count() == 4,
                "All four stellar loads must list the inventory quantities");
        helper.assertTrue(pages.stream().filter(page -> page.id().startsWith("beamline/")).count() == 43,
                "Each optical and recycling step must be visible");
        helper.assertTrue(pages.stream().filter(page -> page.id().startsWith("cosmos/")).count() == 3,
                "All spacetime programs must be searchable");
        expected += 17 * 6 - 16;
        helper.assertTrue(pages.size() == expected && pages.stream().map(RecipeGuide::id).distinct().count() == expected,
                "Each assembly path, process, collision and orb recipe needs its own page");
        helper.assertTrue(pages.stream().allMatch(page -> !page.output().isEmpty() && !page.machines().isEmpty()
                && page.slots().stream().noneMatch(slot -> slot.stack().isEmpty())), "Missing guide ingredient");
        helper.assertTrue(pages.stream().filter(page -> page.parts().size() == 6).count() == 206, "Missing bulk quantities");
        helper.assertTrue(pages.stream().filter(page -> page.layers() > 0).count() == 170, "Missing phase requirement");
        helper.assertTrue(pages.stream().filter(page -> page.parts().size() == 4).count() == 6,
                "Five seed runs and the universe must list all four real bulk charges");
        for (var id : java.util.List.of("axion", "neutralino", "gravitino", "inflaton", "planck")) {
            var page = pages.stream().filter(p -> p.id().equals("beamline/" + id)).findFirst().orElseThrow();
            helper.assertTrue(page.slots().stream().filter(s -> s.role() == RecipeGuide.Role.OUTPUT).count() == 2,
                    "The trace and main product must both be searchable for " + id);
        }
        var resonance = pages.stream().filter(page -> page.id().equals("assembly/vacuum_resonator")).findFirst().orElseThrow();
        helper.assertTrue(resonance.inputs().size() == 2 && resonance.layers() == 5 && resonance.coil() == 5
                && resonance.slots().stream().anyMatch(slot -> slot.role() == RecipeGuide.Role.MACHINE
                && slot.stack().is(MachineEntity.item("extendedpowah:energy_cell_graviton")) && slot.stack().getCount() == 4),
                "The recipe guide must distinguish both consumed traps from the four reusable cells");
        helper.assertTrue(pages.stream().allMatch(page -> page.labels().stream().allMatch(label ->
                label.x() >= 0 && label.y() >= 0 && label.y() + 9 <= RecipeGuide.HEIGHT)), "Caption outside the guide");
        helper.assertTrue(pages.stream().filter(page -> page.id().startsWith("assembly/from_"))
                .count() == 16, "Five processors and eleven gear lines need Nitro to Photon upgrades");
    }
}
