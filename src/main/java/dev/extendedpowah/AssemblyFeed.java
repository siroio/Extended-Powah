package dev.extendedpowah;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;

import java.math.BigInteger;

final class AssemblyFeed {
    static boolean deliver(Container source, Fabrication job, int firstSlot) {
        if (source == null) return false;
        boolean changed = false;
        for (int slot = firstSlot; slot < source.getContainerSize(); slot++) {
            var stack = source.getItem(slot);
            if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            var accepted = job.accept(id, BigInteger.valueOf(stack.getCount()));
            if (accepted.signum() == 0) continue;
            source.removeItem(slot, accepted.intValueExact());
            changed = true;
        }
        if (changed) source.setChanged();
        return changed;
    }

    static boolean network(ServerLevel level, BlockPos pos, Fabrication job) {
        return level.hasNeighborSignal(pos) && withdraw(level, pos, job);
    }

    static boolean withdraw(ServerLevel level, BlockPos pos, Fabrication job) {
        boolean changed = false;
        for (var side : Direction.Plane.HORIZONTAL) {
            if (job.missing().signum() == 0) break;
            var store = MaterialStorage.at(level, pos.relative(side), side.getOpposite());
            if (store instanceof ResourceVault vault) {
                for (var part : job.parts()) {
                    var request = part.amount().subtract(job.stored(part.item()));
                    if (request.signum() > 0) changed |= job.accept(part.item(), vault.take(part.item(), request)).signum() > 0;
                }
            } else if (store != null) changed |= job.withdraw((id, requested) ->
                    store.extract(MachineEntity.item(id).getDefaultInstance(), requested, false));
        }
        return changed;
    }
}
