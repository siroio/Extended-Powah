package dev.extendedpowah;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public final class CoolantRenderer {
    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        for (var coolant : QuantumCoolant.ALL) {
            var still = ResourceLocation.fromNamespaceAndPath(ExtendedPowah.ID, "block/" + coolant.id + "_still");
            var flow = ResourceLocation.fromNamespaceAndPath(ExtendedPowah.ID, "block/" + coolant.id + "_flow");
            event.registerFluidType(new IClientFluidTypeExtensions() {
                @Override public ResourceLocation getStillTexture() { return still; }
                @Override public ResourceLocation getFlowingTexture() { return flow; }
            }, coolant.type.get());
        }
    }
}
