package dev.extendedpowah;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.io.IOException;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public final class FieldRenderer {
    private static PostChain filter;
    private static int width;
    private static int height;
    private static boolean disabled;

    @SubscribeEvent
    public static void onReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            if (filter != null) filter.close();
            filter = null;
            disabled = false;
        });
    }

    @SubscribeEvent
    public static void afterLevel(RenderLevelStageEvent event) {
        if (disabled || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var field = QuantumVisuals.field(event.getCamera().getPosition(), event.getModelViewMatrix(), event.getProjectionMatrix(), partial, false);
        if (field == null) return;
        var mc = Minecraft.getInstance();
        var target = mc.getMainRenderTarget();
        try {
            if (filter == null) {
                filter = new PostChain(mc.getTextureManager(), mc.getResourceManager(), target,
                        ResourceLocation.fromNamespaceAndPath(ExtendedPowah.ID, "shaders/post/refraction.json"));
                width = height = 0;
            }
            if (target.width != width || target.height != height) {
                width = target.width;
                height = target.height;
                filter.resize(width, height);
            }
            filter.setUniform("CenterX", field.u());
            filter.setUniform("CenterY", field.v());
            filter.setUniform("Radius", field.radius());
            filter.setUniform("Pulse", field.strength());
            filter.setUniform("NearDepth", field.nearDepth());
            filter.setUniform("Phase", field.phase());
            filter.setUniform("Shear", field.shear());
            filter.setUniform("Spectrum", field.spectrum());
            RenderSystem.disableBlend();
            RenderSystem.resetTextureMatrix();
            filter.process(partial);
        } catch (IOException | RuntimeException failure) {
            LogUtils.getLogger().warn("Disabling Extended Powah refraction until resource reload", failure);
            disabled = true;
        } finally {
            target.bindWrite(true);
        }
    }
}
