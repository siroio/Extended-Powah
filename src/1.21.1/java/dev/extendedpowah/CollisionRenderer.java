package dev.extendedpowah;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import owmii.powah.client.model.OrbModel;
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

    private final PowahParts parts;

    private CollisionRenderer(BlockEntityRendererProvider.Context context) {
        parts = new PowahParts(context);
    }

    @SubscribeEvent
    public static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> PhaseTips.register(net.minecraft.client.gui.screens.Screen::hasShiftDown));
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ExtendedPowah.MACHINE.get(), CollisionRenderer::new);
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
        var projection = ProjectionFrame.of(machine, partial);
        if (projection != null) {
            poses.pushPose();
            projection.position(poses);
            Minecraft.getInstance().getItemRenderer().renderStatic(projection.item(),
                    net.minecraft.world.item.ItemDisplayContext.FIXED, 0xf000f0, overlay, poses,
                    buffers, machine.getLevel(), (int) machine.getBlockPos().asLong());
            poses.popPose();
            projection.glow(poses.last(), buffers.getBuffer(PLASMA));
            return;
        }
        var part = PowahParts.select(machine);
        if (part != null) {
            poses.pushPose();
            var model = parts.position(part, poses);
            if (part.isOrb()) {
                var glass = OrbModel.TEXTURE.withPath(PowahParts.GLASS);
                model.render(poses, buffers.getBuffer(RenderType.entityTranslucent(glass)), light, overlay);
                model.render(poses, buffers.getBuffer(RenderType.eyes(OrbModel.TEXTURE)), light, overlay);
            } else {
                var housing = OrbModel.TEXTURE.withPath(part.housingTexture());
                model.render(poses, buffers.getBuffer(RenderType.entitySolid(housing)), light, overlay);
            }
            poses.popPose();
        }
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        var frame = QuantumVisuals.frame(machine, partial, camera.getPosition());
        if (frame == null) return;
        if (frame.stage() > 0) frame.casing(poses.last(), buffers.getBuffer(RenderType.debugQuads()));
        if (frame.time() < 0) return;
        if (frame.stage() == AcceleratorShell.ASSEMBLY_STAGE)
            MatrixShutters.draw(poses, buffers, light, partial, frame.time());
        frame.glow(poses.last(), buffers.getBuffer(PLASMA));
    }
}
