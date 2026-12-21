package dev.extendedpowah;

import net.minecraft.core.BlockPos;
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
        if (device.station() == Station.DRILL && !device.sample.isEmpty()) {
            var base = ResourceVault.base(level, device);
            var name = MachineEntity.item(device.sample).getDefaultInstance().getHoverName();
            if (base != null) {
                player.sendSystemMessage(message("yield", name, base.yield().toString()));
                MachineControls.cost(player, base.fee(device.sample));
            }
        }
        if (device.delivery != null) {
            var plan = device.delivery.plan() == null ? Stellar.from(result.process) : device.delivery.plan();
            if (plan != null && !result.status.equals("success")) for (var part : plan.parts)
                player.sendSystemMessage(message("remaining", MachineEntity.item(part.item()).getDefaultInstance().getHoverName(),
                        device.delivery.missing(part).toString()));
        }
        var balance = device.grid.stored();
        player.sendSystemMessage(message("balance", compact(balance.energy()), compact(balance.particles())));
        if (result.status.equals("power") && device.station() != Station.DRILL) MachineControls.cost(player,
                result.process == null ? Beamline.SYNTHESIS : result.process.cost);
    }

    static net.minecraft.network.chat.MutableComponent message(String key, Object... args) {
        return Component.translatable("line.extendedpowah." + key, args);
    }

    static Result run(ServerLevel level, MachineEntity device, boolean execute) {
        var pos = device.getBlockPos();
        var station = device.station();
        if (station == Station.VAULT) return new Result(execute ? device.vault.export(level) : "vault_idle");
        if (station == Station.DRILL) return new Result(ResourceVault.drill(level, device, execute));
        if (station == Station.RECEIVER) return new Result("passive");
        if (station == Station.SPLITTER) return interfere(level, device, execute);
        if (station == Station.LAMINATOR || station == Station.CORE) {
            var fault = towerFault(level, pos, 2, -1);
            if (fault != null) return new Result("tower", fault, null, null);
        }
        var input = barrel(level, pos.below());
        var output = barrel(level, pos.above());
        if (station == Station.CORE) return core(level, device, input, output, execute);
        if (station == Station.PULSAR) return generate(level, device, input, execute, true);
        if (input == null) return new Result("input", pos.below(), null, null);
        if (output == null) return new Result("output", pos.above(), null, null);
        var choices = switch (station) {
            case SEPARATOR -> List.of(Process.SEPARATE);
            case CRYOSTAT -> List.of(Process.RECOVER);
            case LAMINATOR -> LAYERS;
            case COLUMN -> List.of(Process.ISOTOPE);
            case COMPRESSOR -> List.of(Process.NEUTRON, Process.PLASMA);
            case FORGE -> List.of(Process.PULSAR);
            default -> throw new IllegalStateException(station.id);
        };
        for (var recipe : choices) {
            if (device.delivery != null && device.delivery.plan() != null && device.delivery.plan().recipe != recipe)
                continue;
            var batch = new BarrelBatch(input);
            if (!batch.take(recipe.inputs)) continue;
            if (recipe == Process.RECOVER && (device.tank.tier() != 5 || device.tank.amount() < Beamline.COOLANT))
                return new Result("coolant", null, recipe, null);
            var plan = Stellar.from(recipe);
            if (plan != null) {
                var fault = towerFault(level, pos, plan.radius, plan.mask);
                if (fault != null) return new Result("field_" + plan.name().toLowerCase(java.util.Locale.ROOT),
                        fault, recipe, null);
            }
            return finish(level, device, null, recipe, output, null, List.of(batch), execute);
        }
        return new Result("ingredients");
    }

    private static BlockPos towerFault(ServerLevel level, BlockPos pos, int radius, int mask) {
        int bit = 1;
        for (int x : List.of(-radius, radius)) for (int z : List.of(-radius, radius)) {
            var center = pos.offset(x, 0, z);
            if (!level.isLoaded(center) || !level.getBlockState(center).is(ExtendedPowah.HIGGS_CORE.get()))
                return center;
            if (mask >= 0 && level.hasNeighborSignal(center) != ((mask & bit) != 0)) return center;
            bit <<= 1;
            for (int y = -radius / 2; y <= radius / 2; y++) {
                if (y == 0) continue;
                var target = center.above(y);
                var spec = ExtendedPowah.spec(level.getBlockState(target).getBlock());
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
        var detector = pos.north();
        if (!level.isLoaded(detector)) return new Result("unloaded", detector, null, path);
        if (level.getBlockState(detector).is(ExtendedPowah.DETECTOR.get())) {
            if (!Stellar.giant(path.span(), path.west().reach(), path.up().reach(), path.east().reach()))
                return new Result("baseline", detector, null, path);
            recipe = Stellar.scan(recipe);
        }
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
        if (source.delivery != null && !source.delivery.complete()) {
            var plan = Stellar.from(recipe);
            var storage = MaterialStorage.adjacent(level, source.getBlockPos());
            if (storage == null) return new Result("warehouse", null, recipe, null);
            if (!execute) return new Result("awaiting", null, recipe, null);
            for (var part : plan.parts) {
                var missing = source.delivery.missing(part);
                if (missing.signum() == 0) continue;
                var taken = storage.take(part.item(), missing);
                if (source.delivery.receive(plan, part, taken).signum() > 0) source.setChanged();
            }
            if (!source.delivery.complete()) return new Result("awaiting", null, recipe, null);
        }
        if (!execute) return new Result("ready", null, recipe, path);
        source.grid.spend(recipe.cost);
        if (receiver != null) {
            receiver.grid.spend(recipe.cost);
            receiver.setChanged();
        }
        if (recipe == Process.RECOVER) source.tank = source.tank.drain(Beamline.COOLANT);
        inputs.forEach(BarrelBatch::commit);
        products.commit();
        if (source.delivery != null) source.delivery.clear();
        source.setChanged();
        if (level.getGameTime() >= source.nextLineFlash) {
            source.nextLineFlash = level.getGameTime() + 12;
            if (path != null) {
                var packet = new net.minecraft.network.protocol.game.ClientboundBlockEventPacket(
                        source.getBlockPos(), source.block(), LineBlock.BEAM, 0);
                for (var player : level.players())
                    if (player.blockPosition().closerThan(source.getBlockPos(), 192)) player.connection.send(packet);
            }
            else source.signal(level, recipe == Process.CORE ? QuantumShow.CONDENSE : QuantumShow.HARVEST);
        }
        return new Result("success", null, recipe, path);
    }

    private static Result core(ServerLevel level, MachineEntity device, BarrelBlockEntity input,
                               BarrelBlockEntity sample, boolean execute) {
        if (sample != null || device.synthesis.pending()) {
            var warehouse = MaterialStorage.adjacent(level, device.getBlockPos());
            var template = sample == null ? net.minecraft.world.item.ItemStack.EMPTY : sample.getItem(0);
            return new Result(device.synthesis.run(device, input, template, warehouse, execute));
        }
        return generate(level, device, input, execute, false);
    }

    private static Result generate(ServerLevel level, MachineEntity device, BarrelBlockEntity input,
                                   boolean execute, boolean pulsar) {
        if (!device.grid.stored().equals(Flux.EMPTY)) return new Result("buffered");
        if (input == null) return new Result("input");
        var fuel = new BarrelBatch(input);
        if (pulsar) {
            if (!fuel.take(List.of(new Beamline.Part("left_winding"), new Beamline.Part("right_winding"))))
                return new Result("winding_fuel");
        } else if (!fuel.take(MatterSynthesis.FUEL)) return new Result("fuel");
        if (!execute) return new Result("generate");
        fuel.commit();
        device.grid.credit(pulsar ? Beamline.flux(128) : Beamline.GENERATION);
        device.setChanged();
        if (level.getGameTime() >= device.nextLineFlash) {
            device.nextLineFlash = level.getGameTime() + 20;
            device.signal(level, QuantumShow.UPGRADE);
        }
        return new Result("success");
    }
}
