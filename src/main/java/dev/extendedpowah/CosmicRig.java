package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import static dev.extendedpowah.Beamline.Station;
import static dev.extendedpowah.LineOperations.Result;

final class CosmicRig {

    static MachineEntity cell(Level level, BlockPos center) {
        var pos = center.below();
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof MachineEntity storage
                && storage.station() == Station.FIELD_CELL ? storage : null;
    }

    static BlockPos probe(BlockPos center, int side) { return center.offset(side * 4, 0, 0); }

    static int feedback(Level level, BlockPos pos) {
        int value = 0;
        for (int side : CosmicProgram.SIDES) {
            var center = probe(pos, -side);
            if (!level.isLoaded(center) || !(level.getBlockEntity(center) instanceof MachineEntity device)
                    || device.program == null) continue;
            if (value != 0) return 0;
            var cell = cell(level, center);
            if (cell != null) value = device.program.target(cell.fields, side);
        }
        return value;
    }

    static void updateProbes(ServerLevel level, MachineEntity device) {
        var center = device.getBlockPos();
        var cell = cell(level, center);
        int bits = cell == null ? 0 : device.program.target(cell.fields, -1) * 16 + device.program.target(cell.fields, 1);
        if (bits == device.sensorBits) return;
        device.sensorBits = bits;
        for (int side : CosmicProgram.SIDES) {
            var pos = probe(center, side);
            if (level.isLoaded(pos) && level.getBlockState(pos).is(ExtendedPowah.FIELD_PROBE.get()))
                level.updateNeighbourForOutputSignal(pos, ExtendedPowah.FIELD_PROBE.get());
        }
    }

    static int actual(Level level, BlockPos center, int side) {
        return FrontierRig.signal(level, probe(center, side).north(2));
    }

    static Result frame(Level level, BlockPos center, CosmicProgram program) {
        for (int side : CosmicProgram.SIDES) {
            var pos = probe(center, side);
            if (!level.isLoaded(pos)) return new Result("unloaded", pos, null, null);
            if (!level.getBlockState(pos).is(ExtendedPowah.FIELD_PROBE.get()))
                return new Result("probe_missing", pos, null, null);
        }
        for (var layer : CosmicProgram.ALL) {
            int radius = layer.radius;
            var component = switch (layer) {
                case CASIMIR -> LineUpgrade.CAVITY;
                case STAR -> LineUpgrade.REFLECTOR;
                case COSMOS -> LineUpgrade.ARRAY;
            };
            for (int x : CosmicProgram.SIDES) for (int z : CosmicProgram.SIDES) {
                var pos = center.offset(x * radius, radius / 2, z * radius);
                if (!level.isLoaded(pos)) return new Result("unloaded", pos, null, null);
                if (!level.getBlockState(pos).is(ExtendedPowah.UPGRADES.get(component).get()))
                    return new Result("need_" + component.id, pos, null, null);
            }
            if (layer == program) break;
        }
        if (program == CosmicProgram.COSMOS) {
            var pos = center.above(32);
            if (!level.isLoaded(pos)) return new Result("unloaded", pos, null, null);
            if (!(level.getBlockEntity(pos) instanceof MachineEntity seed) || seed.station() != Station.UNIVERSE)
                return new Result("need_seed", pos, null, null);
        }
        return null;
    }

    static Result run(ServerLevel level, MachineEntity device, boolean execute) {
        var center = device.getBlockPos();
        var program = device.program;
        var cell = cell(level, center);
        if (cell == null) return new Result("need_field_cell", center.below(), null, null);
        var bank = cell.fields;
        if (execute && !program.supplied(bank)) return new Result("need_fields");
        var fault = frame(level, center, program);
        if (fault != null) return fault;
        if (!program.supplied(bank)) return new Result("need_fields");
        if (!program.hasRoom(bank)) return new Result("negative_full");
        for (int side : CosmicProgram.SIDES) {
            if (actual(level, center, side) != program.target(bank, side)) return new Result("feedback");
        }
        var input = new ItemBatch(PhaseStation.ingredients(level, device));
        if (!input.take(program.inputs)) return new Result("ingredients");
        var output = new ItemBatch(device.inventory.auxiliary);
        if (!output.give(java.util.List.of(program.product))) return new Result("full");
        if (!device.grid.stored().covers(program.cost)) return new Result("power");
        if (!execute) return new Result("ready");
        device.grid.spend(program.cost);
        program.consume(bank);
        input.commit();
        output.commit();
        cell.setChanged();
        device.setChanged();
        updateProbes(level, device);
        if (level.getGameTime() >= device.nextLineFlash) {
            device.nextLineFlash = level.getGameTime() + 32;
            LineOperations.flash(level, device);
        }
        return new Result("success");
    }
}
