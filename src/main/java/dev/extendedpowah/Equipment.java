package dev.extendedpowah;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.math.BigInteger;

final class Equipment {
    static void use(ServerLevel level, MachineEntity machine, ServerPlayer player) {
        var held = player.getMainHandItem();
        var spec = machine.spec();
        if (machine.factory != null) {
            machine.factory.status(machine, player);
            return;
        }
        if (spec.line().bulkFluid()) {
            FluidMachine.use(machine, player);
            return;
        }
        if (spec.family().equals("energizing_orb")) {
            Energizing.interact(level, machine, player);
            return;
        }
        if (held.isEmpty() && !player.isShiftKeyDown()
                && (spec.kind().equals("wireless") || spec.family().equals("ender_cell"))) {
            if (!Wireless.bind(level, machine, player)) player.sendSystemMessage(Component.translatable("message.extendedpowah.rejected"));
        } else if (spec.kind().equals("generator")) {
            if (spec.family().equals("thermo_generator") && QuantumCoolant.exchange(machine, player)) {
                machine.setChanged();
            } else if (held.is(ExtendedPowah.ALLOY.get())) {
                if (MachineControls.overclock(level, machine, player)) {
                    held.consume(1, player);
                    machine.setChanged();
                }
            } else Generator.fuel(machine, held, player);
            if (player.isShiftKeyDown()) MachineControls.cost(player, machine.grid.upgradeCost());
        } else if (spec.kind().equals("storage") || spec.kind().equals("charger") || spec.family().equals("ender_gate")) {
            exchange(machine, held, spec.family().equals("energy_discharger") || player.isShiftKeyDown());
        }
        Assembly.balance(machine, player);
    }

    static void tick(ServerLevel level, GridMachine machine) {
        var spec = machine.spec();
        if (spec.kind().equals("generator")) Generator.produce(level, machine);
        if (!machine.resonant && (level.getGameTime() + machine.getBlockPos().asLong()) % 4 != 0) return;
        switch (spec.family()) {
            case "ender_gate" -> Wireless.pull(level, machine);
            case "player_transmitter" -> Wireless.charge(level, machine);
            case "energizing_rod" -> Energizing.transmit(level, machine);
            case "energy_hopper", "energy_discharger" -> {
                for (var direction : Direction.values()) {
                    var pos = machine.getBlockPos().relative(direction);
                    if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof Container container)
                        chargeContents(machine, container, spec.family().equals("energy_discharger"));
                }
            }
        }
        if (machine.emitting()) machine.output(level);
    }

    static void chargeContents(GridMachine machine, Container container, boolean discharge) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (!discharge && machine.grid.stored().energy().signum() == 0) break;
            var stack = container.getItem(i);
            if (stack.isEmpty()) continue;
            if (exchange(machine, stack, discharge)) container.setChanged();
        }
    }

    static boolean exchange(GridMachine machine, ItemStack item, boolean discharge) {
        if (item.isEmpty()) return false;
        if (Battery.isBattery(item)) return Battery.exchange(machine, item, discharge);
        int limit = machine.spec().batch(Technology.Medium.POWER);
        if (!discharge) limit = machine.grid.stored().energy().min(BigInteger.valueOf(limit)).intValue();
        int moved = Transfer.exchange(item, discharge, limit);
        if (moved <= 0) return false;
        var flux = new Flux(BigInteger.valueOf(moved), BigInteger.ZERO);
        if (discharge) machine.grid.credit(flux);
        else machine.grid.spend(flux);
        machine.setChanged();
        return true;
    }
}
