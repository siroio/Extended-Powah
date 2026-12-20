package dev.extendedpowah;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import java.math.BigInteger;

record AssemblyFeed(BarrelBlockEntity source, int[] counts) {
    static AssemblyFeed plan(BarrelBlockEntity source, Fabrication job, boolean automatic) {
        int[] counts = new int[source == null ? 0 : source.getContainerSize()];
        for (int slot = automatic ? 2 : 0; slot < counts.length; slot++) {
            var stack = source.getItem(slot);
            if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            var offer = BigInteger.valueOf(stack.getCount());
            if (automatic) {
                for (var part : job.parts()) {
                    if (id.equals(part.item())) offer = offer.min(BigInteger.valueOf(part.seed()).subtract(job.stored(id)));
                }
            }
            counts[slot] = job.accept(id, offer).intValueExact();
        }
        return new AssemblyFeed(source, counts);
    }

    boolean take() {
        boolean changed = false;
        for (int slot = 0; slot < counts.length; slot++) {
            if (counts[slot] == 0) continue;
            source.removeItem(slot, counts[slot]);
            changed = true;
        }
        if (changed) source.setChanged();
        return changed;
    }
}
