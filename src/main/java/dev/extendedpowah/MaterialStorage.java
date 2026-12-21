package dev.extendedpowah;

import appeng.api.config.Actionable;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.math.BigInteger;

interface MaterialStorage {
    long extract(ItemStack item, long count, boolean simulate);
    long insert(ItemStack item, long count, boolean simulate);

    default BigInteger take(String id, BigInteger request) {
        var item = MachineEntity.item(id).getDefaultInstance();
        var total = BigInteger.ZERO;
        for (int n = 0; n < 11 && total.compareTo(request) < 0; n++) {
            long amount = request.subtract(total).min(BigInteger.valueOf(Long.MAX_VALUE)).longValueExact();
            long taken = extract(item, amount, false);
            if (taken <= 0) break;
            total = total.add(BigInteger.valueOf(taken));
            if (taken < amount) break;
        }
        return total;
    }

    static MaterialStorage adjacent(ServerLevel level, BlockPos origin) {
        for (var dir : Direction.Plane.HORIZONTAL) {
            var store = at(level, origin.relative(dir), dir.getOpposite());
            if (store != null) return store;
        }
        return null;
    }

    static MaterialStorage at(ServerLevel level, BlockPos pos, Direction side) {
        var vault = ResourceVault.find(level, pos);
        return vault == null ? external(level, pos, side) : vault;
    }

    static MaterialStorage external(ServerLevel level, BlockPos pos, Direction side) {
        if (!level.isLoaded(pos)) return null;
        var id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
        if (id.equals("ae2:interface")) {
            var node = GridHelper.getExposedNode(level, pos, side);
            if (node == null || !node.isActive()) return null;
            return me(node.getGrid().getStorageService().getInventory());
        }
        return MachineEntity.qio(level, pos, id);
    }

    static MaterialStorage me(MEStorage storage) {
        return new MaterialStorage() {
            public long extract(ItemStack item, long count, boolean simulate) {
                return storage.extract(AEItemKey.of(item), count,
                        simulate ? Actionable.SIMULATE : Actionable.MODULATE, IActionSource.empty());
            }

            public long insert(ItemStack item, long count, boolean simulate) {
                return storage.insert(AEItemKey.of(item), count,
                        simulate ? Actionable.SIMULATE : Actionable.MODULATE, IActionSource.empty());
            }
        };
    }
}
