package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import static dev.extendedpowah.Beamline.*;
import static dev.extendedpowah.TechnologyChecks.place;
import static java.math.BigInteger.*;

final class StellarChecks {
    private static BarrelBlockEntity barrel(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
        return (BarrelBlockEntity) level.getBlockEntity(pos);
    }

    private static void frame(ServerLevel level, BlockPos pos, Stellar plan, int signals) {
        int r = plan.radius;
        int bit = 1;
        for (int x : new int[]{-r, r}) for (int z : new int[]{-r, r}) {
            var center = pos.offset(x, 0, z);
            for (int i = -r / 2; i <= r / 2; i++)
                place(level, center.above(i), i == 0 ? "higgs_core" : "magnetic_coil_graviton");
            level.setBlockAndUpdate(center.east(), ((signals & bit) == 0 ? Blocks.AIR : Blocks.REDSTONE_BLOCK).defaultBlockState());
            bit <<= 1;
        }
    }

    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 168, 1));
        for (var id : java.util.List.of("resource_vault", "strata_drill", "matter_bus", "flavor_detector",
                "isotope_column", "neutron_compressor", "stellar_forge"))
            helper.assertTrue(GameTests.hasRecipe(helper, id), "Missing orb recipe " + id);

        verifyLedger(helper, pos.above(12));
        var vault = place(level, pos.east(2), "resource_vault");
        place(level, pos.east(), "matter_bus");
        place(level, pos.east().north(), "matter_bus");
        place(level, pos.east(2).north(), "matter_bus");
        place(level, pos.below(), "quark_core");
        var drill = place(level, pos, "strata_drill");
        var id = "minecraft:raw_iron";
        drill.sample = id;
        drill.grid.credit(Strata.QUARK.cost);
        helper.assertTrue(LineOperations.run(level, drill, false).status().equals("ready"), "Check a deposit");
        helper.assertTrue(vault.vault.take(id, LOT).signum() == 0, "Inspection must not produce resources");
        LineOperations.run(level, drill, true);
        helper.assertTrue(vault.vault.take(id, LOT).equals(TEN.pow(12)) && drill.grid.stored().equals(Flux.EMPTY),
                "The first drill must deliver a trillion items without a barrel");
        place(level, pos.below(), "pulsar_core");
        drill.grid.credit(Strata.PULSAR.cost);
        LineOperations.run(level, drill, true);
        helper.assertTrue(vault.vault.insert(new ItemStack(Items.DIAMOND), 9, false) == 9, "Mixed materials");
        var saved = vault.contents();
        level.setBlockAndUpdate(pos.east(2), Blocks.AIR.defaultBlockState());
        vault = place(level, pos.east(2), "resource_vault");
        vault.restore(saved);
        helper.assertTrue(vault.vault.take(id, BulkStock.LIMIT).equals(TEN.pow(28))
                && vault.vault.take("minecraft:diamond", LOT).equals(valueOf(9)), "A moved vault retains all stock");
        vault.vault.store(id, BulkStock.LIMIT, false);
        drill.grid.credit(Strata.PULSAR.cost);
        helper.assertTrue(LineOperations.run(level, drill, true).status().equals("full")
                && drill.grid.stored().equals(Strata.PULSAR.cost), "Do not pay when the vault is full");
        var input = barrel(level, pos.below());
        var output = barrel(level, pos.above());
        var origin = pos.north(14);
        var core = place(level, origin, "dirac_core");
        var feed = barrel(level, origin.below());
        var sample = barrel(level, origin.above());
        for (int i=1; i<=14; i++) place(level, origin.east(2).south(i-1), "matter_bus");
        place(level, origin.east(), "matter_bus");
        for (int x : new int[]{-2,2}) for (int z : new int[]{-2,2}) {
            if (x == 2 && z == 2) {
                for (int dz = 1; dz <= 3; dz++) place(level, origin.east(3).south(dz), "matter_bus");
            }
            var pillar = origin.offset(x,0,z);
            place(level, pillar, "higgs_core");
            place(level, pillar.above(), "magnetic_coil_graviton");
            place(level, pillar.below(), "magnetic_coil_graviton");
        }
        for (var processor : java.util.List.of("ae2:engineering_processor", "ae2:logic_processor")) {
            feed.setItem(0, ItemBatch.stack(new Part("photonic_lattice")));
            feed.setItem(1, ItemBatch.stack(new Part("phonon_crystal")));
            sample.setItem(0, MachineEntity.item(processor).getDefaultInstance());
            core.grid.credit(SYNTHESIS);
            var result = LineOperations.run(level, core, true);
            helper.assertTrue(result.status().equals("success") && feed.isEmpty() && sample.getItem(0).getCount() == 1
                    && core.grid.stored().equals(Flux.EMPTY), "Synthesize the processor lot into the production vault");
        }
        var intermediate = new java.util.HashMap<String, ItemStack>();
        for (var plan : java.util.List.of(Stellar.ISOTOPE, Stellar.NEUTRON, Stellar.PLASMA, Stellar.PULSAR)) {
            var recipe = plan.recipe;
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            var machine = place(level, pos, recipe.station.id);
            machine.grid.credit(recipe.cost);
            for (var part : recipe.inputs) {
                var stock = intermediate.get(part.id());
                input.setItem(recipe.inputs.indexOf(part), stock == null ? ItemBatch.stack(part) : stock.split(1));
            }
            frame(level, pos, plan, plan.mask ^ 1);
            for (var part : plan.parts) if (!part.item().startsWith("ae2:"))
                vault.vault.store(part.item(), part.amount().subtract(ONE), false);
            helper.assertTrue(LineOperations.run(level, machine, true).status().startsWith("field_")
                    && machine.delivery.plan() == null, "Wrong polarity must not pull inventory");
            frame(level, pos, plan, plan.mask);
            helper.assertTrue(LineOperations.run(level, machine, true).status().equals("awaiting")
                    && machine.grid.stored().equals(recipe.cost) && !input.isEmpty(), "Wait for actual materials");
            var state = machine.contents();
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            machine = place(level, pos, recipe.station.id);
            machine.restore(state);
            for (var part : plan.parts) {
                var deficit = part.item().startsWith("ae2:") ? ZERO : ONE;
                helper.assertTrue(machine.delivery.missing(part).equals(deficit)
                        && vault.vault.take(part.item(), LOT).equals(ZERO), "Preserve exact delivery after reload");
                vault.vault.store(part.item(), deficit, false);
            }
            for (int i=0; i<output.getContainerSize(); i++) output.setItem(i, new ItemStack(Items.STONE, 64));
            helper.assertTrue(LineOperations.run(level, machine, true).status().equals("full")
                    && !machine.delivery.complete(), "Stop before extracting more when output is full");
            output.clearContent();
            helper.assertTrue(LineOperations.run(level, machine, true).status().equals("success")
                    && machine.grid.stored().equals(Flux.EMPTY) && input.isEmpty() && machine.delivery.plan() == null,
                    "Pay once and consume the small batch");
            var product = recipe.outputs.getFirst();
            var result = output.removeItem(0, 64);
            helper.assertTrue(result.is(ItemBatch.stack(product).getItem()) && result.getCount() == product.count(),
                    "Missing stellar product " + product.id());
            intermediate.put(product.id(), result);
        }
        helper.assertTrue(intermediate.get("iron_isotope").isEmpty() && intermediate.get("neutron_lamella").isEmpty()
                && intermediate.get("quark_plasma").isEmpty(), "Both branches feed a single forge");
        core = place(level, pos, "pulsar_core");
        input.setItem(0, ItemBatch.stack(new Part("left_winding")));
        input.setItem(1, ItemBatch.stack(new Part("right_winding")));
        LineOperations.run(level, core, true);
        helper.assertTrue(core.grid.stored().equals(Beamline.flux(128)) && input.isEmpty(), "Pulsar ignition");
    }
    private static void verifyLedger(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var player = GameTests.player(helper);
        var home = player.position();
        player.setPos(pos.getCenter());
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        var vault = place(level, pos, "resource_vault");
        var id = "minecraft:diamond";
        var stock = BulkStock.LIMIT.subtract(java.math.BigInteger.ONE);
        vault.vault.store(id, stock, false);
        var menu = new VaultMenu(36, player.getInventory(), vault);
        helper.assertTrue(menu.key(0).equals(id) && menu.quantity(0).equals(stock),
                "The ledger preserves all forty digits of stock");
        int first = menu.button(0);
        helper.assertTrue(menu.clickMenuButton(player, first) && menu.selected().equals(id) && vault.sample.equals(id)
                && vault.vault.count(id).equals(stock), "Choosing an export never spends stock");
        helper.assertTrue(menu.clickMenuButton(player, 1) && !menu.clickMenuButton(player, first),
                "An old page cannot select a hidden product");
        helper.assertTrue(menu.clickMenuButton(player, 2) && vault.sample.isEmpty(), "Clear the export target");
        var seen = new java.util.HashSet<String>();
        for (int page = 0; page < VaultMenu.PAGES; page++) {
            for (int row = 0; row < VaultMenu.ROWS; row++) if (!menu.key(row).isEmpty()) seen.add(menu.key(row));
            menu.clickMenuButton(player, 1);
        }
        helper.assertTrue(seen.equals(BulkStock.ALLOWED), "Every supported material has a row");
        player.setPos(pos.above(12).getCenter());
        helper.assertTrue(!menu.clickMenuButton(player, 1), "No remote control of a vault");
        player.setPos(home);
    }
}
