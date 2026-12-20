package dev.extendedpowah;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.math.BigInteger;

import static java.math.BigInteger.ZERO;

final class Battery {
    static boolean isBattery(ItemStack stack) {
        var spec = ExtendedPowah.spec(stack.getItem());
        return spec != null && spec.kind().equals("portable");
    }

    static BigInteger read(ItemStack stack) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return MachineEntity.amount(data.copyTag(), "energy");
    }

    static CustomData write(ItemStack stack, BigInteger amount) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putByteArray("energy", amount.toByteArray());
        return CustomData.of(tag);
    }

    static boolean exchange(GridMachine machine, ItemStack stack, boolean discharge) {
        var spec = ExtendedPowah.spec(stack.getItem());
        var balance = read(stack);
        var source = discharge ? balance : machine.grid.stored().energy();
        var amount = spec.stage().limit(source);
        if (machine.spec() != null) amount = machine.spec().stage().limit(amount);
        if (amount.signum() <= 0) return false;
        var flux = new Flux(amount, ZERO);
        if (discharge) machine.grid.credit(flux);
        else if (!machine.grid.spend(flux)) return false;
        stack.set(DataComponents.CUSTOM_DATA, write(stack, discharge ? balance.subtract(amount) : balance.add(amount)));
        machine.setChanged();
        return true;
    }
}
