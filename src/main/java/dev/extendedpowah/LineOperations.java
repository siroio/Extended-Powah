package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;

import java.util.List;

import dev.extendedpowah.Beamline.Process;
import dev.extendedpowah.Beamline.Station;

import static dev.extendedpowah.PowerGrid.compact;

final class LineOperations {
    private static final Flux AWAKENED = Beamline.flux(2048);
    private static final Flux UNIVERSE = Beamline.flux(1000);
    private static final List<Process> LAYERS = List.of(Process.CORE, Process.LEFT, Process.RIGHT, Process.SUBSTRATE);

    record Result(String status, BlockPos fault, Process process, BeamOptics.Layout path) {
        Result(String status) { this(status, null, null, null); }
    }

    static void inspect(ServerLevel level, MachineEntity device, ServerPlayer player, boolean execute) {
        var mode = VacuumAmplifier.mode(level,device);
        if (mode != VacuumAmplifier.Mode.NORMAL && !device.control.allowed(player,device)) {
            player.sendSystemMessage(message("dense_owner"));
            return;
        }
        var result = run(level, device, execute);
        if (mode != VacuumAmplifier.Mode.NORMAL) {
            var dense = device.dense;
            player.sendSystemMessage(message(result.status));
            player.sendSystemMessage(Component.literal("1 U = 10^(" + DenseFlux.E + " - 1) FE"));
            player.sendSystemMessage(Component.literal("→ " + dense.output().coefficient() + " U    ← " + dense.input().coefficient() + " U / 10 U"));
            if (dense.stage() != 0) player.sendSystemMessage(Component.literal("10^" + dense.work().exponent() + " FE"));
            return;
        }
        if (device.awakened) player.sendSystemMessage(ConsoleMenu.label("vacuum_reward"));
        if (device.station() == Station.FIELD_REFINERY && level.getBestNeighborSignal(device.getBlockPos()) == 7)
            player.sendSystemMessage(message("focus_stock"));
        if (device.station() == Station.STAR_LOOM && level.dimension().equals(QuantumTravel.COSMOS))
            player.sendSystemMessage(message("crown_stock"));
        if (device.fields != null) {
            for (var channel : FieldBank.CHANNELS) {
                var stored = device.fields.stored(channel);
                if (stored.signum() > 0) player.sendSystemMessage(Component.translatable("field.extendedpowah.balance",
                        channel.symbol, compact(stored), compact(device.fields.capacity)));
            }
        }
        var path = result.path;
        if (path != null) player.sendSystemMessage(message("phase", path.west().phase(), path.up().phase(), path.east().phase()));
        if (result.process != null)
            player.sendSystemMessage(message("product", ItemBatch.stack(result.process.outputs.getFirst()).getHoverName()));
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
                player.sendSystemMessage(message("yield", name, ResourceVault.production(level, base).toString()));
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
        if (device.station() == Station.FIELD_REFINERY) {
            int signal = level.getBestNeighborSignal(device.getBlockPos());
            if (signal >= 1 && signal <= FieldIndustry.ROUTES.size())
                MachineControls.cost(player,FieldIndustry.ROUTES.get(signal-1).price(device));
        } else if (device.station() == Station.STAR_LOOM) {
            boolean crown = device.inventory.input.countItem(MachineEntity.item("extendedpowah:horizon_shard")) > 0;
            MachineControls.cost(player,StarLoom.price(device,level.dimension().equals(QuantumTravel.HORIZON),crown));
        } else if ((result.status.equals("power") || result.status.equals("bank")) && device.station() != Station.DRILL) MachineControls.cost(player,
                device.inputLimit() != null ? device.inputLimit() : result.process == null ? Beamline.SYNTHESIS : result.process.cost);
    }

    static net.minecraft.network.chat.MutableComponent message(String key, Object... args) {
        return Component.translatable("line.extendedpowah." + key, args);
    }

