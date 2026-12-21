package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import java.math.BigInteger;
import java.util.List;

import static dev.extendedpowah.Beamline.*;
import static dev.extendedpowah.TechnologyChecks.place;

final class BeamlineChecks {
    private static ItemStack stack(String id, int amount) {
        return new ItemStack(MachineEntity.item("extendedpowah:" + id), amount);
    }

    private static BarrelBlockEntity barrel(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
        return (BarrelBlockEntity) level.getBlockEntity(pos);
    }

    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 114, 2));
        for (var id : List.of("beam_prism", "pair_separator", "beam_splitter", "beam_receiver",
                "cryostat", "quantum_laminator", "cold_cartridge"))
            helper.assertTrue(GameTests.hasRecipe(helper, id), "No orb recipe for " + id);
        var machine = place(level, pos, "pair_separator");
        var input = barrel(level, pos.below());
        var output = barrel(level, pos.above());
        input.setItem(1, stack("cold_cartridge", 1));
        input.setItem(2, stack("photon_capsule", 3));
        input.setItem(4, stack("photon_capsule", 6));
        input.setItem(8, stack("crystal_graviton", 1));
        for (int i = 2; i < output.getContainerSize(); i++) output.setItem(i, new ItemStack(Items.STONE, 64));
        machine.grid.credit(Beamline.Process.SEPARATE.cost);
        LineOperations.run(level, machine, true);
        helper.assertTrue(input.getItem(1).getCount() == 1 && output.getItem(0).isEmpty()
                && machine.grid.stored().equals(Beamline.Process.SEPARATE.cost), "All three products must fit before payment");
        output.clearContent();
        LineOperations.run(level, machine, false);
        helper.assertTrue(output.isEmpty(), "Inspection must not start the line");
        level.setBlockAndUpdate(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        var ticker = machine.block().getTicker(level, machine.getBlockState(), ExtendedPowah.MACHINE.get());
        ticker.tick(level, pos, machine.getBlockState(), machine);
        helper.assertTrue(output.getItem(0).getCount() == 6 && output.getItem(1).getCount() == 6
                && output.getItem(2).is(stack("hot_cartridge", 1).getItem())
                && input.getItem(4).getCount() == 1 && machine.grid.stored().equals(Flux.EMPTY), "Separator amounts");
        var spent = output.removeItem(2, 1);
        var remote = pos.above(8);
        var receiver = remote.south(12);
        var emitter = place(level, remote, "beam_splitter");
        var end = place(level, receiver, "beam_receiver");
        var electrons = barrel(level, remote.below());
        var positrons = barrel(level, receiver.below());
        var products = barrel(level, receiver.south());
        electrons.setItem(0, output.removeItem(0, 6));
        positrons.setItem(0, output.removeItem(1, 6));
        for (var axis : List.of(Direction.WEST, Direction.UP, Direction.EAST)) {
            place(level, remote.relative(axis, 4), "beam_prism");
            place(level, remote.relative(axis, 4).south(6), "crystal_block_higgs");
            place(level, receiver.relative(axis, 4), "beam_prism");
        }
        emitter.grid.credit(GENERATION);
        LineOperations.run(level, emitter, true);
        helper.assertTrue(electrons.getItem(0).getCount() == 6 && emitter.grid.stored().equals(GENERATION),
                "An empty receiver must halt both feeds");
        end.grid.credit(GENERATION);
        level.setBlockAndUpdate(remote.west(4).south(2), Blocks.STONE.defaultBlockState());
        LineOperations.run(level, emitter, true);
        helper.assertTrue(products.isEmpty() && end.grid.stored().equals(GENERATION), "The beam cannot cross a wall");
        level.setBlockAndUpdate(remote.west(4).south(2), Blocks.AIR.defaultBlockState());
        for (int i = 0; i < products.getContainerSize(); i++) products.setItem(i, new ItemStack(Items.STONE, 64));
        var blocked = LineOperations.run(level, emitter, true);
        helper.assertTrue(blocked.status().equals("full") && electrons.getItem(0).getCount() == 6
                && positrons.getItem(0).getCount() == 6 && emitter.grid.stored().equals(GENERATION)
                && end.grid.stored().equals(GENERATION), "A full receiver must preserve both beams and both balances");
        products.clearContent();
        for (int i = 0; i < 3; i++) LineOperations.run(level, emitter, true);
        level.setBlockAndUpdate(remote.above(5), Blocks.REDSTONE_BLOCK.defaultBlockState());
        LineOperations.run(level, emitter, true);
        helper.assertTrue(electrons.getItem(0).getCount() == 3, "An incoherent pulse must not be billed");
        level.setBlockAndUpdate(receiver.east(5), Blocks.REDSTONE_BLOCK.defaultBlockState());
        LineOperations.run(level, emitter, true);
        level.setBlockAndUpdate(remote.above(5), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(receiver.east(5), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(receiver.above(5), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(remote.east(5), Blocks.REDSTONE_BLOCK.defaultBlockState());
        LineOperations.run(level, emitter, true);
        var bill = Beamline.Process.LATTICE.cost.times(BigInteger.valueOf(3)).plus(Beamline.Process.MUON.cost)
                .plus(Beamline.Process.TAU.cost);
        helper.assertTrue(products.getItem(0).getCount() == 3 && products.getItem(1).is(stack("muon_catalyst", 1).getItem())
                && products.getItem(2).is(stack("tau_condensate", 1).getItem()) && electrons.getItem(0).getCount() == 1
                && positrons.getItem(0).getCount() == 1 && emitter.grid.stored().equals(GENERATION.minus(bill))
                && end.grid.stored().equals(GENERATION.minus(bill)), "All three outputs and both beam costs must balance");

        input.clearContent();
        machine = place(level, pos, "cryostat");
        machine.grid.credit(Beamline.Process.RECOVER.cost);
        input.setItem(0, spent);
        input.setItem(1, products.removeItem(0, 1));
        machine.tank = CoolantTank.EMPTY.fill(4, 1000);
        LineOperations.run(level, machine, true);
        helper.assertTrue(output.isEmpty() && machine.tank.amount() == 1000, "Insufficient coolant tier");
        machine.tank = CoolantTank.EMPTY.fill(5, 1000);
        LineOperations.run(level, machine, true);
        helper.assertTrue(output.getItem(0).is(stack("cold_cartridge", 1).getItem()) && machine.tank.amount() == 750,
                "Coolant and the regenerated cartridge must be conserved");
        input.setItem(0, output.removeItem(1, 1));
        input.setItem(1, products.removeItem(0, 1));
        input.setItem(2, stack("photonic_wafer", 8));
        output.clearContent();
        machine = place(level, pos, "quantum_laminator");
        machine.grid.credit(GENERATION);
        LineOperations.run(level, machine, true);
        helper.assertTrue(output.isEmpty() && machine.grid.stored().equals(GENERATION), "The laminator needs four towers");
        for (int x : List.of(-2, 2)) for (int z : List.of(-2, 2)) for (int y = -1; y <= 1; y++)
            place(level, pos.offset(x, y, z), y == 0 ? "higgs_core" : "magnetic_coil_graviton");
        LineOperations.run(level, machine, true);
        input.setItem(0, output.removeItem(0, 2));
        input.setItem(1, products.removeItem(1, 1));
        input.setItem(2, stack("superconductor", 4));
        LineOperations.run(level, machine, true);
        input.setItem(1, products.removeItem(2, 1));
        input.setItem(2, stack("copper_foil", 4));
        LineOperations.run(level, machine, true);
        input.setItem(0, output.removeItem(0, 1));
        input.setItem(1, output.removeItem(1, 1));
        input.setItem(2, products.removeItem(0, 1));
        input.setItem(3, stack("vacuum_resonator", 1));
        LineOperations.run(level, machine, true);
        helper.assertTrue(output.getItem(0).is(stack("dirac_core", 1).getItem()) && input.isEmpty(),
                "One closed production cycle must assemble a Dirac core");
        output.clearContent();
        place(level, receiver.south(), "photon_multiplier");
        helper.assertTrue(LineOperations.run(level, emitter, true).status().equals("success")
                && end.inventory.auxiliary.getItem(0).getCount() == 4,
                "The multiplier must leave the upward optical path clear");
        verifyCore(helper, level, pos, input, output);
    }

    private static void verifyCore(GameTestHelper helper, ServerLevel level, BlockPos pos, BarrelBlockEntity input,
                                   BarrelBlockEntity sample) {
        var core = place(level, pos, "dirac_core");
        input.setItem(0, stack("photonic_lattice", 2));
        input.setItem(1, stack("phonon_crystal", 2));
        core.grid.credit(SYNTHESIS);
        var warehouse = new MaterialStorage() {
            BigInteger amount = BigInteger.ZERO;
            long capacity = 0;
            public long extract(ItemStack item, long count, boolean simulate) { return 0; }
            public long insert(ItemStack item, long count, boolean simulate) {
                helper.assertTrue(item.is(Items.IRON_INGOT), "Pending batches retain the original material");
                long n = Math.min(count, capacity);
                if (!simulate) amount = amount.add(BigInteger.valueOf(n));
                return n;
            }
        };
        sample.setItem(0, new ItemStack(Items.IRON_INGOT));
        core.synthesis.run(core, input, sample.getItem(0), warehouse, true);
        helper.assertTrue(input.getItem(0).getCount() == 2 && core.grid.stored().equals(SYNTHESIS),
                "Do not charge when the warehouse is full");
        warehouse.capacity = 37;
        core.synthesis.run(core, input, sample.getItem(0), warehouse, true);
        var saved = core.contents();
        helper.assertTrue(input.getItem(0).getCount() == 1 && core.grid.stored().equals(Flux.EMPTY)
                && warehouse.amount.equals(BigInteger.valueOf(37)), "Pay once for partial delivery");
        var moved = place(level, pos.east(10), "dirac_core");
        moved.loadState(saved);
        sample.setItem(0, new ItemStack(Items.GOLD_INGOT));
        warehouse.capacity = Long.MAX_VALUE;
        moved.synthesis.run(moved, input, sample.getItem(0), warehouse, true);
        helper.assertTrue(warehouse.amount.equals(LOT) && input.getItem(0).getCount() == 1 && !moved.synthesis.pending(),
                "Changing sample or moving the core cannot duplicate or redirect a pending lot");
        input.clearContent();
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        core = place(level, pos, "dirac_core");
        input.setItem(0, stack("muon_catalyst", 2));
        input.setItem(1, stack("tau_condensate", 2));
        LineOperations.run(level, core, true);
        LineOperations.run(level, core, true);
        helper.assertTrue(core.grid.stored().equals(GENERATION) && input.getItem(0).getCount() == 1,
                "Do not burn a second pair while the first is buffered");
        place(level, pos.east(), "phase_pipe_graviton");
        var receiver = place(level, pos.east(2), "beam_receiver");
        var splitter = place(level, pos.east().north(), "beam_splitter");
        core.output(level);
        var half = new Flux(BigInteger.TEN.pow(99).multiply(BigInteger.valueOf(5)),
                BigInteger.TEN.pow(95).multiply(BigInteger.valueOf(5)));
        helper.assertTrue(core.grid.stored().equals(Flux.EMPTY) && receiver.grid.stored().equals(half)
                && splitter.grid.stored().equals(half), "One pipe can power both ends without a 64-bit cutoff");
        LineOperations.run(level, core, true);
        helper.assertTrue(core.grid.stored().equals(GENERATION) && input.isEmpty(),
                "Exporting both balances allows the next fuel pair to ignite");
    }
}
