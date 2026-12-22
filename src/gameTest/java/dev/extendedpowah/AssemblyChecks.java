package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import static java.math.BigInteger.*;

final class AssemblyChecks {
    static void synchronize(ServerLevel level, BlockPos center, Technology.Spec spec) {
        synchronize(level, center, PhaseControl.program(spec, MachineEntity::hasItem));
    }

    static void synchronize(ServerLevel level, BlockPos center, java.util.List<PhaseControl.Layer> program) {
        var previous = PhaseControl.Signal.ZERO;
        int slot = 0;
        for (var layer : program) {
            var t = layer.target();
            int w = Math.floorMod(t.west() - 7 * t.north(), 16);
            int s = Math.floorMod(t.south() - 5 * w, 16);
            int e = Math.floorMod(t.east() - 3 * s, 16);
            int n = Math.floorMod(t.north() - 2 * e, 16);
            previous = new PhaseControl.Signal((n - previous.east()) & 15, (e - previous.south()) & 15,
                    (s - previous.west()) & 15, (w - previous.north()) & 15);
            var values = new int[]{previous.north(), previous.east(), previous.south(), previous.west()};
            int i = 0;
            for (var pos : java.util.List.of(center.north(2), center.east(2), center.south(2), center.west(2))) {
                level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
                var port = (BarrelBlockEntity) level.getBlockEntity(pos);
                port.setItem(slot, new ItemStack(MachineEntity.item(layer.item()), 1 + values[i++]));
            }
            slot++;
        }
    }

    static void load(BarrelBlockEntity barrel, Technology.Spec spec) {
        barrel.clearContent();
        int slot = 2;
        for (var part : new Fabrication(spec).parts()) {
            barrel.setItem(slot++, new ItemStack(MachineEntity.item(part.item()), 16));
        }
    }

    static void supply(Fabrication job) {
        for (var part : job.parts()) job.accept(part.item(), part.amount().subtract(job.stored(part.item())));
    }

    static void finish(GameTestHelper helper, MachineEntity machine, ServerPlayer player) {
        var job = machine.crafter.job;
        var level = helper.getLevel();
        helper.assertTrue(job != null && !job.ready() && machine.grid.stored().equals(Flux.EMPTY)
                && player.getMainHandItem().isEmpty(), "The initial payment starts the job but cannot finish it");
        for (var part : job.parts()) helper.assertTrue(job.stored(part.item()).equals(valueOf(16)), "Missing delivery " + part.item());
        machine.grid.credit(Flux.HIGGS);
        Assembly.tick(level, machine);
        helper.assertTrue(job.work() == 0 && !job.ready() && machine.grid.stored().equals(Flux.HIGGS),
                "No FE or quark supply can replace missing items");
        supply(job);
        Assembly.tick(level, machine);
        helper.assertTrue(job.ready() && machine.grid.spend(Flux.HIGGS), "Maximum tuning takes one tick after delivery");
        Assembly.operate(level, machine, player);
        helper.assertTrue(machine.crafter.job == null, "Manual collection must clear the output");
    }

    private static MachineEntity reload(ServerLevel level, MachineEntity machine) {
        var pos = machine.getBlockPos();
        var drop = Block.getDrops(machine.getBlockState(), level, pos, machine).getFirst();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        var restored = TechnologyChecks.place(level, pos, "assembly_matrix");
        restored.applyComponentsFromItemStack(drop);
        return restored;
    }

    private static void coils(ServerLevel level, BlockPos pos, String id) {
        for (var part : Assembly.FRAME) {
            if (part.kind() != AcceleratorLayout.Kind.COIL) continue;
            var block = Block.byItem(MachineEntity.item("extendedpowah:" + id));
            level.setBlockAndUpdate(pos.offset(part.x(), part.y(), part.z()), block.defaultBlockState());
        }
    }

