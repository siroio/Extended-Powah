package dev.extendedpowah;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import java.util.List;

final class BarrelBatch {
    private final BarrelBlockEntity barrel;
    private final ItemStack[] changes;

    BarrelBatch(BarrelBlockEntity barrel) {
        this.barrel = barrel;
        changes = new ItemStack[barrel.getContainerSize()];
    }

    private ItemStack at(int slot) {
        return changes[slot] == null ? barrel.getItem(slot) : changes[slot];
    }

    static ItemStack stack(Beamline.Part part) {
        return new ItemStack(MachineEntity.item("extendedpowah:" + part.id()), part.count());
    }

    boolean take(List<Beamline.Part> parts) {
        for (var part : parts) if (!take(part)) return false;
        return true;
    }

    boolean take(Beamline.Part part) {
        var expected = stack(part);
        int left = part.count();
        for (int i = 0; i < changes.length && left > 0; i++) {
            var stored = at(i);
            if (!ItemStack.isSameItemSameComponents(stored, expected)) continue;
            int used = Math.min(stored.getCount(), left);
            changes[i] = stored.copyWithCount(stored.getCount() - used);
            left -= used;
        }
        return left == 0;
    }

    boolean give(List<Beamline.Part> parts) {
        for (var part : parts) {
            var result = stack(part);
            int left = part.count();
            for (int pass = 0; pass < 2 && left > 0; pass++) {
                for (int i = 0; i < changes.length && left > 0; i++) {
                    var stored = at(i);
                    if (pass == 0 ? !ItemStack.isSameItemSameComponents(stored, result) : !stored.isEmpty()) continue;
                    int added = Math.min(left, result.getMaxStackSize() - stored.getCount());
                    if (added <= 0) continue;
                    changes[i] = result.copyWithCount(stored.getCount() + added);
                    left -= added;
                }
            }
            if (left != 0) return false;
        }
        return true;
    }

    void commit() {
        for (int i = 0; i < changes.length; i++)
            if (changes[i] != null) barrel.setItem(i, changes[i]);
        barrel.setChanged();
    }
}
