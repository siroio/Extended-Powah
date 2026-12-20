package dev.extendedpowah;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public final class CoolantRenderer {
    @SubscribeEvent
    public static void register(RegisterFluidModelsEvent event) {
        for (var coolant : QuantumCoolant.ALL) {
            var still = new Material(Identifier.fromNamespaceAndPath(ExtendedPowah.ID, "block/" + coolant.id + "_still"));
            var flow = new Material(Identifier.fromNamespaceAndPath(ExtendedPowah.ID, "block/" + coolant.id + "_flow"));
            event.register(new FluidModel.Unbaked(still, flow, null, null, null), coolant.source, coolant.flowing);
        }
    }
}