    static MachineEntity prepare(GameTestHelper helper, MachineEntity machine, ServerPlayer player, BarrelBlockEntity barrel) {
        var level = helper.getLevel();
        var pos = machine.getBlockPos();
        player.getInventory().clearContent();
        var spec = Technology.byId("battery_gluon");
        load(barrel, spec);
        var battery = new ItemStack(MachineEntity.item(spec.input()));
        battery.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, Battery.write(battery, Flux.GAI.energy()));
        var catalyst = new ItemStack(MachineEntity.item(spec.catalyst()));
        player.setItemInHand(InteractionHand.MAIN_HAND, battery);
        player.setItemInHand(InteractionHand.OFF_HAND, catalyst);
        machine.grid = new PowerGrid(spec.cost(), ONE, 0);
        coils(level, pos, "magnetic_coil_photon");
        var corner = pos.offset(-3, 1, -3);
        level.setBlockAndUpdate(corner, ExtendedPowah.COIL.get().defaultBlockState());
        Assembly.operate(level, machine, player);
        helper.assertTrue(machine.crafter.job == null && barrel.getItem(2).getCount() == 16,
                "All eight coils must reach the required tier");
        coils(level, pos, "magnetic_coil_photon");
        barrel.setItem(26, new ItemStack(Items.DIRT));
        Assembly.operate(level, machine, player);
        var job = machine.crafter.job;
        helper.assertTrue(job != null && job.missing().signum() > 0 && barrel.getItem(2).isEmpty() && barrel.getItem(26).is(Items.DIRT),
                "Only matching ingredients should be removed");
        barrel.setItem(2, new ItemStack(Items.REDSTONE, 32));
        player.setShiftKeyDown(true);
        Assembly.operate(level, machine, player);
        player.setShiftKeyDown(false);
        helper.assertTrue(barrel.getItem(2).getCount() == 32, "Inspecting totals must not consume the next batch");
        var extra = new ItemStack(Items.REDSTONE, 64);
        player.setItemInHand(InteractionHand.MAIN_HAND, extra);
        var before = job.missing();
        Assembly.operate(level, machine, player);
        helper.assertTrue(extra.isEmpty() && before.subtract(job.missing()).equals(valueOf(64)), "Hand feed must count actual items");
        var amount = job.missing();
        level.setBlockAndUpdate(corner, Blocks.AIR.defaultBlockState());
        Assembly.tick(level, machine);
        helper.assertTrue(amount.equals(job.missing()), "Broken frame must pause");
        coils(level, pos, "magnetic_coil_photon");
        Assembly.tick(level, machine);
        helper.assertTrue(amount.subtract(job.missing()).equals(valueOf(32)) && barrel.getItem(2).isEmpty(),
                "Restoring the frame must consume only the barrel contents");
        machine = reload(level, machine);
        helper.assertTrue(job.missing().equals(machine.crafter.job.missing()), "Rebuilding the matrix must preserve material progress");
        var legacy = machine.contents();
        legacy.remove("matrixDelivered");
        legacy.putByteArray("matrix.minecraft:redstone", TEN.pow(15).toByteArray());
        var old = new AssemblyCrafter();
        old.load(legacy);
        helper.assertTrue(old.job.stored("minecraft:redstone").equals(valueOf(32)) && !old.job.ready(),
                "Only the guaranteed real inputs from pre-0.7 saves count");
        job = machine.crafter.job;
        supply(job);
        var alloy = new ItemStack(ExtendedPowah.ALLOY.get(), Fabrication.MAX_TUNING + 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, alloy);
        for (int i = 0; i < Fabrication.MAX_TUNING; i++) {
            machine.grid.credit(Fabrication.tuningCost(i));
            Assembly.operate(level, machine, player);
            helper.assertTrue(machine.crafter.tuning == i + 1 && machine.grid.stored().equals(Flux.EMPTY),
                    "Each upgrade has a separate price and must preserve the active job");
        }
        Assembly.operate(level, machine, player);
        helper.assertTrue(alloy.getCount() == 1 && machine.crafter.tuning == Fabrication.MAX_TUNING, "Max tuning must not waste alloy");
        player.getInventory().clearContent();
        Assembly.tick(level, machine);
        Assembly.tick(level, machine);
        helper.assertTrue(job.ready(), "Tuning must accelerate existing jobs");
        machine = reload(level, machine);
        helper.assertTrue(machine.crafter.job.ready() && machine.crafter.tuning == Fabrication.MAX_TUNING,
                "An unclaimed product and overclock must survive relocation");
        Assembly.operate(level, machine, player);
        helper.assertTrue(Battery.read(player.getMainHandItem()).equals(Flux.GAI.energy()) && machine.crafter.job == null,
                "The relocated product must retain its charge");
        coils(level, pos, "magnetic_coil_graviton");
        verifyAutomatic(helper, machine, barrel);
        ResonanceChecks.verify(helper, machine, player);
        coils(level, pos, "magnetic_coil_planck");
        return machine;
    }

    private static void verifyAutomatic(GameTestHelper helper, MachineEntity machine, BarrelBlockEntity barrel) {
        var level = helper.getLevel();
        var pos = machine.getBlockPos();
        var spec = Technology.byId("solar_panel_graviton");
        load(barrel, spec);
        barrel.setItem(0, new ItemStack(MachineEntity.item(spec.input())));
        barrel.setItem(1, new ItemStack(MachineEntity.item(spec.catalyst())));
        barrel.setItem(26, new ItemStack(Items.GLASS, 4));
        machine.grid = new PowerGrid(spec.cost(), ONE, 0);
        level.setBlockAndUpdate(pos.above(), Blocks.BARREL.defaultBlockState());
        var output = (BarrelBlockEntity) level.getBlockEntity(pos.above());
        Assembly.poll(level, machine);
        helper.assertTrue(machine.crafter.job == null, "Automatic input requires a redstone signal");
        level.setBlockAndUpdate(pos.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        synchronize(level, pos, spec);
        var control = (BarrelBlockEntity) level.getBlockEntity(pos.west(2));
        int layers = 5;
        helper.assertTrue(PhaseControl.program(spec, MachineEntity::hasItem).size() == layers,
                "All five Graviton dials must be checked on every installation");
        for (int slot = 0; slot < layers; slot++) {
            var dial = control.removeItemNoUpdate(slot);
            Assembly.poll(level, machine);
            helper.assertTrue(machine.crafter.job == null && !barrel.getItem(0).isEmpty()
                    && !barrel.getItem(1).isEmpty() && machine.grid.stored().equals(spec.cost()),
                    "Removing west dial " + slot + " must block payment");
            control.setItem(slot, dial);
        }
        var setting = control.getItem(0);
        Assembly.poll(level, machine);
        helper.assertTrue(machine.crafter.job != null && barrel.getItem(0).isEmpty() && barrel.getItem(1).isEmpty()
                && barrel.getItem(26).isEmpty() && machine.crafter.job.stored("minecraft:glass").equals(valueOf(20)), "Count each barrel slot once");
        supply(machine.crafter.job);
        control.setItem(0, setting.copyWithCount(17));
        Assembly.tick(level, machine);
        helper.assertTrue(machine.crafter.job.work() == 0 && machine.crafter.job.missing().signum() == 0,
                "A signal above 16 must pause work while retaining delivered materials");
        helper.assertTrue(machine.control.status.equals("phase"),"Panel reports an assembly phase mismatch");
        control.setItem(0, setting);
        for (int i = 0; i < output.getContainerSize(); i++) output.setItem(i, new ItemStack(Items.STONE, 64));
        Assembly.tick(level, machine);
        Assembly.tick(level, machine);
        helper.assertTrue(machine.crafter.job.ready() && output.getItem(0).is(Items.STONE), "Full output must keep the finished product");
        helper.assertTrue(machine.control.activeUntil > level.getGameTime() && machine.control.status.equals("full"),
                "Assembly activity and blocked delivery must both reach the panel");
        output.clearContent();
        Assembly.poll(level, machine);
        Assembly.poll(level, machine);
        helper.assertTrue(output.countItem(MachineEntity.item("extendedpowah:" + spec.id())) == 1 && machine.crafter.job == null,
                "Automatic collection must deliver exactly one product");
        output.clearContent();
        for (int batch = 0; batch < 2; batch++) {
            load(barrel, spec);
            barrel.setItem(0, new ItemStack(MachineEntity.item(spec.input())));
            barrel.setItem(1, new ItemStack(MachineEntity.item(spec.catalyst())));
            machine.grid.credit(spec.cost());
            if (batch == 0) {
                Assembly.poll(level, machine);
                supply(machine.crafter.job);
            }
        }
        var ticker = machine.block().getTicker(level, machine.getBlockState(), ExtendedPowah.MACHINE.get());
        ticker.tick(level, pos, machine.getBlockState(), machine);
        helper.assertTrue(machine.crafter.job != null && !machine.crafter.job.ready() && barrel.getItem(0).isEmpty(),
                "A stocked automatic matrix starts its next batch on the completion tick");
        supply(machine.crafter.job);
        ticker.tick(level, pos, machine.getBlockState(), machine);
        helper.assertTrue(output.countItem(MachineEntity.item("extendedpowah:" + spec.id())) == 2
                && machine.crafter.job == null && machine.grid.stored().equals(Flux.EMPTY), "Two fully stocked batches need two ticks");
        output.clearContent();
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState());
    }
}
