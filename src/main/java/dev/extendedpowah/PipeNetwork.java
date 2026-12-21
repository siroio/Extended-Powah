package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

import static dev.extendedpowah.Technology.Medium;
import static java.math.BigInteger.*;

final class PipeNetwork {
    private static final Direction[] SIDES = Direction.values();
    record Port(BlockPos pos, Direction face, int tier) {
        Technology.Stage stage() { return Technology.STAGES.get(tier - 1); }
    }

    static int rank(BlockState state, Medium medium) {
        if (state.is(ExtendedPowah.PIPE.get())) return medium == Medium.POWER || medium == Medium.QUARKS ? 5 : 0;
        if (state.getBlock() instanceof MachineBlock block && block.spec != null && block.spec.carries(medium))
            return block.spec.tier();
        return 0;
    }

    private enum Access { INTERNAL, PUMP, INSERT, EXTRACT }

    static List<Port> routes(ServerLevel level, BlockPos origin, Medium medium, boolean external) {
        return routes(level, origin, medium, external ? Access.PUMP : Access.INTERNAL);
    }

    static List<Port> endpoints(ServerLevel level, BlockPos cable, Medium medium, boolean extracting) {
        return routes(level, cable, medium, extracting ? Access.EXTRACT : Access.INSERT);
    }

    private record Exit(BlockPos pos, Direction face) {}

    private static List<Port> routes(ServerLevel level, BlockPos origin, Medium medium, Access mode) {
        boolean external = mode != Access.INTERNAL;
        var queue = new ArrayDeque<BlockPos>();
        var best = new HashMap<BlockPos, Integer>();
        var exits = new LinkedHashMap<Exit, Port>();
        queue.add(origin);
        int initial = external ? rank(level.getBlockState(origin), medium) : 0;
        best.put(origin, initial == 0 ? Technology.STAGES.size() : initial);
        boolean automatic = medium == Medium.FLUID && level.getBlockEntity(origin) instanceof MachineEntity device
                && FluidMachine.isGenerator(device);
        while (!queue.isEmpty()) {
            var current = queue.remove();
            int tier = best.get(current);
            boolean outlet = switch (mode) {
                case INTERNAL -> !current.equals(origin);
                case PUMP -> !current.equals(origin) && (automatic || !level.hasNeighborSignal(current));
                case INSERT -> current.equals(origin) || !level.hasNeighborSignal(current);
                case EXTRACT -> true;
            };
            for (var side : SIDES) {
                var next = current.relative(side);
                if (!level.isLoaded(next) || best.getOrDefault(next, 0) >= tier) continue;
                var state = level.getBlockState(next);
                int via = Math.min(tier, rank(state, medium));
                if (via > 0) {
                    if (via > best.getOrDefault(next, 0)) {
                        best.put(next, via);
                        queue.add(next);
                    }
                } else if (outlet && (state.hasBlockEntity() || external && !state.isAir())) {
                    if (state.getBlock() instanceof MachineBlock block && block.spec != null && block.spec.kind().equals("pipe")) continue;
                    if (!external && (!(level.getBlockEntity(next) instanceof MachineEntity target) || !target.accepts(level, medium))) continue;
                    var face = side.getOpposite();
                    var key = new Exit(next, mode == Access.EXTRACT || mode == Access.INSERT ? face : null);
                    var old = exits.get(key);
                    if (old == null || old.tier() < tier) exits.put(key, new Port(next, face, tier));
                }
            }
        }
        return List.copyOf(exits.values());
    }

    static MachineEntity firstSink(ServerLevel level, BlockPos origin) {
        for (var medium : List.of(Medium.POWER, Medium.QUARKS)) {
            var ports = routes(level, origin, medium, false);
            if (!ports.isEmpty()) return (MachineEntity) level.getBlockEntity(ports.getFirst().pos());
        }
        return null;
    }

    static MachineEntity funding(ServerLevel level, BlockPos origin, Flux cost) {
        var quarks = routes(level, origin, Medium.QUARKS, false).stream().map(Port::pos).collect(java.util.stream.Collectors.toSet());
        for (var port : routes(level, origin, Medium.POWER, false)) {
            if (quarks.contains(port.pos()) && level.getBlockEntity(port.pos()) instanceof MachineEntity target
                    && target.grid.stored().covers(cost)) return target;
        }
        return null;
    }

