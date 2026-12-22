package dev.extendedpowah;

import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

final class ResonanceChecks {
    static void verify(GameTestHelper helper, MachineEntity matrix, ServerPlayer player) {
        var level = helper.getLevel();
        var center = matrix.getBlockPos();
        var cells = new ArrayList<MachineEntity>();
        for (var dir : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            var cell = TechnologyChecks.place(level, center.relative(dir, 4), "energy_cell_graviton");
            cell.grid.credit(Flux.POLARIZATION);
            cells.add(cell);
        }
        var item = MachineEntity.item("extendedpowah:vacuum_resonator");
        var before = player.getInventory().countItem(item);
        var proton = MachineEntity.item("extendedpowah:antiproton_trap").getDefaultInstance();
        var positron = MachineEntity.item("extendedpowah:positron_trap").getDefaultInstance();
        player.setItemInHand(InteractionHand.MAIN_HAND, proton);
        player.setItemInHand(InteractionHand.OFF_HAND, positron);
        var initial = PhaseControl.resonance(new PhaseControl.Signal(4,4,4,4), MachineEntity::hasItem);
        AssemblyChecks.synchronize(level, center, initial);
        Assembly.operate(level, matrix, player);
        helper.assertTrue(!proton.isEmpty() && !positron.isEmpty()
                && cells.stream().allMatch(cell -> cell.grid.stored().equals(Flux.POLARIZATION)),
                "An unpowered matrix must leave every trap and every cell intact");
        matrix.grid.credit(Flux.POLARIZATION);
        var surplus = new Flux(Flux.POLARIZATION.energy(), BigInteger.ZERO);
        cells.getLast().grid.credit(surplus);
        Assembly.operate(level, matrix, player);
        helper.assertTrue(!proton.isEmpty() && !positron.isEmpty() && matrix.grid.stored().equals(Flux.POLARIZATION),
                "An altered charge must require recalibration before spending");
        AssemblyChecks.synchronize(level, center, PhaseControl.resonance(new PhaseControl.Signal(4,4,4,5), MachineEntity::hasItem));
        Assembly.operate(level, matrix, player);
        helper.assertTrue(proton.isEmpty() && positron.isEmpty() && player.getInventory().countItem(item) == before + 1,
                "Two complementary traps produce exactly one resonator");
        helper.assertTrue(matrix.grid.stored().equals(Flux.EMPTY) && cells.getLast().grid.stored().equals(surplus)
                && cells.subList(0, 3).stream().allMatch(cell -> cell.grid.stored().equals(Flux.EMPTY)), "Pay exactly five pulses");
        var lower = (net.minecraft.world.level.block.entity.BarrelBlockEntity) level.getBlockEntity(center.below());
        level.setBlockAndUpdate(center.above(), Blocks.BARREL.defaultBlockState());
        var upper = (net.minecraft.world.level.block.entity.BarrelBlockEntity) level.getBlockEntity(center.above());
        level.setBlockAndUpdate(center.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        lower.setItem(0, new ItemStack(ExtendedPowah.ANTIPROTON.get(), 2));
        lower.setItem(1, new ItemStack(ExtendedPowah.POSITRON.get(), 2));
        matrix.grid.credit(Flux.POLARIZATION);
        cells.forEach(cell -> cell.grid.credit(Flux.POLARIZATION));
        for (int slot = 0; slot < upper.getContainerSize(); slot++) upper.setItem(slot, new ItemStack(Items.STONE, 64));
        Assembly.poll(level, matrix);
        helper.assertTrue(matrix.grid.stored().equals(Flux.POLARIZATION) && lower.getItem(0).getCount() == 2,
                "A blocked output cannot drain a synchronized matrix");
        upper.clearContent();
        Assembly.poll(level, matrix);
        Assembly.poll(level, matrix);
        helper.assertTrue(upper.countItem(item) == 1 && lower.getItem(0).getCount() == 1 && lower.getItem(1).getCount() == 1
                && matrix.grid.stored().equals(Flux.EMPTY) && cells.getLast().grid.stored().equals(surplus),
                "A powered matrix must assemble one resonator per synchronized refill");
        lower.clearContent();
        upper.clearContent();
        level.setBlockAndUpdate(center.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(center.east(), Blocks.AIR.defaultBlockState());
        for (var cell : cells) level.setBlockAndUpdate(cell.getBlockPos(), Blocks.AIR.defaultBlockState());

        var position = center.above(5);
        var mill = TechnologyChecks.place(level, position, "rolling_mill_graviton");
        var upgrade = new ItemStack(item);
        helper.assertTrue(Resonator.install(mill, player, upgrade) && upgrade.isEmpty() && mill.resonant,
                "A resonator must be installed once");
        var spare = new ItemStack(item);
        helper.assertTrue(!Resonator.install(mill, player, spare) && !spare.isEmpty(), "Duplicate upgrades cannot be spent");
        var saved = mill.contents();
        mill.resonant = false;
        mill.loadState(saved);
        helper.assertTrue(mill.resonant, "Moving a machine must preserve the installed resonator");
        var buffer = new MaterialStorage() {
            BigInteger inputs = BigInteger.ZERO, outputs = BigInteger.ZERO;
            public long extract(ItemStack stack, long count, boolean simulate) {
                if (!simulate) inputs = inputs.add(BigInteger.valueOf(count));
                return count;
            }
            public long insert(ItemStack stack, long count, boolean simulate) {
                if (!simulate) outputs = outputs.add(BigInteger.valueOf(count));
                return count;
            }
        };
        mill.grid.setEnergy(BigInteger.TEN.pow(180));
        mill.factory.process(mill, buffer, new ItemStack(Items.COPPER_INGOT),
                new ItemStack(MachineEntity.item("extendedpowah:copper_foil"), 2));
        var count = BigInteger.valueOf(Long.MAX_VALUE / 2).multiply(BigInteger.valueOf(16));
        helper.assertTrue(buffer.inputs.equals(count) && buffer.outputs.equals(count.multiply(BigInteger.TWO))
                && mill.grid.stored().energy().equals(BigInteger.TEN.pow(180).subtract(Throughput.cost(Industry.fee("rolling_mill"), count))),
                "Sixteen full transfers must conserve materials and energy beyond a signed long");
        var partial = BigInteger.valueOf(Long.MAX_VALUE / 2).add(BigInteger.valueOf(65));
        mill.grid.setEnergy(Throughput.cost(Industry.fee("rolling_mill"), partial));
        mill.factory.process(mill, buffer, new ItemStack(Items.COPPER_INGOT),
                new ItemStack(MachineEntity.item("extendedpowah:copper_foil"), 2));
        helper.assertTrue(buffer.inputs.equals(count.add(partial)) && buffer.outputs.equals(buffer.inputs.shiftLeft(1))
                && mill.grid.stored().equals(Flux.EMPTY), "Second pass shares the first pass budget and rate");
        Resonator.remove(mill, player);
        Resonator.remove(mill, player);
        helper.assertTrue(!mill.resonant && player.getInventory().countItem(item) == before + 2, "Uninstalling returns the device");
        var generator = TechnologyChecks.place(level, position, "furnator_graviton");
        generator.fuel = 2;
        Generator.produce(level, generator);
        var regular = generator.grid.stored();
        generator.grid.spend(regular);
        Resonator.install(generator, player, spare);
        Generator.produce(level, generator);
        helper.assertTrue(generator.grid.stored().equals(regular.times(BigInteger.TEN.pow(24))),
                "Running generation must gain 24 orders of magnitude");
        level.setBlockAndUpdate(position, Blocks.AIR.defaultBlockState());
    }
}
