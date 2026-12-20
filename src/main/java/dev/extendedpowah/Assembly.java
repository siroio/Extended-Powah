package dev.extendedpowah;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static dev.extendedpowah.AcceleratorLayout.*;
import static dev.extendedpowah.PowerGrid.compact;

final class Assembly {
    static final List<Part> FRAME = frame();

    private static List<Part> frame() {
        var parts = new ArrayList<Part>();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != 3) continue;
                for (int y : List.of(-2, 2)) parts.add(new Part(x, y, z, Kind.PIPE));
                if (Math.abs(x * z) == 9) {
                    for (int y = -1; y <= 1; y++) parts.add(new Part(x, y, z, y == 0 ? Kind.CORE : Kind.COIL));
                }
            }
        }
        return List.copyOf(parts);
    }

    static void operate(ServerLevel level, MachineEntity machine, ServerPlayer player) {
        var input = player.getMainHandItem();
        var catalyst = player.getOffhandItem();
        var spec = Technology.upgrade(BuiltInRegistries.ITEM.getKey(input.getItem()).toString());
        var check = Accelerator.inspect(level, machine.getBlockPos(), FRAME);
        if (check.missing() != 0 || spec == null) {
            Accelerator.report(level, player, check, "assembly");
            balance(machine, player);
            return;
        }
        var product = new ItemStack(MachineEntity.item("extendedpowah:" + spec.id()), spec.count());
        var reagent = MachineEntity.item(spec.catalyst());
        if (input.getCount() < spec.inputCount() || !catalyst.is(reagent) || catalyst.getCount() < spec.catalystCount()
                || !machine.grid.stored().covers(spec.cost())) {
            player.sendSystemMessage(Component.translatable("message.extendedpowah.formula", product.getHoverName(),
                    spec.count(), spec.inputCount(), new ItemStack(reagent).getHoverName(), spec.catalystCount()));
            MachineControls.cost(player, spec.cost());
            balance(machine, player);
            return;
        }
        var previous = ExtendedPowah.spec(input.getItem());
        if (previous == null && MachineEntity.charged(input)) {
            player.sendSystemMessage(Component.translatable("message.extendedpowah.drain"));
            return;
        }
        var data = input.get(DataComponents.CUSTOM_DATA);
        if (data != null && spec.count() == 1 && (previous != null || input.is(ExtendedPowah.COLLECTOR.get().asItem())
                || input.is(ExtendedPowah.PRESS.get().asItem()))) product.set(DataComponents.CUSTOM_DATA, data);
        if (!machine.grid.spend(spec.cost())) return;
        input.consume(spec.inputCount(), player);
        catalyst.consume(spec.catalystCount(), player);
        player.getInventory().placeItemBackInInventory(product);
        machine.setChanged();
        machine.signal(level, QuantumShow.CONDENSE);
        balance(machine, player);
    }

    static void balance(MachineEntity machine, ServerPlayer player) {
        var balance = machine.grid.stored();
        boolean exact = player.isShiftKeyDown();
        if (machine.spec() != null && machine.spec().family().equals("thermo_generator")) {
            var tank = machine.tank;
            var name = tank.tier() == 0 ? Component.translatable("message.extendedpowah.empty")
                    : Component.translatable("fluid.extendedpowah." + QuantumCoolant.ALL.get(tank.tier() - 1).id);
            player.sendSystemMessage(Component.translatable("message.extendedpowah.thermo",
                    exact ? balance.energy().toString() : compact(balance.energy()), name, tank.amount(),
                    CoolantTank.CAPACITY, compact(machine.grid.multiplier())), !exact);
            return;
        }
        player.sendSystemMessage(Component.translatable("message.extendedpowah.balance",
                exact ? balance.energy().toString() : compact(balance.energy()),
                exact ? balance.particles().toString() : compact(balance.particles()),
                machine.fuel, machine.grid.coolant(), compact(machine.grid.multiplier())), !exact);
    }
}
