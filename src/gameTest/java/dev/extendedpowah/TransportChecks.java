package dev.extendedpowah;

import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.parts.automation.ForgeExternalStorageStrategy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import static appeng.api.config.Actionable.MODULATE;
import static appeng.api.config.Actionable.SIMULATE;
import static dev.extendedpowah.TechnologyChecks.place;
import static dev.extendedpowah.TransportProbe.fluid;
import static dev.extendedpowah.TransportProbe.items;
import static java.math.BigInteger.*;

final class TransportChecks {
    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(2, 295, 2));
        for (var pos : BlockPos.betweenClosed(origin.offset(-1, -1, -1), origin.offset(6, 5, 10)))
            if (!level.getBlockState(pos).isAir()) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());

        PipezChecks.verify(helper);
        storageBus(helper, origin.above(4));
        externalStorage(helper, origin.above(4).south(6));
        var vault = place(level, origin.east(2), "resource_vault");
        String id = "minecraft:raw_iron";
        var iron = new ItemStack(Items.RAW_IRON, 64);
        var store = vault.getBlockPos();
        helper.assertTrue(items(level, store, iron, false, true) == 64 && vault.vault.count(id).equals(ZERO),
                "An external item port can simulate a deposit without changing the vault");
        helper.assertTrue(items(level, store, iron, false, false) == 64 && vault.vault.count(id).equals(valueOf(64))
                && items(level, store, iron, true, false) == 0, "Unselected stock cannot be extracted");
        var named = iron.copy();
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Test"));
        helper.assertTrue(items(level, store, named, false, false) == 0
                && items(level, store, new ItemStack(Items.DIAMOND_SWORD), false, false) == 0,
                "The vault never strips components or accepts unsupported items");
        vault.sample = id;
        helper.assertTrue(items(level, store, iron, true, true) == 64 && vault.vault.count(id).equals(valueOf(64)),
                "A simulated withdrawal leaves the selected stock intact");
        vault.control.reserve = 2;
        TransportProbe.reserve(helper,vault);
        place(level, origin, "item_pipe_photon");
        place(level, origin.east(), "universal_pipe_graviton");
        for (var port : java.util.List.of(store, origin, origin.east())) {
            vault.vault.take(id, valueOf(50));
            helper.assertTrue(items(level, port, iron, true, true) == 4 && vault.vault.count(id).equals(valueOf(14)),
                    "Reserve limits previews and transaction cancellation restores all stock");
            helper.assertTrue(items(level, port, iron, true, false) == 4 && items(level, port, iron, true, false) == 0
                    && vault.vault.count(id).equals(valueOf(10)), "Only excess stock can leave a vault or either pipe");
            helper.assertTrue(vault.vault.extract(iron, 10, false) == 10, "Manual collection bypasses export reserve");
            vault.vault.store(id, valueOf(64), false);
        }
        vault.control.reserve = 0;
        vault.vault.store(id, BulkStock.LIMIT.subtract(valueOf(67)), false);
        helper.assertTrue(items(level, store, iron, false, false) == 3 && vault.vault.count(id).equals(BulkStock.LIMIT),
                "Partial deposit respects the arbitrary-precision limit");

        place(level, origin, "item_pipe_photon");
        place(level, origin.east(), "universal_pipe_graviton");
        helper.assertTrue(items(level, origin, iron, true, false) == 16
                && vault.vault.count(id).equals(BulkStock.LIMIT.subtract(valueOf(16))),
                "The slowest item pipe sets the extraction limit");
        helper.assertTrue(items(level, origin, iron, false, false) == 16 && vault.vault.count(id).equals(BulkStock.LIMIT),
                "Item pipes accept only what the vault can store");
        place(level, origin.east(), "fluid_pipe_graviton");
        helper.assertTrue(items(level, origin, iron, true, false) == 0, "Fluid pipes split item networks");

        var pipe = origin.south(3);
        place(level, pipe, "universal_pipe_graviton");
        place(level, pipe.east(), "fluid_pipe_photon");
        var tank = place(level, pipe.east(2), "quantum_fluid_tank");
        helper.assertTrue(fluid(level, pipe, Fluids.WATER, 5000, false, true) == 1000 && tank.stock().amount() == 0,
                "Fluid preview respects a slower downstream pipe");
        helper.assertTrue(fluid(level, pipe, Fluids.WATER, 5000, false, false) == 1000
                && fluid(level, pipe, Fluids.LAVA, 1, false, false) == 0 && tank.stock().amount() == 1000,
                "Water and lava cannot mix");
        helper.assertTrue(fluid(level, pipe, Fluids.WATER, 500, true, true) == 500 && tank.stock().amount() == 1000
                && fluid(level, pipe, Fluids.WATER, 450, true, false) == 450 && tank.stock().amount() == 550,
                "Partial drains roll back during preview and commit exactly once");

        var cached = TransportProbe.cachedDrain(level, tank.getBlockPos());
        level.setBlockAndUpdate(tank.getBlockPos(), Blocks.AIR.defaultBlockState());
        helper.assertTrue(cached.getAsInt() == 0, "A detached tank cannot supply fluid to a cached pipe");
        var thermo = origin.south(4).east(5);
        place(level, thermo, "thermo_generator_photon");
        helper.assertTrue(fluid(level, thermo, QuantumCoolant.fluid(1), 500, false, false) == 500,
                "A third-party fluid pipe can supply coolant");
        var coolant = TransportProbe.cachedDrain(level, thermo);
        level.setBlockAndUpdate(thermo, Blocks.AIR.defaultBlockState());
        helper.assertTrue(coolant.getAsInt() == 0, "A detached generator cannot supply coolant to a cached pipe");

        var factory = origin.south(6);
        var target = place(level, factory.east(2), "electric_smelter_photon");
        place(level, factory, "universal_pipe_graviton");
        place(level, factory.east(), "item_pipe_graviton");
        helper.assertTrue(items(level, factory, iron, false, false) == 64
                && items(level, factory, iron, true, false) == 0, "An external pipe cannot steal factory inputs");
        target.inventory.auxiliary.setItem(0, new ItemStack(Items.IRON_INGOT, 11));
        helper.assertTrue(items(level, factory, new ItemStack(Items.IRON_INGOT, 64), true, false) == 11
                && target.inventory.auxiliary.isEmpty(), "Factory outputs can be pulled from a mixed line");

        var power = origin.south(9);
        var cell = place(level, power, "energy_cell_graviton");
        level.setBlockAndUpdate(power.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        var foreign = ((BlockItem) MachineEntity.item("powah:energy_cable_nitro")).getBlock();
        level.setBlockAndUpdate(power.east(), foreign.defaultBlockState());
        place(level, power.east(2), "energy_cable_graviton");
        var sink = place(level, power.east(3), "energy_cell_graviton");
        cell.grid.credit(new Flux(valueOf(2048), valueOf(60)));
        helper.runAfterDelay(24, () -> helper.assertTrue(sink.grid.stored().energy().signum() > 0
                && sink.grid.stored().energy().compareTo(valueOf(2048)) <= 0
                && cell.grid.stored().particles().equals(valueOf(60)), "A Powah Nitro cable supplies an Extended Powah cable"));
    }

    private static void externalStorage(GameTestHelper helper, BlockPos pipe) {
        var level = helper.getLevel();
        var iron = new ItemStack(Items.RAW_IRON, 13);
        level.setBlockAndUpdate(pipe.west(), Blocks.CHEST.defaultBlockState());
        var caller = (net.minecraft.world.Container) level.getBlockEntity(pipe.west());
        place(level, pipe, "item_pipe_graviton");
        helper.assertTrue(items(level, pipe, iron, false, false) == 0 && caller.isEmpty(),
                "A pipe never puts an item back into the sending block");
        level.setBlockAndUpdate(pipe.east(), Blocks.CHEST.defaultBlockState());
        var chest = (net.minecraft.world.Container) level.getBlockEntity(pipe.east());
        helper.assertTrue(items(level, pipe, iron, false, false) == 13 && caller.isEmpty()
                && items(level, pipe, iron, true, false) == 0 && chest.getItem(0).getCount() == 13,
                "An unpowered end can supply a chest without exposing its contents for extraction");
        level.setBlockAndUpdate(pipe.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.assertTrue(items(level, pipe, iron, false, false) == 0 && items(level, pipe, iron, true, false) == 13
                && chest.isEmpty() && caller.isEmpty(), "A powered end can pull from the chest without returning the items");
        level.setBlockAndUpdate(pipe.below(), Blocks.AIR.defaultBlockState());
    }

    static void connected(GameTestHelper helper, BlockPos pos, Direction side) {
        var level = helper.getLevel();
        var state = level.getBlockState(pos);
        var pipe = (ConduitBlock) state.getBlock();
        var connected = pipe.connectedState(state, level, pos);
        helper.assertTrue(connected.getValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(side)),
                pipe + " must show a connection to " + level.getBlockState(pos.relative(side)));
    }

    private static void storageBus(GameTestHelper helper, BlockPos port) {
        var level = helper.getLevel();
        place(level, port, "universal_pipe_graviton");
        place(level, port.east(), "item_pipe_graviton");
        var stock = place(level, port.east(2), "resource_vault");
        var tank = place(level, port.south(), "quantum_fluid_tank");
        var cell = place(level, port.north(), "energy_cell_graviton");
        var items = ForgeExternalStorageStrategy.createItem(level, port, Direction.WEST).createWrapper(true, () -> {});
        var fluids = ForgeExternalStorageStrategy.createFluid(level, port, Direction.WEST).createWrapper(true, () -> {});
        var iron = AEItemKey.of(Items.RAW_IRON);
        var water = AEFluidKey.of(Fluids.WATER);
        var action = IActionSource.empty();
        String id = "minecraft:raw_iron";
        helper.assertTrue(items != null && fluids != null, "AE2 storage buses can connect to one universal pipe");
        helper.assertTrue(items.insert(iron, 29, SIMULATE, action) == 29 && fluids.insert(water, 730, SIMULATE, action) == 730
                && stock.vault.count(id).equals(ZERO) && tank.stock().amount() == 0, "AE2 can preview both transfers");
        helper.assertTrue(items.insert(iron, 29, MODULATE, action) == 29 && fluids.insert(water, 730, MODULATE, action) == 730
                && EnergyProbe.insert(level, port, Direction.WEST, 800, false) == 800, "One pipe can accept items, fluids and FE");
        helper.assertTrue(items.extract(iron, 1, MODULATE, action) == 0, "A storage bus cannot see unselected materials");
        stock.sample = id;
        helper.assertTrue(items.extract(iron, 10, MODULATE, action) == 10 && fluids.extract(water, 300, MODULATE, action) == 300
                && stock.vault.count(id).equals(valueOf(19)) && tank.stock().amount() == 430
                && cell.grid.stored().energy().equals(valueOf(800)), "AE2 extraction keeps all three resources separate");
        stock.sample = "";
        helper.assertTrue(items.extract(iron, 1, MODULATE, action) == 0, "Clearing the selection disables AE2 extraction");
        stock.sample = id;
        level.setBlockAndUpdate(port.east(), Blocks.AIR.defaultBlockState());
        helper.assertTrue(items.extract(iron, 10, MODULATE, action) == 0 && stock.vault.count(id).equals(valueOf(19)),
                "Cached AE2 adapters must stop immediately when an intermediate pipe is removed");
    }
}
