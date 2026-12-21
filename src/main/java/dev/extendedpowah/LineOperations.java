package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import java.util.List;

import dev.extendedpowah.Beamline.Process;
import dev.extendedpowah.Beamline.Station;

import static dev.extendedpowah.PowerGrid.compact;

final class LineOperations {
    private static final List<Process> LAYERS = List.of(Process.CORE, Process.LEFT, Process.RIGHT, Process.SUBSTRATE);

    record Result(String status, BlockPos fault, Process process, BeamOptics.Layout path) {
        Result(String status) { this(status, null, null, null); }
    }

    static void inspect(ServerLevel level, MachineEntity device, ServerPlayer player, boolean execute) {
        var result = run(level, device, execute);
        var path = result.path;
        if (path != null) player.sendSystemMessage(message("phase", path.west().phase(), path.up().phase(), path.east().phase()));
        if (result.process != null)
            player.sendSystemMessage(message("product", BarrelBatch.stack(result.process.outputs.getFirst()).getHoverName()));
        var detail = message(result.status);
        if (result.fault != null) detail.append("  " + result.fault.toShortString());
        player.sendSystemMessage(detail);
        if (device.station() == Station.CRYOSTAT) player.sendSystemMessage(message("tank", device.tank.amount()));
        if (device.synthesis != null && device.synthesis.pending())
            player.sendSystemMessage(message("remaining", device.synthesis.product().getHoverName(), device.synthesis.remaining().toString()));
        var balance = device.grid.stored();
        player.sendSystemMessage(message("balance", compact(balance.energy()), compact(balance.particles())));
        if (result.status.equals("power")) MachineControls.cost(player,
                result.process == null ? Beamline.SYNTHESIS : result.process.cost);
    }

    private static net.minecraft.network.chat.MutableComponent message(String key, Object... args) {
        return Component.translatable("line.extendedpowah." + key, args);
    }

    static Result run(ServerLevel level, MachineEntity device, boolean execute) {
        var pos = device.getBlockPos();
        var station = device.station();
        if (station == Station.RECEIVER) return new Result("passive");
        if (station == Station.SPLITTER) return interfere(level, device, execute);
        if (station == Station.LAMINATOR || station == Station.CORE) {
            var fault = towerFault(level, pos);
            if (fault != null) return new Result("tower", fault, null, null);
        }
        var input = barrel(level, pos.below());
        var output = barrel(level, pos.above());
        if (station == Station.CORE) return core(level, device, input, output, execute);
        if (input == null) return new Result("input", pos.below(), null, null);
        if (output == null) return new Result("output", pos.above(), null, null);
        var choices = switch (station) {
            case SEPARATOR -> List.of(Process.SEPARATE);
            case CRYOSTAT -> List.of(Process.RECOVER);
            case LAMINATOR -> LAYERS;
            default -> throw new IllegalStateException(station.id);
        };
        for (var recipe : choices) {
            var batch = new BarrelBatch(input);
            if (!batch.take(recipe.inputs)) continue;
            if (recipe == Process.RECOVER && (device.tank.tier() != 5 || device.tank.amount() < Beamline.COOLANT))
                return new Result("coolant", null, recipe, null);
            return finish(level, device, null, recipe, output, null, List.of(batch), execute);
        }
        return new Result("ingredients");
    }

    private static BlockPos towerFault(ServerLevel level, BlockPos pos) {
        for (int x : List.of(-2, 2)) for (int z : List.of(-2, 2)) for (int y = -1; y <= 1; y++) {
            var target = pos.offset(x, y, z);
            if (!level.isLoaded(target)) return target;
            var state = level.getBlockState(target);
            if (y == 0) {
                if (!state.is(ExtendedPowah.HIGGS_CORE.get())) return target;
            } else {
                var spec = ExtendedPowah.spec(state.getBlock());
                if (spec == null || !spec.id().equals("magnetic_coil_graviton")) return target;
            }
        }
        return null;
    }

    private static BarrelBlockEntity barrel(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel ? barrel : null;
    }

