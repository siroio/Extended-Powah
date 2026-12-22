package dev.extendedpowah;

import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.Container;

import java.math.BigInteger;

import static java.math.BigInteger.valueOf;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

final class Factory {
    private static final int WORK_DISPLAY_TICKS = 10;
    private int displayTicks;
    private String pending = "";
    private long remaining;
    BigInteger processed = BigInteger.ZERO;

    static BigInteger peak(GridMachine machine) {
        return Throughput.cost(Industry.fee(machine.spec().family()), capacity(machine));
    }

    void save(CompoundTag tag) {
        if (remaining == 0) return;
        tag.putString("factoryOutput", pending);
        tag.putLong("factoryCount", remaining);
    }

    void load(CompoundTag tag) {
        pending = MachineEntity.text(tag, "factoryOutput");
        remaining = pending.isEmpty() ? 0 : Math.max(0, QuantumKey.readLong(tag, "factoryCount"));
    }

    static ItemStack recipe(ServerLevel level, Technology.Spec spec, ItemStack input) {
        String family = spec.family();
        if (input.isEmpty() || !input.getComponentsPatch().isEmpty()) return ItemStack.EMPTY;
        String id = BuiltInRegistries.ITEM.getKey(input.getItem()).toString();
        var recipe = Industry.recipe(family, id);
        if (recipe != null) {
            var part = Components.ITEMS.get(recipe.output());
            if (part != null && spec.rank() < part.minimum()) return ItemStack.EMPTY;
            return new ItemStack(MachineEntity.item(recipe.output()), recipe.count());
        }
        if (!family.equals("electric_smelter")) return ItemStack.EMPTY;
        var output = MachineEntity.smelt(level, input);
        return output.getComponentsPatch().isEmpty() ? output : ItemStack.EMPTY;
    }

    static ItemStack upgrade(ItemStack source, ItemStack result) {
        var spec = ExtendedPowah.spec(result.getItem());
        if (spec != null && spec.gear()) return FieldGear.upgrade(source, result);
        var data = source.get(DataComponents.CUSTOM_DATA);
        if (data != null) result.set(DataComponents.CUSTOM_DATA, data);
        var inventory = source.get(DataComponents.CONTAINER);
        if (inventory != null) result.set(DataComponents.CONTAINER, inventory);
        return result;
    }

    static BigInteger capacity(GridMachine machine) {
        var base = Industry.capacity(machine.spec());
        return machine.resonant ? base.max(valueOf(Long.MAX_VALUE)).multiply(valueOf(Resonator.PASSES)) : base;
    }

    void status(GridMachine machine, ServerPlayer player) {
        var spec = machine.spec();
        player.sendSystemMessage(Component.translatable("message.extendedpowah.factory",
                Industry.fee(spec.family()).toString(), capacity(machine).toString(),
                machine.grid.stored().energy().toString(), peak(machine).toString(), processed.toString()));
        if (remaining > 0) player.sendSystemMessage(Component.translatable("message.extendedpowah.backlog",
                new ItemStack(MachineEntity.item(pending)).getHoverName(), remaining));
    }

    void tick(ServerLevel level, GridMachine machine) {
        machine.control.status = "ingredients";
        runBatch(level, machine);
        if (remaining > 0) machine.control.status = "full";
        var state = machine.getBlockState();
        boolean working = displayTicks > 0;
        if (working) displayTicks--;
        if (state.getValue(LIT) != working) {
            level.setBlock(machine.getBlockPos(), state.setValue(LIT, working), Block.UPDATE_CLIENTS);
        }
    }

    private void runBatch(ServerLevel level, GridMachine machine) {
        var pos = machine.getBlockPos();
        if (remaining == 0 && machine.grid.stored().energy().compareTo(Industry.fee(machine.spec().family())) < 0) {
            machine.control.status = "power";
            return;
        }
        var source = machine.inventory.feed(level);
        boolean remote = level.hasNeighborSignal(pos);
        MaterialStorage storage = null;
        if (remote) {
            for (var side : Direction.Plane.HORIZONTAL) {
                storage = MaterialStorage.at(level, pos.relative(side), side.getOpposite());
                if (storage != null) break;
            }
        } else storage = new LocalStorage(source, machine.inventory.destination(level));
        if (storage == null) { machine.control.status = "warehouse"; return; }
        if (remaining > 0) {
            flush(machine, storage);
            return;
        }
        for (int slot = 0; slot < (remote ? 1 : source.getContainerSize()); slot++) {
            var input = source.getItem(slot);
            if (input.isEmpty()) continue;
            var output = recipe(level, machine.spec(), input);
            if (output.isEmpty()) continue;
            var before = machine.grid.stored().energy();
            process(machine, storage, input.copyWithCount(1), output);
            if (machine.grid.stored().energy().compareTo(before) < 0) machine.control.report(level.getGameTime(), "success");
            return;
        }
    }

