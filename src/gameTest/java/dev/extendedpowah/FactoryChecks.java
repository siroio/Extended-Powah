package dev.extendedpowah;

import appeng.api.config.Actionable;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.IStorageProvider;
import appeng.api.storage.MEStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static java.math.BigInteger.*;

final class FactoryChecks {
    private static void verifyCrafting(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var recipes = level.getServer().getRecipeManager();
        var iron = new ItemStack(Items.IRON_INGOT);
        var casing = new ItemStack(MachineEntity.item("powah:dielectric_casing"));
        for (var family : java.util.List.of("electric_smelter", "impact_crusher", "rolling_mill", "centrifuge", "laser_etcher")) {
            var input = new ItemStack(MachineEntity.item(Technology.byId(family + "_starter").input()));
            for (String rank : java.util.List.of("starter", "basic", "hardened", "blazing", "niotic", "spirited", "nitro")) {
                var id = family + "_" + rank;
                var capacitor = new ItemStack(MachineEntity.item("powah:capacitor_" + (rank.equals("starter") ? "basic_tiny" : rank)));
                var grid = CraftingInput.of(3, 3, java.util.List.of(iron, new ItemStack(MachineEntity.item(Technology.byId(id).component())), iron,
                        capacitor, input, capacitor, iron, casing, iron));
                var match = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
                var result = GameTests.assemble(helper, match.value(), grid);
                helper.assertTrue(result.is(MachineEntity.item("extendedpowah:" + id)) && result.getCount() == 1, id);
                var placed = TechnologyChecks.place(level, pos, id);
                placed.applyComponentsFromItemStack(result);
                if (rank.equals("starter")) placed.grid.setEnergy(TEN.pow(30));
                helper.assertTrue(placed.grid.stored().energy().equals(TEN.pow(30)), "Lost stored FE at " + id);
                input = Block.getDrops(placed.getBlockState(), level, pos, placed).getFirst();
            }
        }
    }

