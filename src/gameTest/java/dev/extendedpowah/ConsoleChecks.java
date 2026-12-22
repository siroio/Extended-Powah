package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.math.BigInteger;

import static dev.extendedpowah.TechnologyChecks.place;

final class ConsoleChecks {
    static void matrix(GameTestHelper helper, MachineEntity matrix, net.minecraft.server.level.ServerPlayer player) {
        var level = helper.getLevel();
        var center = matrix.getBlockPos();
        var original = player.position();
        player.setPos(center.getCenter().add(0, 1, 0));
        level.setBlockAndUpdate(center.below(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        var spec = Technology.byId("energy_cell_planck");
        AssemblyChecks.synchronize(level, center, spec);
        for (var side : PhaseStation.SIDES) {
            var pos = center.relative(side, 2);
            var old = (net.minecraft.world.Container) level.getBlockEntity(pos);
            var saved = new ItemStack[5];
            for (int i = 0; i < saved.length; i++) saved[i] = old.removeItemNoUpdate(i);
            var stand = place(level, pos, "phase_pedestal");
            for (int i = 0; i < saved.length; i++) stand.inventory.auxiliary.setItem(i, saved[i]);
        }
        var north = PhaseStation.projector(level, center, Direction.NORTH);
        var east = PhaseStation.projector(level, center, Direction.EAST);
        north.inventory.setItem(0, new ItemStack(MachineEntity.item(spec.input())));
        east.inventory.setItem(0, new ItemStack(MachineEntity.item(spec.catalyst())));
        matrix.grid = new PowerGrid(spec.cost(), BigInteger.ONE, 0);
        var menu = new ConsoleMenu(9, player.getInventory(), matrix);
        helper.assertTrue(!menu.getSlot(9).mayPlace(new ItemStack(Items.DIRT))
                && !menu.getSlot(12).mayPickup(player) && menu.quickMoveStack(player, 12).isEmpty(),
                "Projected stacks are read-only and output slots reject insertions");
        helper.assertTrue(!menu.clickMenuButton(player, 1) && menu.clickMenuButton(player, 0)
                && matrix.crafter.job != null && matrix.grid.stored().equals(Flux.EMPTY)
                && north.inventory.input.isEmpty() && east.inventory.input.isEmpty(),
                "The start button consumes both projections only with all five rows synchronized");
        AssemblyChecks.supply(matrix.crafter.job);
        Assembly.tick(level, matrix);
        helper.assertTrue(menu.getSlot(9).getItem().is(MachineEntity.item("extendedpowah:energy_cell_planck"))
                && !menu.quickMoveStack(player, 9).isEmpty() && menu.getSlot(9).getItem().isEmpty(),
                "A finished Planck product can be shift-clicked out of the matrix");
        player.setPos(center.getCenter().add(12, 0, 0));
        helper.assertTrue(!menu.stillValid(player) && !menu.clickMenuButton(player, 0), "Remote button press rejected");
        var splitter = place(level, center.above(5), "beam_splitter");
        splitter.grid.credit(Beamline.GENERATION);
        player.setPos(splitter.getBlockPos().getCenter().add(0, 1, 0));
        var screen = new ConsoleMenu(10, player.getInventory(), splitter);
        helper.assertTrue(screen.clickMenuButton(player, 1) && screen.readings.get(11) == 2
                && splitter.grid.stored().equals(Beamline.GENERATION),
                "Optical diagnostics locate the missing prism without firing the beam");
        player.setPos(original);
    }

    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var center = helper.absolutePos(new BlockPos(2, 201, 2));
        var machine = place(level, center, "quantum_laminator");
        for (int x : new int[]{-2, 2}) for (int z : new int[]{-2, 2}) for (int y = -1; y <= 1; y++)
            place(level, center.offset(x, y, z), y == 0 ? "higgs_core" : "magnetic_coil_graviton");
        var recipe = Beamline.Process.CORE;
        var stands = new MachineEntity[4];
        for (int i = 0; i < 4; i++) {
            var stand = place(level, center.relative(PhaseStation.SIDES.get(i), 2), "phase_pedestal");
            stands[i] = stand;
            stand.inventory.setItem(0, ItemBatch.stack(recipe.inputs.get(i)));
            stand.inventory.auxiliary.setItem(4, new ItemStack(Items.AMETHYST_SHARD, 13));
            helper.assertTrue(stand.inventory.getSlotsForFace(Direction.UP).length == 1
                    && !stand.inventory.canTakeItemThroughFace(0, stand.inventory.getItem(0), Direction.DOWN),
                    "Automation cannot extract a projected ingredient or access the phase settings");
        }
        machine.grid.credit(recipe.cost);
        var output = machine.inventory.auxiliary;
        for (int i = 0; i < output.getContainerSize(); i++) output.setItem(i, new ItemStack(Items.STONE, 64));
        helper.assertTrue(LineOperations.run(level, machine, true).status().equals("full")
                && machine.grid.stored().equals(recipe.cost), "Full output must not spend energy");
        output.clearContent();
        helper.assertTrue(LineOperations.run(level, machine, false).status().equals("ready")
                && output.isEmpty(), "Preview cannot commit a batch");
        helper.assertTrue(LineOperations.run(level, machine, true).status().equals("success")
                && machine.grid.stored().equals(Flux.EMPTY) && output.getItem(0).is(MachineEntity.item("extendedpowah:dirac_core")),
                "Four separate projections must make one Dirac core without external containers");
        for (var stand : stands)
            helper.assertTrue(stand.inventory.input.isEmpty() && stand.inventory.auxiliary.getItem(4).getCount() == 13,
                    "Assembly must consume the projected stack and keep all phase settings");
        var named = new ItemStack(Items.DIAMOND, 17);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("test"));
        machine.inventory.setItem(2, named);
        var state = machine.getBlockState();
        var saved = machine.saveWithFullMetadata(level.registryAccess());
        var reloaded = (MachineEntity) BlockEntity.loadStatic(center, state, saved, level.registryAccess());
        var drop = Block.getDrops(state, level, center, machine).getFirst();
        var placed = new MachineEntity(center, state);
        placed.applyComponentsFromItemStack(drop);
        for (var target : new MachineEntity[]{reloaded, placed}) {
            helper.assertTrue(ItemStack.matches(target.inventory.getItem(2), named)
                    && ItemStack.matches(target.inventory.auxiliary.getItem(0), output.getItem(0))
                    && !target.inventory.canPlaceItem(0, drop), "World saves and drops preserve components without nesting");
        }
        var factory = place(level, center.above(5), "impact_crusher_photon");
        factory.inventory.input.setItem(0, new ItemStack(Items.RAW_IRON));
        factory.grid.credit(Flux.HIGGS);
        factory.factory.tick(level, factory);
        helper.assertTrue(factory.inventory.input.isEmpty() && !factory.inventory.auxiliary.isEmpty(),
                "A local factory processes ore without a separate container");
        var planck = place(level, center.above(6), "impact_crusher_planck");
        var vault = place(level, planck.getBlockPos().east(), "resource_vault").vault;
        var amount = BigInteger.TEN.pow(33);
        var bill = Throughput.cost(Industry.fee("impact_crusher"), amount);
        var ore = new ItemStack(Items.RAW_IRON);
        var dust = new ItemStack(MachineEntity.item("extendedpowah:iron_dust"), 2);
        vault.store("minecraft:raw_iron", amount, false);
        planck.grid.setEnergy(bill);
        planck.factory.process(planck, vault, ore, dust);
        helper.assertTrue(planck.grid.stored().equals(Flux.EMPTY) && vault.take("minecraft:raw_iron", amount).signum() == 0
                && vault.take("extendedpowah:iron_dust", amount.shiftLeft(1)).equals(amount.shiftLeft(1)),
                "Planck factories debit and deliver a complete 10^33 batch in one vault transaction");
        planck.resonant = true;
        var boosted = amount.shiftLeft(4);
        var peak = Throughput.cost(Industry.fee("impact_crusher"), boosted);
        helper.assertTrue(Factory.peak(planck).equals(peak), "Resonant peak matches the vault limit");
        vault.store("minecraft:raw_iron", boosted, false);
        planck.grid.setEnergy(peak.subtract(BigInteger.ONE));
        planck.factory.process(planck, vault, ore, dust);
        var residue = BigInteger.TEN.pow(390).multiply(BigInteger.valueOf(4000)).subtract(BigInteger.ONE);
        helper.assertTrue(planck.grid.stored().energy().equals(residue)
                && vault.count("minecraft:raw_iron").equals(BigInteger.ONE)
                && vault.take("extendedpowah:iron_dust", BulkStock.LIMIT).equals(boosted.subtract(BigInteger.ONE).shiftLeft(1)),
                "The last resonant input costs the full marginal rate");
        vault.take("minecraft:raw_iron", BulkStock.LIMIT);
        planck.resonant = false;
        planck.grid.setEnergy(BigInteger.ZERO);
        var job = new Fabrication(Technology.byId("energy_cell_planck"));
        for (var part : job.parts()) vault.store(part.item(), part.amount(), false);
        helper.assertTrue(AssemblyFeed.withdraw(level, planck.getBlockPos(), job) && job.missing().signum() == 0,
                "The matrix can draw every paid item from a vault beyond signed long range");
        for (var part : job.parts()) helper.assertTrue(vault.take(part.item(), amount).signum() == 0,
                "Real vault stock is exhausted after the matrix withdraws all six ingredients");
        var core = place(level, center.above(8), "dirac_core");
        helper.assertTrue(core.emitting(), "The core starts in generator mode");
        core.inventory.auxiliary.setItem(0, new ItemStack(Items.IRON_INGOT));
        helper.assertTrue(!core.emitting(), "Inserting a dedicated sample switches to synthesis");
    }
}