    void process(GridMachine machine, MaterialStorage storage, ItemStack input, ItemStack output) {
        if (remaining > 0) {
            flush(machine, storage);
            return;
        }
        var spec = machine.spec();
        var fee = Industry.fee(spec.family());
        var budget = Throughput.affordable(fee, machine.grid.stored().energy()).min(capacity(machine));
        if (budget.signum() == 0) {
            machine.control.status = "power";
            return;
        }
        if (storage instanceof ResourceVault vault) {
            var used = vault.process(input, output, budget);
            if (used.signum() == 0 && vault.count(ResourceVault.key(input)).signum() > 0)
                machine.control.status = "full";
            if (used.signum() > 0) {
                processed = used;
                machine.grid.spend(new Flux(Throughput.cost(fee, used), BigInteger.ZERO));
                displayTicks = WORK_DISPLAY_TICKS;
                machine.setChanged();
            }
            return;
        }
        int yield = output.getCount();
        var result = output.copyWithCount(1);
        long max = Long.MAX_VALUE / yield;
        int passes = machine.resonant ? Resonator.PASSES : 1;
        processed = BigInteger.ZERO;
        var paid = BigInteger.ZERO;
        for (int pass = 0; pass < passes && processed.compareTo(budget) < 0; pass++) {
            long request = budget.subtract(processed).min(valueOf(max)).longValueExact();
            long available = storage.extract(input, request, true);
            if (available <= 0) return;
            long space = storage.insert(result, Math.multiplyExact(available, yield), true);
            long offer = Math.min(available, space / yield);
            if (offer <= 0) { machine.control.status = "full"; return; }
            long taken = storage.extract(input, offer, false);
            if (taken <= 0) return;
            displayTicks = WORK_DISPLAY_TICKS;
            processed = processed.add(valueOf(taken));
            var total = Throughput.cost(fee, processed);
            machine.grid.spend(new Flux(total.subtract(paid), BigInteger.ZERO));
            paid = total;
            pending = BuiltInRegistries.ITEM.getKey(output.getItem()).toString();
            remaining = Math.multiplyExact(taken, yield);
            machine.setChanged();
            flush(machine, storage);
            if (remaining > 0 || taken < max) return;
        }
    }

    private void flush(GridMachine machine, MaterialStorage storage) {
        long moved = storage.insert(new ItemStack(MachineEntity.item(pending)), remaining, false);
        if (moved <= 0) return;
        remaining -= moved;
        if (remaining == 0) pending = "";
        machine.setChanged();
    }

    private record LocalStorage(Container input, Container output) implements MaterialStorage {
        public long extract(ItemStack item, long count, boolean simulate) {
            long taken = 0;
            for (int slot = 0; slot < input.getContainerSize() && taken < count; slot++) {
                var stack = input.getItem(slot);
                if (!ItemStack.isSameItemSameComponents(item, stack)) continue;
                int n = (int) Math.min(count - taken, stack.getCount());
                if (!simulate) input.removeItem(slot, n);
                taken += n;
            }
            if (!simulate && taken > 0) input.setChanged();
            return taken;
        }

        public long insert(ItemStack item, long count, boolean simulate) {
            long added = 0;
            for (int slot = 0; slot < output.getContainerSize() && added < count; slot++) {
                var stack = output.getItem(slot);
                if (!stack.isEmpty() && !ItemStack.isSameItemSameComponents(item, stack)) continue;
                int space = item.getMaxStackSize() - stack.getCount();
                if (space <= 0) continue;
                int n = (int) Math.min(count - added, space);
                if (!simulate) output.setItem(slot, item.copyWithCount(stack.getCount() + n));
                added += n;
            }
            if (!simulate && added > 0) output.setChanged();
            return added;
        }
    }
}
