package dev.extendedpowah;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import owmii.powah.client.model.OrbModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public final class CollisionRenderer implements BlockEntityRenderer<MachineEntity, CollisionRenderer.State> {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(ExtendedPowah.ID, "pipeline/plasma"))
            .withVertexShader("core/rendertype_lightning")
            .withFragmentShader("core/rendertype_lightning")
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(false)
            .build();
    private static final RenderType PLASMA = RenderType.create("extendedpowah_plasma",
            RenderSetup.builder(PIPELINE).createRenderSetup());

    private final PowahParts parts;
    private final net.minecraft.client.renderer.item.ItemModelResolver resolver;

    private CollisionRenderer(BlockEntityRendererProvider.Context context) {
        parts = new PowahParts(context);
        resolver = context.itemModelResolver();
    }

    @SubscribeEvent
    public static void pipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(PIPELINE);
    }

    @SubscribeEvent
    public static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> PhaseTips.register(net.minecraft.client.Minecraft.getInstance()::hasShiftDown));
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

    public static final class State extends BlockEntityRenderState {
        QuantumVisuals.Frame frame;
        float partial;
        PowahParts.Part part;
        ProjectionFrame projection;
        net.minecraft.client.renderer.item.ItemStackRenderState item;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MachineEntity machine, State state, float partial, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(machine, state, partial, camera, overlay);
        state.projection = ProjectionFrame.of(machine, partial);
        if (state.projection != null) {
            state.item = new net.minecraft.client.renderer.item.ItemStackRenderState();
            resolver.updateForTopItem(state.item, state.projection.item(), net.minecraft.world.item.ItemDisplayContext.FIXED,
                    machine.getLevel(), null, (int) machine.getBlockPos().asLong());
            return;
        }
        state.part = PowahParts.select(machine);
        state.frame = QuantumVisuals.frame(machine, partial, camera);
        state.partial = partial;
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.projection != null) {
            poses.pushPose();
            state.projection.position(poses);
            state.item.submit(poses, collector, 0xf000f0, OverlayTexture.NO_OVERLAY, 0);
            poses.popPose();
            collector.order(1).submitCustomGeometry(poses, PLASMA, state.projection::glow);
            return;
        }
        if (state.part != null) {
            poses.pushPose();
            var model = parts.position(state.part, poses);
            if (state.part.isOrb()) {
                var glass = OrbModel.TEXTURE.withPath(PowahParts.GLASS);
                collector.submitModelPart(model, poses, RenderTypes.entityTranslucent(glass), state.lightCoords, OverlayTexture.NO_OVERLAY, null);
            } else {
                var housing = OrbModel.TEXTURE.withPath(state.part.housingTexture());
                collector.submitModelPart(model, poses, RenderTypes.entitySolid(housing), state.lightCoords, OverlayTexture.NO_OVERLAY, null);
            }
            poses.popPose();
        }
        if (state.frame == null) return;
        if (state.frame.stage() > 0) collector.submitCustomGeometry(poses, RenderTypes.debugQuads(), state.frame::casing);
        if (state.frame.time() < 0) return;
        if (state.frame.stage() == AcceleratorShell.ASSEMBLY_STAGE)
            MatrixShutters.draw(poses, collector, camera, state.lightCoords, state.partial, state.frame.time());
        collector.order(1).submitCustomGeometry(poses, PLASMA, state.frame::glow);
    }
}
