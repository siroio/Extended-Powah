package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import owmii.powah.api.PowahAPI;

import java.math.BigInteger;
import java.util.List;

final class TechnologyChecks {
    static MachineEntity place(ServerLevel level, BlockPos pos, String id) {
        var block = ((BlockItem) MachineEntity.item("extendedpowah:" + id)).getBlock();
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        return (MachineEntity) level.getBlockEntity(pos);
    }

    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(3, 24, 3));
        var machine = place(level, pos, "assembly_matrix");
        var player = GameTests.player(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        verifyCreativeTab(helper, level);
        ComponentChecks.verify(helper,pos.above(64),player);
        verifyModels(helper, level, pos.east(5).above(45));
        verifyPipes(helper, level, pos.above(8));
        FluidMachineChecks.verify(helper, level, pos.north(5).above(55), player);
        verifyEquipment(helper, level, pos.above(18), player);
        var frame = Assembly.FRAME;
        helper.assertTrue(frame.size() == 60, "Unexpected assembly footprint");
        for (var part : frame)
            level.setBlockAndUpdate(pos.offset(part.x(), part.y(), part.z()), Accelerator.block(part.kind()).defaultBlockState());
        var corner = pos.offset(3, 0, 3);
        level.setBlockAndUpdate(pos.below(), Blocks.BARREL.defaultBlockState());
        var barrel = (BarrelBlockEntity) level.getBlockEntity(pos.below());
        machine = AssemblyChecks.prepare(helper, machine, player, barrel);
        for (var spec : Technology.ASSEMBLY) {
            if (spec.manufactured()) AssemblyChecks.load(barrel, spec);
            player.getInventory().clearContent();
            var input = new ItemStack(MachineEntity.item(spec.input()), spec.inputCount());
            var catalyst = new ItemStack(MachineEntity.item(spec.catalyst()), spec.catalystCount());
            if (spec.gear()) input.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Orbit"));
            boolean preserveBattery = spec.family().equals("battery") && spec.tier() > 1;
            if (preserveBattery) input.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                    Battery.write(input, Flux.HIGGS.energy()));
            player.setItemInHand(InteractionHand.MAIN_HAND, input);
            machine.grid = new PowerGrid(spec.cost(), BigInteger.ONE, 0);
            Assembly.operate(level, machine, player);
            helper.assertTrue(machine.grid.stored().equals(spec.cost()) && !input.isEmpty(), "Crafted without catalyst");
            player.setItemInHand(InteractionHand.OFF_HAND, catalyst);
            level.setBlockAndUpdate(corner, Blocks.AIR.defaultBlockState());
            Assembly.operate(level, machine, player);
            helper.assertTrue(machine.grid.stored().equals(spec.cost()) && !catalyst.isEmpty(), "Broken assembly spent resources");
            level.setBlockAndUpdate(corner, ExtendedPowah.QUARK_CORE.get().defaultBlockState());
            if (spec.manufactured() && spec.tier() >= 3) {
                AssemblyChecks.synchronize(level, pos, spec);
                var north = (BarrelBlockEntity) level.getBlockEntity(pos.north(2));
                var setting = north.getItem(0).copy();
                north.setItem(0, setting.copyWithCount(setting.getCount() % 16 + 1));
                Assembly.operate(level, machine, player);
                helper.assertTrue(machine.crafter.job == null && machine.grid.stored().equals(spec.cost()) && !input.isEmpty()
                        && !catalyst.isEmpty() && barrel.getItem(2).getCount() == 16, "Unsynchronized input " + spec.id());
                north.setItem(0, setting);
            }
            if (spec.component()!=null) {
                var wrong = Technology.byId(spec.family()+"_"+Technology.STAGES.get(spec.tier()%10).id());
                var foreign = new ItemStack(MachineEntity.item(wrong.component()),spec.catalystCount());
                player.setItemInHand(InteractionHand.OFF_HAND,foreign);
                Assembly.operate(level,machine,player);
                helper.assertTrue(machine.crafter.job==null && machine.grid.stored().equals(spec.cost())
                        && input.getCount()==spec.inputCount() && foreign.getCount()==spec.catalystCount(),"Wrong component tier " + spec.id());
                player.setItemInHand(InteractionHand.OFF_HAND,catalyst);
            }
            if (spec.gear()) {
                var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
                var click = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit);
                MachineControls.use(click);
                helper.assertTrue(click.isCanceled(), "Assembly must handle equipment interaction " + spec.id());
            } else Assembly.operate(level, machine, player);
            if (spec.manufactured()) AssemblyChecks.finish(helper, machine, player);
            var output = MachineEntity.item("extendedpowah:" + spec.id());
            helper.assertTrue(player.getInventory().countItem(output) == spec.count(), "Wrong output " + spec.id());
            if (spec.gear()) helper.assertTrue(player.getMainHandItem().getHoverName().getString().equals("Orbit"),
                    "Gear must retain its name " + spec.id());
            if (preserveBattery) helper.assertTrue(Battery.read(player.getMainHandItem()).equals(Flux.HIGGS.energy()),
                    "Upgrading a battery lost its charge");
            helper.assertTrue(machine.grid.stored().equals(Flux.EMPTY) && input.isEmpty() && catalyst.isEmpty(), "Wrong cost " + spec.id());
        }
        player.getInventory().clearContent();
        for (var spec : Technology.ASSEMBLY) {
            if (!spec.gear() || spec.tier() != 1) continue;
            player.getInventory().clearContent();
            var source = MachineEntity.item("extendedpowah:" + spec.family() + "_nitro").getDefaultInstance();
            player.setItemInHand(InteractionHand.MAIN_HAND, source);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(MachineEntity.item(spec.catalyst())));
            machine.grid = new PowerGrid(spec.cost(), BigInteger.ONE, 0);
            var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
            MachineControls.use(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit));
            helper.assertTrue(player.getMainHandItem().is(Assembly.product(spec).getItem())
                    && player.getOffhandItem().isEmpty() && machine.grid.stored().equals(Flux.EMPTY),
                    "Direct Nitro upgrade " + spec.family());
        }
        player.getInventory().clearContent();
        var nitro = place(level, pos.above(39), "impact_crusher_nitro");
        nitro.grid.setEnergy(BigInteger.TEN.pow(30));
        var crusher = net.minecraft.world.level.block.Block.getDrops(nitro.getBlockState(), level,
                nitro.getBlockPos(), nitro).getFirst();
        var photon = Technology.byId("impact_crusher_photon");
        player.setItemInHand(InteractionHand.MAIN_HAND, crusher);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(MachineEntity.item(photon.catalyst())));
        machine.grid = new PowerGrid(photon.cost(), BigInteger.ONE, 0);
        Assembly.operate(level, machine, player);
        var upgradedCrusher = place(level, pos.above(38), photon.id());
        helper.assertTrue(player.getMainHandItem().is(upgradedCrusher.getBlockState().getBlock().asItem()),
                "Nitro must upgrade to the photon machine of the same family");
        upgradedCrusher.applyComponentsFromItemStack(player.getMainHandItem());
        helper.assertTrue(upgradedCrusher.grid.stored().energy().equals(BigInteger.TEN.pow(30))
                && machine.grid.stored().equals(Flux.EMPTY), "Photon upgrade must preserve FE and consume the full fee");
        player.getInventory().clearContent();
        var original = place(level, pos.above(40), "furnator_photon");
        original.grid = new PowerGrid(Flux.GAI, BigInteger.TEN.pow(32), 0);
        original.fuel = 1488;
        var device = net.minecraft.world.level.block.Block.getDrops(original.getBlockState(), level,
                original.getBlockPos(), original).getFirst();
        var recipe = Technology.byId("furnator_gluon");
        AssemblyChecks.load(barrel, recipe);
        player.setItemInHand(InteractionHand.MAIN_HAND, device);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(MachineEntity.item(recipe.catalyst())));
        machine.grid = new PowerGrid(recipe.cost().minus(new Flux(BigInteger.ONE, BigInteger.ZERO)), BigInteger.ONE, 0);
        var shortfall = machine.grid.stored();
        Assembly.operate(level, machine, player);
        helper.assertTrue(!device.isEmpty() && machine.grid.stored().equals(shortfall)
                && !player.getOffhandItem().isEmpty(), "One FE short must leave both hands and the grid unchanged");
        machine.grid.credit(new Flux(BigInteger.ONE, BigInteger.ZERO));
        Assembly.operate(level, machine, player);
        AssemblyChecks.finish(helper, machine, player);
        var upgraded = place(level, pos.above(41), recipe.id());
        upgraded.applyComponentsFromItemStack(player.getMainHandItem());
        helper.assertTrue(upgraded.fuel == original.fuel && upgraded.grid.stored().equals(Flux.GAI)
                && upgraded.grid.multiplier().equals(original.grid.multiplier()), "An upgraded generator must retain its state");
        ConsoleChecks.matrix(helper, machine, player);
    }

    private static void verifyCreativeTab(GameTestHelper helper, ServerLevel level) {
        var tabs = BuiltInRegistries.CREATIVE_MODE_TAB;
        var own = tabs.stream().filter(tab -> ExtendedPowah.ID.equals(tabs.getKey(tab).getNamespace())).toList();
        helper.assertTrue(own.size() == 1, "Extended Powah needs a dedicated creative tab");
        var tab = own.getFirst();
        helper.assertTrue(tab.hasSearchBar() && !tab.getIconItem().isEmpty(), "The tab needs an icon and a search bar");
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), false, level.registryAccess()));
        var registry = BuiltInRegistries.ITEM;
        var expected = registry.stream().filter(item -> ExtendedPowah.ID.equals(registry.getKey(item).getNamespace())).toList();
        var ids = new java.util.ArrayList<>(List.of("quantum_key", "quantum_ore", "quantum_alloy", "cryogel", "photon_capsule",
                "particle_accelerator", "photon_collector", "quantum_pipe", "magnetic_coil", "quark_core", "higgs_core",
                "tachyon_particle", "tachyon_core", "assembly_matrix"));
        Technology.ALL.forEach(spec -> ids.add(spec.id()));
        Components.PARTS.forEach(part -> ids.add(part.id()));
        Industry.PRODUCTS.forEach(product -> ids.add(product.id()));
        ids.addAll(List.of("positron_trap", "antiproton_trap", "vacuum_resonator"));
        ids.addAll(Beamline.ITEMS);
        ids.add("beam_prism");
        ids.add("horizon_key");
        for (var station : Beamline.Station.values()) ids.add(station.id);
        ids.addAll(List.of("flavor_detector", "matter_bus", "field_conduit", "field_probe", "cosmic_anchor"));
        for (var upgrade : LineUpgrade.values()) ids.add(upgrade.id);
        var registered = expected.stream().map(item -> registry.getKey(item).getPath()).collect(java.util.stream.Collectors.toSet());
        helper.assertTrue(registered.size() == ids.size() && registered.equals(new java.util.HashSet<>(ids)),
                "Registry must match the complete catalog without missing or duplicate IDs");
        var visible = tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
        boolean patchouli = net.neoforged.fml.ModList.get().isLoaded("patchouli");
        helper.assertTrue(visible.size() == expected.size() + (patchouli ? 1 : 0)
                        && visible.containsAll(expected),
                "Each registered item must be available once without operator permissions");
        var searchable = tab.getSearchTabDisplayItems().stream().map(ItemStack::getItem).toList();
        helper.assertTrue(searchable.size() == visible.size() && searchable.containsAll(expected), "All Extended Powah items must be searchable");
        if (patchouli) {
            var manual = FieldManual.stack();
            for (var stacks : java.util.List.of(tab.getDisplayItems(), tab.getSearchTabDisplayItems()))
                helper.assertTrue(stacks.stream().filter(s -> ItemStack.isSameItemSameComponents(s, manual)).count() == 1,
                        "The field manual must be visible and searchable exactly once");
        }
    }

    private static void verifyModels(GameTestHelper helper, ServerLevel level, BlockPos pos) {
        var conduit = place(level, pos, "item_pipe_graviton");
        var before = conduit.getBlockState().getShape(level, pos);
        helper.assertTrue(before.min(Direction.Axis.X) > 0 && before.max(Direction.Axis.X) < 1, "An isolated cable must be compact");
        place(level, pos.east(), "fluid_pipe_higgs");
        helper.assertTrue(!conduit.getBlockState().getValue(BlockStateProperties.EAST), "Incompatible pipes connected");
        place(level, pos.east(), "universal_pipe_gluon");
        helper.assertTrue(conduit.getBlockState().getValue(BlockStateProperties.EAST)
                && conduit.getBlockState().getShape(level, pos).max(Direction.Axis.X) == 1, "The connected cable arm is missing");
        level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState());
        helper.assertTrue(!conduit.getBlockState().getValue(BlockStateProperties.EAST), "A removed pipe left a dangling arm");
        var rod = place(level, pos.above(2), "energizing_rod_photon");
        var ceiling = rod.getBlockState().setValue(BlockStateProperties.FACING, Direction.UP).getShape(level, rod.getBlockPos());
        helper.assertTrue(ceiling.max(Direction.Axis.Y) == 1 && ceiling.min(Direction.Axis.Y) > 0, "Ceiling rod must hang from its mount");
        var panel = place(level, pos.above(4), "solar_panel_gluon");
        helper.assertTrue(panel.getBlockState().getShape(level, panel.getBlockPos()).max(Direction.Axis.Y) <= 0.0625,
                "Solar panel must remain flat");
        var transmitter = place(level, pos.above(6), "player_transmitter_photon");
        level.setBlockAndUpdate(pos.above(7), Blocks.STONE.defaultBlockState());
        helper.assertTrue(!transmitter.getBlockState().getValue(BlockStateProperties.EXTENDED), "Antenna clipped into a ceiling");
        level.setBlockAndUpdate(pos.above(7), Blocks.AIR.defaultBlockState());
        helper.assertTrue(transmitter.getBlockState().getValue(BlockStateProperties.EXTENDED), "Antenna did not reappear");
        var burner = place(level, pos.above(8), "magmator_higgs");
        burner.fuel = 1;
        Generator.produce(level, burner);
        helper.assertTrue(burner.getBlockState().getValue(BlockStateProperties.LIT), "Running magmator was unlit");
        Generator.produce(level, burner);
        helper.assertTrue(!burner.getBlockState().getValue(BlockStateProperties.LIT), "An empty magmator stayed lit");
    }

    private static void verifyPipes(GameTestHelper helper, ServerLevel level, BlockPos pos) {
        var cell = place(level, pos, "energy_cell_graviton");
        var dual = pos.east();
        place(level, dual, "universal_pipe_graviton");
        var assembly = place(level, dual.east(), "assembly_matrix");
        var side = place(level, dual.north(), "particle_accelerator_graviton");
        var amount = BigInteger.TEN.pow(320).add(BigInteger.TWO);
        var half = amount.shiftRight(1);
        var peak = new Flux(amount, amount);
        cell.grid.credit(peak);
        PipeNetwork.push(level, cell);
        helper.assertTrue(assembly.grid.stored().equals(new Flux(half, half)), "Incorrect split at fork");
        helper.assertTrue(side.grid.stored().equals(assembly.grid.stored()) && cell.grid.stored().equals(Flux.EMPTY),
                "Fork lost resources or hit a transfer cap");
        level.setBlockAndUpdate(dual.north(), Blocks.AIR.defaultBlockState());
        assembly.grid = new PowerGrid();
        cell.grid.credit(peak);
        place(level, dual, "energy_cable_photon");
        PipeNetwork.push(level, cell);
        helper.assertTrue(assembly.grid.stored().equals(new Flux(BigInteger.TEN.pow(20), BigInteger.ZERO)), "Low tier leaked quarks");
        place(level, dual, "quark_pipe_graviton");
        PipeNetwork.push(level, cell);
        helper.assertTrue(assembly.grid.stored().particles().equals(amount) && cell.grid.stored().energy().signum() > 0, "Quark throughput");
        place(level, dual, "phase_pipe_graviton");
        PipeNetwork.push(level, cell);
        helper.assertTrue(assembly.grid.stored().equals(peak), "Balance failed to drain");
        var battery = new ItemStack(MachineEntity.item("extendedpowah:battery_graviton"));
        Battery.exchange(assembly, battery, false);
        helper.assertTrue(Battery.read(battery).equals(amount), "Battery clipped charge");
        Battery.exchange(cell, battery, true);
        helper.assertTrue(Battery.read(battery).signum() == 0 && cell.grid.stored().energy().equals(amount), "Battery discharged incorrectly");
        helper.assertTrue(Transfer.exchange(battery, false, 7654) == 7654 && Transfer.exchange(battery, true, 9999) == 7654,
                "Battery is missing its NeoForge item capability");

        var water = pos.north(4);
        level.setBlockAndUpdate(water, Blocks.WATER_CAULDRON.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        level.setBlockAndUpdate(water.east(3), Blocks.CAULDRON.defaultBlockState());
        var liquid = place(level, water.east(), "fluid_pipe_graviton");
        place(level, water.east(2), "universal_pipe_graviton");
        level.setBlockAndUpdate(water.east().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        PipeNetwork.pump(level, liquid);
        helper.assertTrue(level.getBlockState(water).is(Blocks.CAULDRON) && level.getBlockState(water.east(3)).is(Blocks.WATER_CAULDRON),
                "A fluid route must empty the source and fill the destination");

        var start = pos.above(4);
        level.setBlockAndUpdate(start, Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(start.east(3), Blocks.BARREL.defaultBlockState());
        var source = (net.minecraft.world.Container) level.getBlockEntity(start);
        var target = (net.minecraft.world.Container) level.getBlockEntity(start.east(3));
        source.setItem(0, new ItemStack(net.minecraft.world.item.Items.COPPER_INGOT, 48));
        var pump = place(level, start.east(), "item_pipe_graviton");
        place(level, start.east(2), "universal_pipe_graviton");
        PipeNetwork.pump(level, pump);
        helper.assertTrue(target.isEmpty(), "Unpowered pipe extracted items");
        level.setBlockAndUpdate(start.east().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        PipeNetwork.pump(level, pump);
        helper.assertTrue(source.isEmpty() && target.getItem(0).getCount() == 48, "Powered item route did not transfer contents");
    }

    private static void verifyEquipment(GameTestHelper helper, ServerLevel level, BlockPos pos, net.minecraft.server.level.ServerPlayer player) {
        var cell = place(level, pos, "ender_cell_graviton");
        var gate = place(level, pos.east(2), "ender_gate_graviton");
        helper.assertTrue(!Wireless.bind(level, gate, player), "Unbound gate accepted");
        helper.assertTrue(Wireless.bind(level, cell, player) && Wireless.bind(level, gate, player), "Cannot select an ender cell");
        cell.grid.credit(Flux.HIGGS);
        Wireless.pull(level, gate);
        helper.assertTrue(gate.grid.stored().equals(Flux.HIGGS) && cell.grid.stored().equals(Flux.EMPTY), "Wireless loss");
        var vacuum = level.getServer().getLevel(QuantumKey.DESTINATION);
        var remote = place(vacuum, new BlockPos(5, 170, 5), "ender_gate_graviton");
        helper.assertTrue(Wireless.bind(vacuum, remote, player), "Cross-dimensional link failed");
        var huge = Flux.HIGGS.times(BigInteger.TEN.pow(300));
        cell.grid.credit(huge);
        Wireless.pull(vacuum, remote);
        helper.assertTrue(remote.grid.stored().equals(huge) && cell.grid.stored().equals(Flux.EMPTY), "Loss between dimensions");
        var resonator = ExtendedPowah.RESONATOR.toStack();
        helper.assertTrue(Resonator.install(remote, player, resonator), "The owner must be able to upgrade a linked gate");
        cell.grid.credit(huge);
        Equipment.tick(vacuum, remote);
        helper.assertTrue(cell.grid.stored().equals(Flux.EMPTY) && remote.grid.stored().equals(huge.plus(huge)),
                "A resonant gate must pull the entire charge from another dimension");
        vacuum.setBlockAndUpdate(remote.getBlockPos(), Blocks.AIR.defaultBlockState());
        var transmitter = place(level, pos.above(2), "player_transmitter_gluon");
        Wireless.bind(level, transmitter, player);
        transmitter.grid.credit(Flux.NORMAL);
        var battery = new ItemStack(MachineEntity.item("extendedpowah:battery_photon"));
        player.setItemInHand(InteractionHand.MAIN_HAND, battery);
        Wireless.charge(level, transmitter);
        helper.assertTrue(Battery.read(battery).equals(Flux.NORMAL.energy()), "Remote player charge failed");
        var discharge = place(level, pos.east(3), "energy_discharger_photon");
        Equipment.use(level, discharge, player);
        helper.assertTrue(discharge.grid.stored().energy().equals(Flux.NORMAL.energy()) && Battery.read(battery).signum() == 0,
                "Discharger failed");

        var hopper = place(level, pos.east(4), "energy_hopper_graviton");
        hopper.grid.credit(Flux.GAI);
        var box = new net.minecraft.world.SimpleContainer(new ItemStack(MachineEntity.item("extendedpowah:battery_graviton")));
        Equipment.chargeContents(hopper, box, false);
        helper.assertTrue(Battery.read(box.getItem(0)).equals(Flux.GAI.energy()) && hopper.grid.stored().energy().signum() == 0,
                "Container charge failed");
        var lava = place(level, pos.above(14), "magmator_photon");
        Generator.fuel(lava, new ItemStack(net.minecraft.world.item.Items.LAVA_BUCKET), player);
        Generator.produce(level, lava);
        helper.assertTrue(lava.fuel == 19999 && lava.grid.stored().energy().equals(BigInteger.valueOf(800000000))
                && player.getInventory().countItem(net.minecraft.world.item.Items.BUCKET) == 1, "Lava must return the bucket");
        var thermalPos = pos.above(16);
        var thermal = place(level, thermalPos, "thermo_generator_photon");
        place(level, thermalPos.below(), "crystal_block_gluon");
        Generator.produce(level, thermal);
        helper.assertTrue(thermal.grid.stored().equals(Flux.EMPTY), "Heat without water");
        level.setBlockAndUpdate(thermalPos.west(), Blocks.WATER.defaultBlockState());
        Generator.produce(level, thermal);
        level.setBlockAndUpdate(thermalPos.west(), Blocks.AIR.defaultBlockState());
        helper.assertTrue(thermal.grid.stored().energy().equals(BigInteger.valueOf(4000000000L)), "Unexpected thermal output");
        verifyPlasma(helper, level, thermalPos);
        verifyPowahThermo(helper, level, thermalPos);
        verifyCoolants(helper, level, thermalPos.north(3), player);
        var panel = place(level, pos.above(18), "solar_panel_tachyon");
        level.setBlockAndUpdate(panel.getBlockPos().above(), Blocks.STONE.defaultBlockState());
        Generator.produce(level, panel);
        helper.assertTrue(panel.grid.stored().equals(Flux.EMPTY), "A covered solar panel must not generate");
        level.setBlockAndUpdate(panel.getBlockPos().above(), Blocks.AIR.defaultBlockState());
        if (MachineEntity.day(level) && !level.isRainingAt(panel.getBlockPos().above())) {
            Generator.produce(level, panel);
            helper.assertTrue(panel.grid.stored().energy().equals(BigInteger.TEN.pow(22)), "Daylight must restore solar generation");
        }

        var generator = place(level, pos.above(4), "furnator_gluon");
        Generator.produce(level, generator);
        helper.assertTrue(generator.grid.stored().equals(Flux.EMPTY), "Free furnace energy");
        Generator.fuel(generator, new ItemStack(net.minecraft.world.item.Items.COAL), player);
        Generator.produce(level, generator);
        helper.assertTrue(generator.fuel == 1599 && generator.grid.stored().energy().equals(BigInteger.TEN.pow(14).multiply(BigInteger.valueOf(4))),
                "Unexpected gluon furnace rate");
        place(level, pos.above(4).east(), "phase_pipe_photon");
        var supply = place(level, pos.above(4).east(2), "assembly_matrix");
        supply.grid.credit(Flux.OVERDRIVE);
        helper.assertTrue(MachineControls.overclock(level, generator, player) && supply.grid.stored().equals(Flux.EMPTY),
                "Reinvestment must consume both balances");
        var before = generator.grid.stored().energy();
        Generator.produce(level, generator);
        helper.assertTrue(generator.grid.stored().energy().equals(before.multiply(BigInteger.valueOf(11))), "Generator upgrade did not scale");
        var reactorPos = pos.above(6);
        var reactor = place(level, reactorPos, "reactor_higgs");
        Generator.fuel(reactor, new ItemStack(owmii.powah.item.Itms.URANINITE.get()), player);
        Generator.fuel(reactor, new ItemStack(ExtendedPowah.CRYOGEL.get()), player);
        Generator.produce(level, reactor);
        helper.assertTrue(reactor.fuel == 12000 && reactor.grid.coolant() == 8, "Incomplete reactor spent fuel");
        for (var side : net.minecraft.core.Direction.Plane.HORIZONTAL) place(level, reactorPos.relative(side), "magnetic_coil_higgs");
        Generator.produce(level, reactor);
        helper.assertTrue(reactor.fuel == 11999 && reactor.grid.coolant() == 7 && reactor.grid.stored().energy().signum() > 0,
                "Reactor coolant or coil mismatch");

        var orb = place(level, pos.above(10), "energizing_orb_photon");
        var rod = place(level, pos.above(10).south(3), "energizing_rod_photon");
        rod.grid.credit(new Flux(BigInteger.valueOf(800000000), BigInteger.ZERO));
        Energizing.transmit(level, rod);
        helper.assertTrue(rod.grid.stored().equals(Flux.EMPTY), "Rod could not feed the upgraded orb");
        var materials = java.util.List.of("extendedpowah:quantum_alloy", "extendedpowah:magnetic_coil",
                "extendedpowah:photon_capsule", "powah:capacitor_nitro", "minecraft:netherite_ingot", "minecraft:crafting_table");
        for (var material : materials) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MachineEntity.item(material)));
            Energizing.interact(level, orb, player);
        }
        helper.assertTrue(orb.ingredients.isEmpty() && orb.grid.stored().equals(Flux.EMPTY)
                && player.getInventory().countItem(ExtendedPowah.MATRIX.get().asItem()) == 1, "Powah recipe or orb discount mismatch");
        var initial = player.getInventory().countItem(ExtendedPowah.POSITRON.get());
        orb.grid.credit(new Flux(BigInteger.valueOf(1_000_000_000), BigInteger.ZERO));
        for (var ingredient : java.util.List.of("extendedpowah:capacitor_graviton", "extendedpowah:photonic_wafer",
                "extendedpowah:superconductor", "extendedpowah:tachyon_particle", "ae2:singularity", "powah:crystal_nitro")) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MachineEntity.item(ingredient)));
            Energizing.interact(level, orb, player);
        }
        helper.assertTrue(orb.grid.stored().equals(Flux.EMPTY) && orb.ingredients.isEmpty()
                && player.getInventory().countItem(ExtendedPowah.POSITRON.get()) == initial + 1,
                "The six ingredients must produce a positron trap through Powah's recipe manager");
    }

    private static void verifyPlasma(GameTestHelper helper, ServerLevel level, BlockPos thermalPos) {
        var plasmaGenerator = place(level, thermalPos, "thermo_generator_graviton");
        int[] exponents = {6, 12, 24, 40, 64, 90, 120, 156, 196, 256};
        int[] temperatures = {1000000, 10000000, 100000000, 1000000000, 2000000000,
                2020000000, 2040000000, 2060000000, 2080000000, 2100000000};
        for (int i = 0; i < Technology.STAGES.size(); i++) {
            var source = "plasma_source_" + Technology.STAGES.get(i).id();
            place(level, thermalPos.below(), source);
            var state = level.getBlockState(thermalPos.below());
            helper.assertTrue(PowahAPI.getHeatSource(state) == temperatures[i], "Missing Powah heat " + source);
            helper.assertTrue(state.getLightEmission() == 15, "Dark plasma " + source);
            plasmaGenerator.grid = new PowerGrid();
            Generator.produce(level, plasmaGenerator);
            helper.assertTrue(plasmaGenerator.grid.stored().equals(Flux.EMPTY), "Dry plasma generator " + source);
            level.setBlockAndUpdate(thermalPos.west(), Blocks.WATER.defaultBlockState());
            Generator.produce(level, plasmaGenerator);
            var rate = BigInteger.TEN.pow(48 + exponents[i]);
            helper.assertTrue(plasmaGenerator.grid.stored().equals(new Flux(rate, BigInteger.ZERO)), "Wrong output " + source);
            level.setBlockAndUpdate(thermalPos.west(), Blocks.AIR.defaultBlockState());
        }
        plasmaGenerator.grid = new PowerGrid(Flux.EMPTY, BigInteger.TEN.pow(220), 0);
        level.setBlockAndUpdate(thermalPos.west(), Blocks.WATER.defaultBlockState());
        Generator.produce(level, plasmaGenerator);
        level.setBlockAndUpdate(thermalPos.below(), Blocks.AIR.defaultBlockState());
        Generator.produce(level, plasmaGenerator);
        level.setBlockAndUpdate(thermalPos.west(), Blocks.AIR.defaultBlockState());
        helper.assertTrue(plasmaGenerator.grid.stored().energy().equals(BigInteger.TEN.pow(524)), "Plasma overclock or shutdown");
    }

    private static void verifyCoolants(GameTestHelper helper, ServerLevel level, BlockPos pos,
                                       net.minecraft.server.level.ServerPlayer player) {
        var thermo = place(level, pos, "thermo_generator_graviton");
        int[] temperatures = {-200, -240, -260, -270, -273, -273, -273, -273, -273, -273};
        int[] outputs = {118, 124, 136, 152, 176, 202, 232, 268, 308, 368};
        for (int i = 0; i < 10; i++) {
            var coolant = QuantumCoolant.ALL.get(i);
            var fluid = coolant.source.get();
            helper.assertTrue(fluid.getBucket() == coolant.bucket.get(), "Bucket missing " + coolant.id);
            helper.assertTrue(PowahAPI.getCoolant(fluid).orElseThrow() == temperatures[i]
                    && PowahAPI.getCoolant(coolant.flowing.get()).orElseThrow() == temperatures[i], "Missing Powah coolant " + coolant.id);
            var source = fluid.defaultFluidState().createLegacyBlock();
            helper.assertTrue(source.getFluidState().isSourceOfType(fluid), "Cannot place " + coolant.id);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(coolant.bucket.get()));
            thermo.grid = new PowerGrid();
            thermo.tank = CoolantTank.EMPTY;
            level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
            Equipment.use(level, thermo, player);
            helper.assertTrue(thermo.tank.amount() == 1000 && player.getInventory().countItem(net.minecraft.world.item.Items.BUCKET) == 1,
                    "No empty bucket or lost fluid " + coolant.id);
            Generator.produce(level, thermo);
            helper.assertTrue(thermo.tank.ticks() == 20000 && thermo.grid.stored().equals(Flux.EMPTY), "Idle coolant loss");
            place(level, pos.below(), "plasma_source_graviton");
            Generator.produce(level, thermo);
            helper.assertTrue(thermo.tank.ticks() == 19999 && thermo.grid.stored().energy().equals(BigInteger.TEN.pow(outputs[i])),
                    "Incorrect plasma and coolant output " + coolant.id);
        }
        var drop = net.minecraft.world.level.block.Block.getDrops(thermo.getBlockState(), level, pos, thermo).getFirst();
        var restored = place(level, pos.east(3), "thermo_generator_photon");
        restored.applyComponentsFromItemStack(drop);
        helper.assertTrue(restored.tank.equals(thermo.tank), "Recovering a generator lost the partially used dose");
        restored.tank = CoolantTank.EMPTY.fill(1, 1000);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(QuantumCoolant.ALL.getLast().bucket.get()));
        Equipment.use(level, restored, player);
        helper.assertTrue(restored.tank.tier() == 1 && player.getMainHandItem().is(QuantumCoolant.ALL.getLast().bucket.get()),
                "A mixed bucket was consumed");
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.BUCKET));
        Equipment.use(level, restored, player);
        helper.assertTrue(restored.tank.equals(CoolantTank.EMPTY)
                && player.getInventory().countItem(QuantumCoolant.ALL.getFirst().bucket.get()) == 1, "Bucket recovery failed");

        var pump = place(level, pos.east(), "fluid_pipe_graviton");
        place(level, pos.east(2), "universal_pipe_graviton");
        pump.tick(level);
        helper.assertTrue(pump.getBlockState().getValue(BlockStateProperties.WEST), "Missing coolant pipe arm");
        level.setBlockAndUpdate(pos.east().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        PipeNetwork.pump(level, pump);
        helper.assertTrue(thermo.tank.ticks() == 19 && restored.tank.amount() == 999 && restored.tank.tier() == 10,
                "Pipe duplicated a partly consumed dose or lost coolant");
        level.setBlockAndUpdate(pos.west(), Blocks.WATER.defaultBlockState());
        for (int tick = 0; tick < 20; tick++) Generator.produce(level, thermo);
        helper.assertTrue(thermo.tank.ticks() == 0 && thermo.grid.stored().energy().equals(
                BigInteger.TEN.pow(368).multiply(BigInteger.valueOf(20)).add(BigInteger.TEN.pow(112))), "Water fallback failed");
        level.setBlockAndUpdate(pos.west(), Blocks.AIR.defaultBlockState());
        var target = pos.east(5);
        var nitro = (BlockItem) MachineEntity.item("powah:thermo_generator_nitro");
        level.setBlockAndUpdate(target, nitro.getBlock().defaultBlockState());
        place(level, target.below(), "plasma_source_graviton");
        var from = new PipeNetwork.Port(pos.east(3), Direction.EAST, 5);
        var to = new PipeNetwork.Port(target, Direction.WEST, 5);
        helper.assertTrue(Transfer.move(level, from, to, Technology.Medium.FLUID, 999) == 999
                && restored.tank.ticks() == 0, "Powah Nitro rejected coolant");
        verifyPowahOutput(helper, level, target);
    }

    private static void verifyPowahThermo(GameTestHelper helper, ServerLevel level, BlockPos pos) {
        var thermo = (BlockItem) MachineEntity.item("powah:thermo_generator_nitro");
        level.setBlockAndUpdate(pos, thermo.getBlock().defaultBlockState());
        place(level, pos.below(), "plasma_source_graviton");
        level.setBlockAndUpdate(pos.west(), Blocks.WATER_CAULDRON.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        var inlet = new PipeNetwork.Port(pos, Direction.WEST, 5);
        var water = new PipeNetwork.Port(pos.west(), Direction.EAST, 5);
        helper.assertTrue(Transfer.move(level, water, inlet, Technology.Medium.FLUID, 1000) > 0, "Powah coolant rejected");
        verifyPowahOutput(helper, level, pos);
    }

    static void verifyPowahOutput(GameTestHelper helper, ServerLevel level, BlockPos pos) {
        tickGenerator(level, pos, level.getBlockEntity(pos).getType());
        var cell = place(level, pos.east(), "energy_cell_photon");
        var outlet = new PipeNetwork.Port(pos, Direction.EAST, 5);
        var input = new PipeNetwork.Port(pos.east(), Direction.WEST, 5);
        Transfer.move(level, outlet, input, Technology.Medium.POWER, Integer.MAX_VALUE);
        helper.assertTrue(cell.grid.stored().energy().signum() > 0, "Powah Nitro generator did not supply the energy cell");
    }

    private static <T extends BlockEntity> void tickGenerator(ServerLevel level, BlockPos pos, BlockEntityType<T> type) {
        var state = level.getBlockState(pos);
        var ticker = state.getTicker(level, type);
        for (int i = 0; i < 5; i++) ticker.tick(level, pos, state, type.getBlockEntity(level, pos));
    }
}
