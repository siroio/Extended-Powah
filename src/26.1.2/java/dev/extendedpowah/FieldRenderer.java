package dev.extendedpowah;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.system.MemoryStack;

import java.util.OptionalInt;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public final class FieldRenderer {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(ExtendedPowah.ID, "pipeline/refraction"))
            .withVertexShader("core/screenquad")
            .withFragmentShader(Identifier.fromNamespaceAndPath(ExtendedPowah.ID, "core/refraction"))
            .withSampler("DiffuseSampler").withSampler("SceneDepth")
            .withUniform("Field", UniformType.UNIFORM_BUFFER)
            .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
            .build();
    private static TextureTarget scene;
    private static GpuBuffer data;
    private static boolean disabled;
    private static int inactive;

    @SubscribeEvent
    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(PIPELINE);
    }

    private static void release() {
        if (scene != null) scene.destroyBuffers();
        if (data != null) data.close();
        scene = null;
        data = null;
    }

    @SubscribeEvent
    public static void afterLevel(RenderLevelStageEvent.AfterLevel event) {
        if (disabled) return;
        var mc = Minecraft.getInstance();
        var camera = event.getLevelRenderState().cameraRenderState;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        var field = QuantumVisuals.field(camera.pos, camera.viewRotationMatrix, camera.projectionMatrix, partial,
                RenderSystem.getDevice().isZZeroToOne());
        if (field == null) {
            if (scene != null && (mc.level == null || ++inactive >= 120)) release();
            return;
        }
        inactive = 0;
        var target = mc.getMainRenderTarget();
        var device = RenderSystem.getDevice();
        try (var stack = MemoryStack.stackPush()) {
            if (scene == null || target.width != scene.width || target.height != scene.height) {
                release();
                scene = new TextureTarget("Extended Powah refraction", target.width, target.height, false);
                data = device.createBuffer(() -> "Extended Powah field", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM, 32);
            }
            var encoder = device.createCommandEncoder();
            var values = stack.calloc(32);
            values.asFloatBuffer().put(field.u()).put(field.v()).put(field.radius()).put(field.strength())
                    .put(field.nearDepth()).put(field.phase()).put(field.shear()).put(field.spectrum());
            encoder.writeToBuffer(data.slice(), values);
            encoder.copyTextureToTexture(target.getColorTexture(), scene.getColorTexture(), 0, 0, 0, 0, 0, target.width, target.height);
            try (var pass = encoder.createRenderPass(() -> "Extended Powah refraction", target.getColorTextureView(), OptionalInt.empty())) {
                pass.setPipeline(PIPELINE);
                pass.setUniform("Field", data);
                pass.bindTexture("DiffuseSampler", scene.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                pass.bindTexture("SceneDepth", target.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.draw(0, 3);
            }
        } catch (RuntimeException failure) {
            LogUtils.getLogger().warn("Disabling Extended Powah refraction", failure);
            release();
            disabled = true;
        }
    }
}
