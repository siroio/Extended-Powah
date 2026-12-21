package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.Container;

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

    static ItemStack product(Technology.Spec spec) {
        return new ItemStack(MachineEntity.item("extendedpowah:" + spec.id()), spec.count());
    }

    static int grade(ServerLevel level, BlockPos center) {
        int grade = Technology.STAGES.size();
        var pos = new BlockPos.MutableBlockPos();
        for (var part : FRAME) {
            pos.setWithOffset(center, part.x(), part.y(), part.z());
            if (!level.isLoaded(pos)) return -1;
            var state = level.getBlockState(pos);
            if (!Accelerator.matches(state, part.kind())) return -1;
            if (part.kind() == Kind.COIL) {
                var coil = ExtendedPowah.spec(state.getBlock());
                grade = Math.min(grade, coil == null ? 0 : coil.tier());
            }
        }
        return grade;
    }

    private static int freeSlot(Container output) {
        for (int slot = 0; slot < output.getContainerSize(); slot++)
            if (output.getItem(slot).isEmpty()) return slot;
        return -1;
    }

    static void tick(ServerLevel level, MachineEntity machine) {
        var center = machine.getBlockPos();
        var job = machine.crafter.job;
        boolean interval = (level.getGameTime() + center.asLong()) % 20 == 0;
        if (job == null || job.ready()) {
            if (interval) poll(level, machine);
            return;
        }
        int grade = grade(level, center);
        if (grade < job.minimumCoil() || !PhaseStation.locked(level, center, job.spec(), null)) return;
        if (job.missing().signum() != 0) {
            boolean changed = AssemblyFeed.deliver(machine.inventory.feed(level), job, 0);
            changed |= AssemblyFeed.network(level, center, job);
            if (changed) machine.setChanged();
        }
        if (!job.advance(grade, machine.crafter.tuning)) return;
        machine.setChanged();
        if (job.ready()) {
            machine.signal(level, QuantumShow.CONDENSE);
            poll(level, machine);
        } else if (interval) machine.signal(level, QuantumShow.HARVEST);
    }

    static void poll(ServerLevel level, MachineEntity machine) {
        poll(level, machine, false);
    }

    static String poll(ServerLevel level, MachineEntity machine, boolean pulse) {
        var center = machine.getBlockPos();
        var job = machine.crafter.job;
        if (job != null && !job.ready()) {
            if (!pulse) return "job";
            if (grade(level, center) < job.minimumCoil()) return "frame";
            if (!PhaseStation.locked(level, center, job.spec(), null)) return "phase";
            if (job.missing().signum() > 0 && AssemblyFeed.withdraw(level, center, job)) machine.setChanged();
            return "job";
        }
        boolean automatic = pulse || level.hasNeighborSignal(center);
        if (job == null && !automatic) return "ingredients";
        var destination = machine.inventory.destination(level);
        if (!automatic && destination == machine.inventory.auxiliary
                && machine.inventory.feed(level) != machine.inventory.input) return "ingredients";
        int slot = freeSlot(destination);
        if (slot < 0) return "full";
        if (job != null) {
            destination.setItem(slot, machine.crafter.collect());
            destination.setChanged();
            machine.setChanged();
            if (pulse || !automatic || freeSlot(destination) < 0) return "success";
        }
        var source = PhaseStation.ingredients(level, machine);
        if (source.getItem(0).isEmpty()) return "ingredients";
        int grade = grade(level, center);
        if (grade < 0) return "frame";
        if (source.getItem(0).is(ExtendedPowah.ANTIPROTON.get())) {
            if (!Resonator.assemble(level, machine, grade, null, source.getItem(0).copy(), source.getItem(1).copy())) return "resonance";
            source.removeItem(0, 1);
            source.removeItem(1, 1);
            source.setChanged();
            destination.setItem(freeSlot(destination), ExtendedPowah.RESONATOR.toStack());
            destination.setChanged();
            return "success";
        } else {
            return craft(level, machine, null, grade, source.getItem(0), source.getItem(1), source, destination);
        }
    }

    static void operate(ServerLevel level, MachineEntity machine, ServerPlayer player) {
        var center = machine.getBlockPos();
        int grade = grade(level, center);
        if (grade < 0) {
            Accelerator.report(level, player, Accelerator.inspect(level, center, FRAME), "assembly");
            return;
        }
        var crafter = machine.crafter;
        var input = player.getMainHandItem();
        if (input.is(ExtendedPowah.ALLOY.get())) {
            if (crafter.tuning < Fabrication.MAX_TUNING && machine.grid.spend(Fabrication.tuningCost(crafter.tuning))) {
                crafter.tuning++;
                input.consume(1, player);
                machine.setChanged();
                machine.signal(level, QuantumShow.UPGRADE);
            }
            AssemblyDisplay.settings(player, crafter, grade);
        } else if (crafter.job != null) {
            var job = crafter.job;
            if (job.ready() && input.isEmpty()) {
                player.getInventory().placeItemBackInInventory(crafter.collect());
                machine.setChanged();
            } else {
                if (!job.ready() && !PhaseStation.locked(level, center, job.spec(), player)) {
                    player.sendSystemMessage(Component.translatable("message.extendedpowah.phase_wait"));
                    return;
                }
                if (!input.isEmpty() && input.getComponentsPatch().isEmpty() && job.missing().signum() > 0) {
                    var id = BuiltInRegistries.ITEM.getKey(input.getItem()).toString();
                    int added = job.accept(id, java.math.BigInteger.valueOf(input.getCount())).intValueExact();
                    if (added > 0) {
                        input.consume(added, player);
                        machine.setChanged();
                    }
                }
                AssemblyDisplay.progress(player, job, grade, crafter.tuning);
            }
        } else if (input.is(ExtendedPowah.ANTIPROTON.get())) {
            if (Resonator.assemble(level, machine, grade, player, input, player.getOffhandItem()))
                player.getInventory().placeItemBackInInventory(ExtendedPowah.RESONATOR.toStack());
        } else {
            craft(level, machine, player, grade, input, player.getOffhandItem(), machine.inventory.feed(level), null);
        }
        balance(machine, player);
    }

    private static String craft(ServerLevel level, MachineEntity machine, ServerPlayer player, int grade,
                              ItemStack input, ItemStack catalyst, Container source, Container destination) {
        boolean automatic = player == null;
        var spec = Technology.upgrade(BuiltInRegistries.ITEM.getKey(input.getItem()).toString());
        if (spec == null) {
            if (!automatic) AssemblyDisplay.settings(player, machine.crafter, grade);
            return "ingredients";
        }
        if (spec.tier() > Technology.GRAVITON && grade < spec.minimumCoil()) {
            if (!automatic) player.sendSystemMessage(Component.translatable("message.extendedpowah.coil", spec.minimumCoil(), grade));
            return "frame";
        }
        if (!ConsoleInventory.unpacked(input)) {
            if (!automatic) player.sendSystemMessage(Component.translatable("console.extendedpowah.unpack"));
            return "unpack";
        }
        if (!PhaseStation.locked(level, machine.getBlockPos(), spec, player)) {
            if (!automatic) player.sendSystemMessage(Component.translatable("message.extendedpowah.phase_wait"));
            return "phase";
        }
        var reagent = MachineEntity.item(spec.catalyst());
        var job = spec.manufactured() ? new Fabrication(spec) : null;
        if (input.getCount() < spec.inputCount() || !catalyst.is(reagent) || catalyst.getCount() < spec.catalystCount()
                || job != null && grade < job.minimumCoil() || !machine.grid.stored().covers(spec.cost())) {
            if (!automatic) {
                player.sendSystemMessage(Component.translatable("message.extendedpowah.formula", product(spec).getHoverName(),
                        spec.count(), spec.inputCount(), new ItemStack(reagent).getHoverName(), spec.catalystCount()));
                MachineControls.cost(player, spec.cost());
                if (job != null) AssemblyDisplay.preview(player, job, grade, machine.crafter.tuning);
            }
            return job != null && grade < job.minimumCoil() ? "frame"
                    : !machine.grid.stored().covers(spec.cost()) ? "power" : "formula";
        }
        if (ExtendedPowah.spec(input.getItem()) == null && MachineEntity.charged(input)) {
            if (!automatic) player.sendSystemMessage(Component.translatable("message.extendedpowah.drain"));
            return "drain";
        }
        if (!machine.grid.spend(spec.cost())) return "power";
        if (job != null) {
            machine.crafter.start(job, input);
            AssemblyFeed.deliver(source, job, automatic ? 2 : 0);
        }
        var result = job == null ? product(spec) : ItemStack.EMPTY;
        if (spec.gear()) {
            if (input.has(DataComponents.CUSTOM_NAME)) result.set(DataComponents.CUSTOM_NAME, input.get(DataComponents.CUSTOM_NAME));
            if (input.has(DataComponents.ENCHANTMENTS)) result.set(DataComponents.ENCHANTMENTS, input.get(DataComponents.ENCHANTMENTS));
        }
        if (job == null && spec.kind().equals("factory") && ExtendedPowah.spec(input.getItem()) != null)
            Factory.upgrade(input, result);
        if (automatic) {
            source.removeItem(0, spec.inputCount());
            source.removeItem(1, spec.catalystCount());
            source.setChanged();
            if (job == null) {
                destination.setItem(freeSlot(destination), result);
                destination.setChanged();
            }
        } else {
            input.consume(spec.inputCount(), player);
            catalyst.consume(spec.catalystCount(), player);
            if (job == null) player.getInventory().placeItemBackInInventory(result);
            else AssemblyDisplay.progress(player, job, grade, machine.crafter.tuning);
        }
        machine.setChanged();
        machine.signal(level, job == null ? QuantumShow.CONDENSE : QuantumShow.HARVEST);
        return job == null ? "success" : "job";
    }

    static void balance(MachineEntity machine, ServerPlayer player) {
        var balance = machine.grid.stored();
        boolean exact = player.isShiftKeyDown();
        if (machine.crafter != null) {
            player.sendSystemMessage(Component.translatable("message.extendedpowah.exact",
                    exact ? balance.energy().toString() : compact(balance.energy()),
                    exact ? balance.particles().toString() : compact(balance.particles())), !exact);
            return;
        }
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
