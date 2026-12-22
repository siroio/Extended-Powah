package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

import static dev.extendedpowah.LineOperations.Result;

final class CompressionRig {
    private static final List<Degeneracy> MODES = List.of(Degeneracy.values());
    record Check(String error, BlockPos fault, List<MachineEntity> cells, int grade) {
        Check(String error, BlockPos fault) { this(error, fault, List.of(), 0); }
    }

    static List<Degeneracy> modes(Container input) {
        if (input.isEmpty()) return List.of();
        return MODES.stream().filter(mode -> input.countItem(MachineEntity.item("extendedpowah:" + mode.trace)) > 0).toList();
    }

    static int signal(Level level, BlockPos pos, int side) {
        return FrontierRig.signal(level, pos.offset(side * Degeneracy.SENSOR_X, Degeneracy.SENSOR_Y, 0));
    }

    static Check inspect(Level level, BlockPos center, int minimum) {
        var cells = new ArrayList<MachineEntity>(2);
        int grade = Technology.STAGES.size();
        for (var part : Degeneracy.FRAME) {
            var pos = center.offset(part.x(), part.y(), part.z());
            if (!level.isLoaded(pos)) return new Check("unloaded", pos);
            var state = level.getBlockState(pos);
            switch (part.kind()) {
                case CORE -> {
                    if (!(state.getBlock() instanceof LineBlock line) || line.station != Beamline.Station.CORE)
                        return new Check("compression_core", pos);
                }
                case SENSOR -> {
                    if (!state.is(ExtendedPowah.HIGGS_CORE.get())) return new Check("compression_sensor", pos);
                }
                case BANK, COIL -> {
                    boolean bank = part.kind() == Degeneracy.Kind.BANK;
                    var spec = ExtendedPowah.spec(state.getBlock());
                    if (spec == null || !spec.family().equals(bank ? "energy_cell" : "magnetic_coil") || spec.tier() < minimum)
                        return new Check(bank ? "compression_cell" : "compression_coil", pos);
                    grade = Math.min(grade, spec.tier());
                    if (bank) {
                        if (!(level.getBlockEntity(pos) instanceof MachineEntity cell))
                            return new Check("compression_cell", pos);
                        cells.add(cell);
                    }
                }
            }
        }
        return new Check(null, null, cells, grade);
    }

    static Result ignite(ServerLevel level, MachineEntity device, Container input, Degeneracy mode, boolean execute) {
        var pos = device.getBlockPos();
        var check = inspect(level, pos, mode.tier);
        if (check.error != null) return new Result(check.error, check.fault, null, null);
        if (!mode.synchronizedAt(signal(level, pos, -1), signal(level, pos, 1))) return new Result("compression_phase");
        var batch = new ItemBatch(input);
        if (!batch.take(mode.fuel)) return new Result("compression_fuel");
        for (var cell : check.cells)
            if (!cell.grid.stored().covers(mode.ignition)) return new Result("compression_bank", cell.getBlockPos(), null, null);
        var charge = device.fields.scale(1 << (mode.tier - 6));
        if (!device.fields.fits(FieldBank.Channel.DEGENERACY, charge)) return new Result("full");
        if (!execute) return new Result("ready");
        for (var cell : check.cells) {
            cell.grid.spend(mode.ignition);
            cell.setChanged();
        }
        batch.commit();
        device.grid.credit(mode.output);
        device.fields.receive(FieldBank.Channel.DEGENERACY, charge);
        device.setChanged();
        if (level.getGameTime() >= device.nextLineFlash) {
            device.nextLineFlash = level.getGameTime() + Degeneracy.PERIOD;
            LineOperations.flash(level, device);
        }
        return new Result("success");
    }
}
