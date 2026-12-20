package dev.extendedpowah;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

final class AssemblyCrafter {
    int tuning;
    Fabrication job;
    private CustomData payload;

    void start(Fabrication next, ItemStack input) {
        job = next;
        if (ExtendedPowah.spec(input.getItem()) != null || input.is(ExtendedPowah.COLLECTOR.get().asItem())
                || input.is(ExtendedPowah.PRESS.get().asItem())) payload = input.get(DataComponents.CUSTOM_DATA);
    }

    ItemStack collect() {
        if (job == null || !job.ready()) return ItemStack.EMPTY;
        var product = Assembly.product(job.spec());
        if (payload != null) product.set(DataComponents.CUSTOM_DATA, payload);
        job = null;
        payload = null;
        return product;
    }

    void save(CompoundTag tag) {
        tag.putLong("matrixTuning", tuning);
        if (job == null) return;
        tag.putString("matrixRecipe", job.spec().id());
        tag.putLong("matrixWork", job.work());
        tag.putLong("matrixDelivered", job.ready() ? 2 : 1);
        for (var part : job.parts()) tag.putByteArray("matrix." + part.item(), job.stored(part.item()).toByteArray());
        if (payload != null) tag.put("matrixPayload", payload.copyTag());
    }

    void load(CompoundTag tag) {
        tuning = Math.clamp(QuantumKey.readLong(tag, "matrixTuning"), 0, Fabrication.MAX_TUNING);
        job = null;
        payload = null;
        var spec = Technology.byId(MachineEntity.text(tag, "matrixRecipe"));
        if (spec == null || !spec.manufactured()) return;
        job = new Fabrication(spec);
        long status = QuantumKey.readLong(tag, "matrixDelivered");
        long work = QuantumKey.readLong(tag, "matrixWork");
        if (status == 2 || status == 0 && job.legacyFinished(work)) {
            job.restoreProduct();
        } else if (status == 1) {
            for (var part : job.parts()) job.accept(part.item(), MachineEntity.amount(tag, "matrix." + part.item()));
            job.restoreWork(work);
        } else {
            for (int i = 0; i < 5; i++) {
                var part = job.parts().get(i);
                var minimum = java.math.BigInteger.valueOf((16 >> i) << (spec.tier() - 1));
                job.accept(part.item(), MachineEntity.amount(tag, "matrix." + part.item()).min(minimum));
            }
        }
        if (tag.contains("matrixPayload")) payload = CustomData.of(MachineEntity.compound(tag, "matrixPayload"));
    }
}
