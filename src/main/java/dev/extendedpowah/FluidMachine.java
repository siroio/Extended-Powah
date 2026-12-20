package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;

import static dev.extendedpowah.BulkLiquid.Kind;
import static dev.extendedpowah.Technology.Medium.FLUID;

final class FluidMachine {
    private static final int BUCKET = 1000;
    private static final Direction[] SIDES = Direction.values();

    static boolean isTank(GridMachine machine) {
        return machine.spec() != null && machine.spec().family().equals("quantum_fluid_tank");
    }

    static boolean isGenerator(GridMachine machine) {
        return machine.spec() != null && machine.spec().line().bulkFluid() && !isTank(machine);
    }

    static Kind product(GridMachine machine) {
        return machine.spec().family().equals("infinite_water_generator") ? Kind.WATER : Kind.LAVA;
    }

    static Fluid fluid(Kind kind) {
        return switch (kind) {
            case WATER -> Fluids.WATER;
            case LAVA -> Fluids.LAVA;
            case NONE -> Fluids.EMPTY;
        };
    }

    static Kind kind(Fluid fluid) {
        if (fluid == Fluids.WATER) return Kind.WATER;
        if (fluid == Fluids.LAVA) return Kind.LAVA;
        return Kind.NONE;
    }

    static void generate(ServerLevel level, GridMachine machine) {
        if (!isGenerator(machine) || machine.stock().amount() == 0) return;
        var origin = machine.getBlockPos();
        LinkedHashMap<BlockPos, PipeNetwork.Port> outputs = null;
        boolean connected = false;
        for (var side : SIDES) {
            var pos = origin.relative(side);
            if (!level.isLoaded(pos)) continue;
            var state = level.getBlockState(pos);
            if (state.isAir()) continue;
            if (state.getBlock() instanceof ConduitBlock pipe) {
                if (pipe.spec.carries(FLUID)) connected = true;
            } else if (Transfer.hasFluidPort(level, pos, side.getOpposite())) {
                if (outputs == null) outputs = new LinkedHashMap<>();
                outputs.put(pos, new PipeNetwork.Port(pos, side.getOpposite(), Technology.STAGES.size()));
            }
        }
        if (connected) {
            if (outputs == null) outputs = new LinkedHashMap<>();
            for (var port : PipeNetwork.routes(level, origin, FLUID, true)) outputs.putIfAbsent(port.pos(), port);
        }
        if (outputs != null && !outputs.isEmpty()) distribute(level, machine, outputs.values());
    }

    private record Destination(MachineEntity tank, long limit) {}

    static void distribute(ServerLevel level, GridMachine machine, Collection<PipeNetwork.Port> outputs) {
        var kind = machine.stock().kind();
        if (kind == Kind.NONE) return;
        var origin = machine.getBlockPos();
        var from = new PipeNetwork.Port(origin, Direction.UP, Technology.STAGES.size());
        var tanks = new ArrayList<Destination>();
        for (var port : outputs) {
            if (origin.equals(port.pos())) continue;
            if (level.getBlockEntity(port.pos()) instanceof MachineEntity target) {
                if (isTank(target)) {
                    long limit = Math.min(machine.stock().offer(port.tier()), target.stock().roomFor(kind));
                    if (limit > 0) tanks.add(new Destination(target, limit));
                }
                continue;
            }
            Transfer.move(level, from, port, FLUID, Technology.fluidBatch(port.tier()));
            if (machine.stock().amount() == 0) return;
        }
        tanks.sort(java.util.Comparator.comparingLong(Destination::limit));
        int remaining = tanks.size();
        for (var destination : tanks) {
            var target = destination.tank();
            long share = Math.ceilDiv(machine.stock().amount(), remaining--);
            long moved = Math.min(share, Math.min(destination.limit(), target.stock().roomFor(kind)));
            if (moved == 0) continue;
            target.updateStock(target.stock().add(kind, moved));
            machine.updateStock(machine.stock().remove(moved));
            target.setChanged();
            if (isTank(machine)) machine.setChanged();
        }
    }

    static void use(GridMachine machine, ServerPlayer player) {
        var held = player.getMainHandItem();
        var stock = machine.stock();
        if (held.is(Items.BUCKET) && stock.amount() >= BUCKET) {
            exchange(machine, player, stock.remove(BUCKET), new ItemStack(fluid(stock.kind()).getBucket()));
        } else if (isTank(machine)) {
            var input = held.is(Items.WATER_BUCKET) ? Kind.WATER : held.is(Items.LAVA_BUCKET) ? Kind.LAVA : Kind.NONE;
            if (stock.roomFor(input) >= BUCKET) exchange(machine, player, stock.add(input, BUCKET), new ItemStack(Items.BUCKET));
        }
        String label = switch (isGenerator(machine) ? product(machine) : machine.stock().kind()) {
            case WATER -> "block.minecraft.water";
            case LAVA -> "block.minecraft.lava";
            case NONE -> "message.extendedpowah.fluid_empty";
        };
        long amount = machine.stock().amount();
        boolean exact = player.isShiftKeyDown();
        String key = isGenerator(machine) ? "fluid_supply" : "fluid_store";
        player.sendSystemMessage(Component.translatable("message.extendedpowah." + key, Component.translatable(label),
                Long.toString(amount)), !exact);
    }

    private static void exchange(GridMachine machine, ServerPlayer player, BulkLiquid next, ItemStack result) {
        machine.updateStock(next);
        if (isTank(machine)) machine.setChanged();
        player.getMainHandItem().consume(1, player);
        if (!player.hasInfiniteMaterials() || !player.getInventory().contains(result))
            player.getInventory().placeItemBackInInventory(result);
    }
}