    static void verify(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        verifyCrafting(helper, pos);
        for (var recipe : Industry.RECIPES) {
            if (recipe.input().startsWith("mekanism:") && !net.neoforged.fml.ModList.get().isLoaded("mekanism")) continue;
            var item = Factory.recipe(level, Technology.byId(recipe.machine()+"_planck"), new ItemStack(MachineEntity.item(recipe.input())));
            helper.assertTrue(item.is(MachineEntity.item(recipe.output())) && item.getCount() == recipe.count(),
                    "Missing production route " + recipe);
        }
        for (var spec : Technology.ALL) {
            if (!spec.kind().equals("factory")) continue;
            var state = Block.byItem(MachineEntity.item("extendedpowah:" + spec.id())).defaultBlockState();
            for (var side : java.util.List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
                helper.assertTrue(state.getValue(BlockStateProperties.HORIZONTAL_FACING) == side, "Wrong orientation " + spec.id());
                helper.assertTrue(!state.isCollisionShapeFullBlock(level, pos), "Unexpected solid cube " + spec.id());
                state = state.rotate(Rotation.CLOCKWISE_90);
            }
        }
        level.setBlockAndUpdate(pos.below(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Blocks.BARREL.defaultBlockState());
        var input = (BarrelBlockEntity) level.getBlockEntity(pos.below());
        var output = (BarrelBlockEntity) level.getBlockEntity(pos.above());
        var machine = TechnologyChecks.place(level, pos, "electric_smelter_photon");
        helper.assertTrue(!machine.getBlockState().getValue(BlockStateProperties.LIT), "New smelter is idle");
        input.setItem(0, new ItemStack(Items.RAW_IRON, 8));
        machine.grid.setEnergy(valueOf(5999));
        machine.tick(level);
        helper.assertTrue(input.getItem(0).getCount() == 6 && output.countItem(Items.IRON_INGOT) == 2
                && machine.grid.stored().energy().equals(valueOf(1999)), "Use vanilla recipes and only the energy available");
        helper.assertTrue(machine.getBlockState().getValue(BlockStateProperties.LIT), "A successful batch must light the furnace");
        for (int i = 0; i < output.getContainerSize(); i++) output.setItem(i, new ItemStack(Items.STONE, 64));
        machine.grid.setEnergy(valueOf(2000));
        machine.tick(level);
        helper.assertTrue(input.getItem(0).getCount() == 6 && machine.grid.stored().energy().equals(valueOf(2000)),
                "A blocked output cannot consume power or inputs");
        for (int i = 0; i < 10; i++) machine.tick(level);
        helper.assertTrue(!machine.getBlockState().getValue(BlockStateProperties.LIT), "A blocked smelter must return to idle");
        output.clearContent();
        machine = TechnologyChecks.place(level, pos, "impact_crusher_tachyon");
        machine.grid.setEnergy(TEN.pow(24));
        machine.tick(level);
        helper.assertTrue(input.isEmpty() && output.countItem(MachineEntity.item("extendedpowah:iron_dust")) == 12,
                "Crushing ore doubles the dust");
        input.clearContent();
        output.clearContent();
        input.setItem(0, new ItemStack(Items.RAW_IRON,64));
        input.setItem(1, new ItemStack(Items.RAW_IRON,2));
        machine.grid.setEnergy(valueOf(511999));
        machine.tick(level);
        helper.assertTrue(input.countItem(Items.RAW_IRON) == 2 && machine.grid.stored().energy().equals(valueOf(255999))
                && output.countItem(MachineEntity.item("extendedpowah:iron_dust")) == 128, "Slot boundary shares the first 64");
        input.clearContent();
        output.clearContent();
        verifyRates(helper, pos.south(3));
        verifyPartialOutput(helper, pos.south(3));
        GameTests.verifyStorage(helper, pos.east(4));
        var port = pos.north();
        level.setBlockAndUpdate(port, Block.byItem(MachineEntity.item("ae2:interface")).defaultBlockState());
        level.setBlockAndUpdate(port.north(), Block.byItem(MachineEntity.item("ae2:creative_energy_cell")).defaultBlockState());
    }

    private static void verifyRates(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var machine = TechnologyChecks.place(level,pos,"impact_crusher_photon");
        var vault = TechnologyChecks.place(level,pos.east(),"resource_vault").vault;
        level.setBlockAndUpdate(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        machine.inventory.input.setItem(0,new ItemStack(Items.RAW_IRON));
        String raw = "minecraft:raw_iron", dust = "extendedpowah:iron_dust";
        vault.store(raw,TEN.pow(9),false);
        for (long[] row : new long[][]{{2100000000L,756,2592000},{204521728000L,4096,0},
                {3983820521727999L,999999,3999999999L},{3983820521728000L,1000000,0}}) {
            var before = vault.count(raw);
            var stock = vault.count(dust);
            machine.grid.setEnergy(valueOf(row[0]));
            machine.tick(level);
            helper.assertTrue(before.subtract(vault.count(raw)).equals(valueOf(row[1]))
                    && vault.count(dust).subtract(stock).equals(valueOf(row[1]*2))
                    && machine.factory.processed.equals(valueOf(row[1]))
                    && machine.grid.stored().energy().equals(valueOf(row[2])), "Vault billing " + row[0]);
            System.out.println("BILL FE=" + row[0] + " used=" + machine.factory.processed + " remaining=" + machine.grid.stored().energy());
        }
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos.east(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    private static void verifyPartialOutput(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var machine = TechnologyChecks.place(level, pos, "impact_crusher_photon");
        machine.grid.setEnergy(valueOf(40000));
        var raw = new ItemStack(Items.RAW_COPPER);
        var dust = new ItemStack(MachineEntity.item("extendedpowah:copper_dust"), 2);
        var storage = new MaterialStorage() {
            long received;
            public long extract(ItemStack item, long count, boolean simulate) {
                return Math.min(count, simulate ? 10 : 6);
            }
            public long insert(ItemStack item, long count, boolean simulate) {
                if (simulate) return count;
                long accepted = Math.min(3, count);
                received += accepted;
                return accepted;
            }
        };
        machine.factory.process(machine, storage, raw, dust);
        helper.assertTrue(storage.received == 3 && machine.grid.stored().energy().equals(valueOf(16000)),
                "Charge only the six items actually extracted and buffer the nine undelivered outputs");
        var drop = Block.getDrops(machine.getBlockState(), level, pos, machine).getFirst();
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        var restored = TechnologyChecks.place(level, pos, "impact_crusher_photon");
        restored.applyComponentsFromItemStack(drop);
        level.setBlockAndUpdate(pos.above(), Blocks.BARREL.defaultBlockState());
        var barrel = (BarrelBlockEntity) level.getBlockEntity(pos.above());
        restored.tick(level);
        restored.tick(level);
        helper.assertTrue(barrel.countItem(dust.getItem()) == 9 && restored.grid.stored().energy().equals(valueOf(16000)),
                "Relocation must flush each pending output once without charging a second time");
        var legacy = new net.minecraft.nbt.CompoundTag();
        legacy.putString("factoryOutput", "extendedpowah:copper_dust");
        legacy.putLong("factoryCount", 75);
        restored.factory.load(legacy);
        restored.grid.setEnergy(ZERO);
        restored.tick(level);
        helper.assertTrue(barrel.countItem(dust.getItem()) == 84 && restored.grid.stored().equals(Flux.EMPTY),
                "Legacy output was already paid for");
        var partial = new MaterialStorage() {
            public long extract(ItemStack item, long count, boolean simulate) { return Math.min(count, simulate ? 500 : 65); }
            public long insert(ItemStack item, long count, boolean simulate) { return count; }
        };
        restored.grid.setEnergy(TEN.pow(9));
        restored.factory.process(restored, partial, raw, dust);
        helper.assertTrue(restored.grid.stored().energy().equals(TEN.pow(9).subtract(valueOf(512000))),
                "The actual 65 inputs determine the premium");
    }

    static void network(GameTestHelper helper, BlockPos pos) {
        var level = helper.getLevel();
        var node = GridHelper.getExposedNode(level, pos.north(), Direction.SOUTH);
        helper.assertTrue(node != null && node.isActive(), "A powered ME interface must expose a live grid node");
        var service = node.getGrid().getStorageService();
        var cells = new TestInventory();
        IStorageProvider provider = mounts -> mounts.mount(cells);
        service.addGlobalStorageProvider(provider);
        try {
            var storage = MaterialStorage.at(level, pos.north(), Direction.SOUTH);
            helper.assertTrue(storage != null, "ME interface was not detected");
            var machine = (MachineEntity) level.getBlockEntity(pos);
            var barrel = (BarrelBlockEntity) level.getBlockEntity(pos.below());
            var raw = new ItemStack(Items.RAW_IRON);
            barrel.setItem(0, raw.copy());
            long trillion = 1_000_000_000_000L;
            storage.insert(raw, trillion + 1, false);
            level.setBlockAndUpdate(pos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            var price = Throughput.cost(valueOf(4000), valueOf(trillion));
            machine.grid.setEnergy(price.add(ONE));
            machine.tick(level);
            helper.assertTrue(barrel.getItem(0).getCount() == 1 && cells.counts.get(AEItemKey.of(raw)) == 1,
                    "Network mode must charge the ME grid for a trillion real inputs and leave the sample");
            helper.assertTrue(cells.counts.get(AEItemKey.of(MachineEntity.item("extendedpowah:iron_dust"))) == trillion * 2,
                    "ME must receive two trillion dust");
            helper.assertTrue(machine.grid.stored().energy().equals(ONE),
                    "FE must scale with the actual batch");
            var job = new Fabrication(Technology.byId("reactor_photon"));
            for (var part : job.parts()) {
                storage.insert(new ItemStack(MachineEntity.item(part.item())), part.amount().longValueExact() - 1, false);
            }
            AssemblyFeed.network(level, pos, job);
            helper.assertTrue(job.missing().equals(valueOf(6)), "Count only items extracted from ME");
            AssemblyFeed.network(level, pos, job);
            helper.assertTrue(job.missing().equals(valueOf(6)) && !job.advance(5, 13), "An empty network cannot complete a job");
            for (var part : job.parts()) storage.insert(new ItemStack(MachineEntity.item(part.item())), 2, false);
            AssemblyFeed.network(level, pos, job);
            helper.assertTrue(job.advance(5, 13) && job.ready(), "All six materials must be delivered");
            for (var part : job.parts()) helper.assertTrue(cells.counts.get(AEItemKey.of(MachineEntity.item(part.item()))) == 1,
                    "Excess stock remains on the network");
        } finally {
            service.removeGlobalStorageProvider(provider);
        }
    }

    private static final class TestInventory implements MEStorage {
        private final KeyCounter counts = new KeyCounter();

        public Component getDescription() { return Component.literal("Assembly test inventory"); }

        public long insert(AEKey key, long amount, Actionable mode, IActionSource source) {
            if (mode == Actionable.MODULATE) counts.add(key, amount);
            return amount;
        }

        public long extract(AEKey key, long amount, Actionable mode, IActionSource source) {
            long count = Math.min(counts.get(key), amount);
            if (mode == Actionable.MODULATE) counts.add(key, -count);
            return count;
        }

        public void getAvailableStacks(KeyCounter out) { out.addAll(counts); }
    }
}