    static Result run(ServerLevel level, MachineEntity device, boolean execute) {
        var pos = device.getBlockPos();
        var station = device.station();
        if (device.harvest != null) return new Result(device.harvest.run(level, device, execute));
        if (station == Station.STAR_LOOM) return StarLoom.run(level,device,execute);
        if (station == Station.FIELD_REFINERY) return FieldIndustry.run(level,device,execute);
        if (station == Station.CONTROL) return CosmicRig.run(level, device, execute);
        if (station == Station.FIELD_CELL) return FieldNetwork.collect(level, device, execute);
        if (station == Station.UNIVERSE) {
            if (!execute) return new Result("universe");
            var stored = device.grid.stored();
            var limit = device.awakened ? AWAKENED : device.growth == 0 ? UNIVERSE : Beamline.flux(1000 + device.growth*100);
            var refill = new Flux(limit.energy().subtract(stored.energy()).max(java.math.BigInteger.ZERO),
                    limit.particles().subtract(stored.particles()).max(java.math.BigInteger.ZERO));
            if (!refill.equals(Flux.EMPTY)) {
                device.grid.credit(refill);
                device.setChanged();
            }
            return new Result("success");
        }
        var line = Frontier.of(station);
        if (line != null) return experiment(level, device, line, execute);
        if (station == Station.VAULT) return new Result(execute ? device.vault.export(level) : "vault_idle");
        if (station == Station.DRILL) return new Result(ResourceVault.drill(level, device, execute));
        if (station == Station.RECEIVER) return new Result("passive");
        if (station == Station.SPLITTER) return interfere(level, device, execute);
        if (station == Station.LAMINATOR || station == Station.CORE) {
            var fault = towerFault(level, pos, 2, -1);
            if (fault != null) return new Result("tower", fault, null, null);
        }
        if (station == Station.PEDESTAL) return new Result("passive");
        var input = PhaseStation.ingredients(level, device);
        var output = device.inventory.destination(level);
        if (station == Station.CORE) return core(level, device, input, output, execute);
        if (station == Station.PULSAR) return generate(level, device, input, execute, true);
        if (station == Station.RECOMBINER) return recombine(level, device, input, output, execute);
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
            var batch = new ItemBatch(input);
            if (!batch.take(recipe.inputs)) continue;
            if (recipe == Process.RECOVER && (device.tank.tier() < Technology.GRAVITON || device.tank.amount() < Beamline.COOLANT))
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

    static Process selectedRoute(int signal) {
        return signal >= 1 && signal <= LineUpgrade.ROUTES.size() ? LineUpgrade.ROUTES.get(signal - 1) : null;
    }

    private static Result recombine(ServerLevel level, MachineEntity device, Container input, Container output, boolean execute) {
        if (input.isEmpty()) return new Result("ingredients");
        var selected = selectedRoute(level.getBestNeighborSignal(device.getBlockPos()));
        Process match = null;
        ItemBatch feed = null;
        for (var recipe : LineUpgrade.ROUTES) {
            if (selected != null && selected != recipe) continue;
            var batch = new ItemBatch(input);
            if (!batch.take(recipe.inputs)) continue;
            if (match != null) return new Result("ambiguous");
            match = recipe;
            feed = batch;
        }
        if (match == null) return new Result("ingredients", null, selected, null);
        return finish(level, device, null, match, output, null, List.of(feed), execute);
    }

    private static Result experiment(ServerLevel level, MachineEntity machine, Frontier line, boolean execute) {
        var center = machine.getBlockPos();
        var recipe = FrontierRig.dial(level, center).process(line);
        var order = machine.delivery.plan();
        ItemBatch feed = null;
        if (execute && recipe == null) return new Result("detuned");
        if (recipe != null && order != null && recipe != order.recipe) return new Result("locked", null, order.recipe, null);
        if (recipe != null) {
            feed = new ItemBatch(PhaseStation.ingredients(level, machine));
            if (!feed.take(recipe.inputs)) {
                if (execute) return new Result("ingredients", null, recipe, null);
                feed = null;
            }
        }
        var check = FrontierRig.inspect(level, center, line);
        if (check.error() != null) return new Result(check.error(), check.fault(), recipe, null);
        if (recipe == null) return new Result("detuned");
        if (feed == null) return new Result("ingredients", null, recipe, null);
        for (var bank : check.cells()) {
            if (!bank.grid.stored().covers(recipe.cost)) return new Result("bank", bank.getBlockPos(), recipe, null);
        }
        var channel = switch (recipe) {
            case GRAVITINO -> FieldBank.Channel.GRAVITY;
            case INFLATON -> FieldBank.Channel.VACUUM;
            case PLANCK -> FieldBank.Channel.CURVATURE;
            default -> null;
        };
        if (channel != null && !machine.fields.fits(channel, machine.fields.scale(4))) return new Result("full");
        var result = finish(level, machine, null, recipe, machine.inventory.destination(level), null, List.of(feed), execute);
        if (result.status.equals("success")) {
            if (channel != null) machine.fields.receive(channel, machine.fields.scale(4));
            for (var bank : check.cells()) {
                bank.grid.spend(recipe.cost);
                bank.setChanged();
            }
        }
        return result;
    }

    static BlockPos towerFault(net.minecraft.world.level.Level level, BlockPos pos, int radius, int mask) {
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
                if (!level.isLoaded(target)) return target;
                var spec = ExtendedPowah.spec(level.getBlockState(target).getBlock());
                if (spec == null || !spec.family().equals("magnetic_coil") || spec.tier() < Technology.GRAVITON) return target;
            }
        }
        return null;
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
        var a = source.inventory.feed(level);
        var b = receiver.inventory.feed(level);
        var output = receiver.inventory.destination(level);
        var electrons = new ItemBatch(a);
        var positrons = new ItemBatch(b);
        if (!electrons.take(recipe.inputs.getFirst())) return new Result("electron", pos.below(), recipe, path);
        if (!positrons.take(recipe.inputs.getLast())) return new Result("positron", end.below(), recipe, path);
        return finish(level, source, receiver, recipe, output, path, List.of(electrons, positrons), execute);
    }

    private static List<Beamline.Part> yields(ServerLevel level, MachineEntity source, MachineEntity receiver, Process recipe) {
        var upgrade = LineUpgrade.forRecipe(recipe);
        if (upgrade == null) return recipe.outputs;
        var pos = receiver == null ? source.getBlockPos().above() : receiver.getBlockPos().south();
        if (!level.isLoaded(pos) || !level.getBlockState(pos).is(ExtendedPowah.UPGRADES.get(upgrade).get()))
            return recipe.outputs;
        return upgrade.products(recipe);
    }

    static void flash(ServerLevel level, MachineEntity source) {
        var packet = new net.minecraft.network.protocol.game.ClientboundBlockEventPacket(
                source.getBlockPos(), source.block(), LineBlock.BEAM, 0);
        for (var player : level.players())
            if (player.blockPosition().closerThan(source.getBlockPos(), 192)) player.connection.send(packet);
    }

    private static Result finish(ServerLevel level, MachineEntity source, MachineEntity receiver, Process recipe,
                                 Container output, BeamOptics.Layout path, List<ItemBatch> inputs, boolean execute) {
        if (!source.grid.stored().covers(recipe.cost))
            return new Result("power", source.getBlockPos(), recipe, path);
        if (receiver != null && !receiver.grid.stored().covers(recipe.cost))
            return new Result("power", receiver.getBlockPos(), recipe, path);
        var products = new ItemBatch(output);
        if (!products.give(yields(level, source, receiver, recipe)))
            return new Result("full", (receiver == null ? source : receiver).getBlockPos(), recipe, path);
        var plan = Stellar.from(recipe);
        if (plan != null && !source.delivery.complete()) {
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
        inputs.forEach(ItemBatch::commit);
        products.commit();
        if (plan != null) source.delivery.clear();
        source.setChanged();
        if (level.getGameTime() >= source.nextLineFlash) {
            source.nextLineFlash = level.getGameTime() + (Frontier.of(recipe.station) == null ? 12 : 60);
            if (path != null || Frontier.of(recipe.station) != null) flash(level, source);
            else source.signal(level, recipe == Process.CORE ? QuantumShow.CONDENSE : QuantumShow.HARVEST);
        }
        return new Result("success", null, recipe, path);
    }

    private static Result core(ServerLevel level, MachineEntity device, Container input,
                               Container sample, boolean execute) {
        if (sample != device.inventory.auxiliary || !sample.isEmpty() || device.synthesis.pending()) {
            var warehouse = MaterialStorage.adjacent(level, device.getBlockPos());
            var template = sample.getItem(0);
            boolean starting = !device.synthesis.pending();
            String status = device.synthesis.run(device, input, template, warehouse, execute);
            if (execute && starting && (status.equals("success") || status.equals("pending"))
                    && level.getGameTime() >= device.nextLineFlash) {
                device.nextLineFlash = level.getGameTime() + Chamber.PERIOD;
                device.signal(level, QuantumShow.CONDENSE);
            }
            return new Result(status);
        }
        return generate(level, device, input, execute, false);
    }

    private static Result generate(ServerLevel level, MachineEntity device, Container input,
                                   boolean execute, boolean pulsar) {
        if (!device.grid.stored().equals(Flux.EMPTY)) return new Result("buffered");
        var fuel = new ItemBatch(input);
        if (pulsar) {
            var modes = CompressionRig.modes(input);
            if (ArtificialStar.selected(input)) {
                if (!modes.isEmpty()) return new Result("compression_mixed");
                return ArtificialStar.ignite(level, device, fuel, execute);
            }
            if (modes.size() > 1) return new Result("compression_mixed");
            if (!modes.isEmpty()) return CompressionRig.ignite(level, device, input, modes.getFirst(), execute);
            if (!fuel.take(List.of(new Beamline.Part("left_winding"), new Beamline.Part("right_winding"))))
                return new Result("winding_fuel");
        } else if (!fuel.take(MatterSynthesis.FUEL)) return new Result("fuel");
        if (!pulsar && !device.fields.fits(FieldBank.Channel.ANTIMATTER, device.fields.scale(4))) return new Result("full");
        if (!execute) return new Result("generate");
        fuel.commit();
        if (!pulsar) device.fields.receive(FieldBank.Channel.ANTIMATTER, device.fields.scale(4));
        device.grid.credit(pulsar ? Beamline.flux(128) : Beamline.GENERATION);
        device.setChanged();
        if (level.getGameTime() >= device.nextLineFlash) {
            device.nextLineFlash = level.getGameTime() + 20;
            device.signal(level, QuantumShow.UPGRADE);
        }
        return new Result("success");
    }
}
