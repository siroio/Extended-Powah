package dev.extendedpowah;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public final class CollisionRenderer implements BlockEntityRenderer<MachineEntity> {
    private static final RenderType PLASMA = RenderType.create("extendedpowah_plasma", DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS, 524288, false, false, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_LIGHTNING_SHADER)
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setCullState(RenderStateShard.NO_CULL)
                    .createCompositeState(false));

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ExtendedPowah.MACHINE.get(), context -> new CollisionRenderer());
    }

    @Override
    public int getViewDistance() {
        return 192;
    }

    @Override
    public AABB getRenderBoundingBox(MachineEntity machine) {
        return QuantumVisuals.bounds(machine);
    }

    @Override
    public void render(MachineEntity machine, float partial, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        var frame = QuantumVisuals.frame(machine, partial, camera.getPosition());
        if (frame == null) return;
        if (frame.stage() > 0) frame.casing(poses.last(), buffers.getBuffer(RenderType.debugQuads()));
        if (frame.time() >= 0) frame.glow(poses.last(), buffers.getBuffer(PLASMA));
    }
}