    static void push(ServerLevel level, GridMachine source) {
        distribute(level, source, false);
    }

    static void distribute(ServerLevel level, GridMachine source, boolean export) {
        for (var medium : List.of(Medium.POWER, Medium.QUARKS)) {
            boolean power = medium == Medium.POWER;
            var stored = source.grid.stored();
            var amount = power ? stored.energy() : stored.particles();
            if (amount.signum() == 0) continue;
            if (source.spec() != null && source.spec().kind().equals("storage")) amount = source.spec().stage().limit(amount);
            var ports = routes(level, source.getBlockPos(), medium, false);
            if (power && export) {
                var reserve = ports.isEmpty() ? ZERO : amount.shiftRight(1);
                exportPower(level, source, reserve);
                amount = amount.min(source.grid.stored().energy());
            }
            int remaining = ports.size();
            for (var port : ports) {
                var share = amount.add(valueOf(remaining - 1)).divide(valueOf(remaining--));
                var offer = port.stage().limit(share);
                if (offer.signum() == 0) break;
                var target = (MachineEntity) level.getBlockEntity(port.pos());
                var price = target.inputLimit();
                if (price != null) {
                    var balance = target.grid.stored();
                    offer = offer.min(power ? price.energy().subtract(balance.energy()) : price.particles().subtract(balance.particles()));
                    if (offer.signum() <= 0) continue;
                }
                source.grid.transfer(target.grid, power ? new Flux(offer, ZERO) : new Flux(ZERO, offer));
                amount = amount.subtract(offer);
                target.setChanged();
                source.setChanged();
            }
        }
    }

    private static void exportPower(ServerLevel level, GridMachine source, BigInteger reserve) {
        for (var to : endpoints(level, source.getBlockPos(), Medium.POWER, false)) {
            if (level.getBlockEntity(to.pos()) instanceof GridMachine) continue;
            var available = source.grid.stored().energy().subtract(reserve);
            if (available.signum() <= 0) break;
            int max = available.min(valueOf(Technology.powerBatch(to.tier()))).intValue();
            int sent = source.grid.export(amount -> MachineEntity.send(level, to.pos(), to.face(), Math.min(amount, max)));
            if (sent > 0) source.setChanged();
        }
    }

    static void pump(ServerLevel level, GridMachine source) {
        var origin = source.getBlockPos();
        if (!level.hasNeighborSignal(origin)) return;
        for (var medium : List.of(Medium.POWER, Medium.ITEM, Medium.FLUID)) {
            if (!source.spec().carries(medium)) continue;
            var outputs = medium == Medium.POWER ? endpoints(level, origin, medium, false) : routes(level, origin, medium, true);
            for (var dir : SIDES) {
                var pos = origin.relative(dir);
                if (!level.isLoaded(pos) || level.getBlockState(pos).isAir()) continue;
                if (level.getBlockEntity(pos) instanceof MachineEntity adjacent) {
                    if (medium == Medium.ITEM && adjacent.inventory == null && adjacent.vault == null || medium == Medium.POWER
                            || FluidMachine.isGenerator(adjacent)) continue;
                    if (FluidMachine.isTank(adjacent)) {
                        var destinations = outputs.stream().filter(to -> to.pos().distManhattan(origin) != 1).toList();
                        FluidMachine.distribute(level, adjacent, destinations);
                        continue;
                    }
                }
                if (rank(level.getBlockState(pos), medium) != 0) continue;
                var from = new Port(pos, dir.getOpposite(), source.spec().tier());
                int remaining = source.spec().batch(medium);
                for (var to : outputs) {
                    if (to.pos().equals(pos)) continue;
                    if (to.pos().distManhattan(origin) == 1
                            && (medium != Medium.POWER || !(level.getBlockEntity(to.pos()) instanceof GridMachine))) continue;
                    int limit = Math.min(remaining, Technology.batch(medium, to.tier()));
                    remaining -= Transfer.move(level, from, to, medium, limit);
                    if (remaining <= 0) break;
                }
            }
        }
    }
}
