package dev.extendedpowah;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import java.math.BigInteger;
import java.util.List;

import static dev.extendedpowah.Beamline.*;

final class MatterSynthesis {
    static final List<Part> REAGENTS = List.of(new Part("photonic_lattice"), new Part("phonon_crystal"));
    static final List<Part> FUEL = List.of(new Part("muon_catalyst"), new Part("tau_condensate"));
    private String material = "";
    private BigInteger remaining = BigInteger.ZERO;

    boolean pending() { return remaining.signum() > 0; }
    BigInteger remaining() { return remaining; }
    ItemStack product() { return new ItemStack(MachineEntity.item(material)); }

    void save(CompoundTag tag) {
        if (!pending()) return;
        tag.putString("lotMaterial", material);
        tag.putByteArray("lotRemaining", remaining.toByteArray());
    }

    void load(CompoundTag tag) {
        material = MachineEntity.text(tag, "lotMaterial");
        remaining = materials().contains(material) ? MachineEntity.amount(tag, "lotRemaining").min(LOT) : BigInteger.ZERO;
    }

    String run(GridMachine core, BarrelBlockEntity input, ItemStack sample, MaterialStorage storage, boolean execute) {
        if (storage == null) return "warehouse";
        if (!pending()) {
            if (sample.isEmpty() || !sample.getComponentsPatch().isEmpty()) return "sample";
            var id = BuiltInRegistries.ITEM.getKey(sample.getItem()).toString();
            if (!materials().contains(id)) return "sample";
            if (input == null) return "input";
            var batch = new BarrelBatch(input);
            if (!batch.take(REAGENTS)) return "reagents";
            if (!core.grid.stored().covers(SYNTHESIS)) return "power";
            if (storage.insert(sample.copyWithCount(1), Long.MAX_VALUE, true) <= 0) return "full";
            if (!execute) return "ready";
            core.grid.spend(SYNTHESIS);
            batch.commit();
            material = id;
            remaining = LOT;
            core.setChanged();
        }
        if (!execute) return "pending";
        var stack = product();
        for (int step = 0; step < 11 && pending(); step++) {
            long request = remaining.min(BigInteger.valueOf(Long.MAX_VALUE)).longValueExact();
            long delivered = storage.insert(stack, request, false);
            if (delivered <= 0) break;
            remaining = remaining.subtract(BigInteger.valueOf(delivered));
            core.setChanged();
            if (delivered < request) break;
        }
        return pending() ? "pending" : "success";
    }
}