    private static Result interfere(ServerLevel level, MachineEntity source, boolean execute) {
        var pos = source.getBlockPos();
        var scan = BeamOptics.trace(level, pos);
        var path = scan.layout();
        if (path == null) return new Result(scan.problem(), scan.fault(), null, null);
        var recipe = path.product();
        if (recipe == null) return new Result("incoherent", null, null, path);
        var end = pos.south(path.span());
        if (!(level.getBlockEntity(end) instanceof MachineEntity receiver)) return new Result("receiver", end, recipe, path);
        var a = barrel(level, pos.below());
        var b = barrel(level, end.below());
        var output = barrel(level, end.south());
        if (a == null || b == null) return new Result("input", a == null ? pos.below() : end.below(), recipe, path);
        if (output == null) return new Result("output", end.south(), recipe, path);
        var electrons = new BarrelBatch(a);
        var positrons = new BarrelBatch(b);
        if (!electrons.take(recipe.inputs.getFirst())) return new Result("electron", pos.below(), recipe, path);
        if (!positrons.take(recipe.inputs.getLast())) return new Result("positron", end.below(), recipe, path);
        return finish(level, source, receiver, recipe, output, path, List.of(electrons, positrons), execute);
    }

    private static Result finish(ServerLevel level, MachineEntity source, MachineEntity receiver, Process recipe,
                                 BarrelBlockEntity output, BeamOptics.Layout path, List<BarrelBatch> inputs, boolean execute) {
        if (!source.grid.stored().covers(recipe.cost))
            return new Result("power", source.getBlockPos(), recipe, path);
        if (receiver != null && !receiver.grid.stored().covers(recipe.cost))
            return new Result("power", receiver.getBlockPos(), recipe, path);
        var products = new BarrelBatch(output);
        if (!products.give(recipe.outputs)) return new Result("full", output.getBlockPos(), recipe, path);
        if (!execute) return new Result("ready", null, recipe, path);
        source.grid.spend(recipe.cost);
        if (receiver != null) {
            receiver.grid.spend(recipe.cost);
            receiver.setChanged();
        }
        if (recipe == Process.RECOVER) source.tank = source.tank.drain(Beamline.COOLANT);
        inputs.forEach(BarrelBatch::commit);
        products.commit();
        source.setChanged();
        if (level.getGameTime() >= source.nextLineFlash) {
            source.nextLineFlash = level.getGameTime() + 12;
            if (path != null) level.blockEvent(source.getBlockPos(), source.block(), LineBlock.BEAM, 0);
            else source.signal(level, recipe == Process.CORE ? QuantumShow.CONDENSE : QuantumShow.HARVEST);
        }
        return new Result("success", null, recipe, path);
    }

    private static Result core(ServerLevel level, MachineEntity device, BarrelBlockEntity input,
                               BarrelBlockEntity sample, boolean execute) {
        if (sample != null || device.synthesis.pending()) {
            MaterialStorage warehouse = null;
            for (var dir : Direction.Plane.HORIZONTAL) {
                warehouse = MaterialStorage.at(level, device.getBlockPos().relative(dir), dir.getOpposite());
                if (warehouse != null) break;
            }
            var template = sample == null ? net.minecraft.world.item.ItemStack.EMPTY : sample.getItem(0);
            return new Result(device.synthesis.run(device, input, template, warehouse, execute));
        }
        if (!device.grid.stored().equals(Flux.EMPTY)) return new Result("buffered");
        if (input == null) return new Result("input");
        var fuel = new BarrelBatch(input);
        if (!fuel.take(MatterSynthesis.FUEL)) return new Result("fuel");
        if (!execute) return new Result("generate");
        fuel.commit();
        device.grid.credit(Beamline.GENERATION);
        device.setChanged();
        if (level.getGameTime() >= device.nextLineFlash) {
            device.nextLineFlash = level.getGameTime() + 20;
            device.signal(level, QuantumShow.UPGRADE);
        }
        return new Result("success");
    }
}
