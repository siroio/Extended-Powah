package dev.extendedpowah;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoObjectRenderer;
import com.geckolib.util.GeckoLibUtil;

final class MatrixShutters implements GeoAnimatable {
    private static final RawAnimation COOLING = RawAnimation.begin().thenLoop("animation.assembly.cooling");
    private static final MatrixShutters ASSEMBLY = new MatrixShutters();
    private static final GeoObjectRenderer<MatrixShutters, MatrixShutters, GeoRenderState> RENDERER = new GeoObjectRenderer<>(new Model());
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this, false);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(state -> state.setAndContinue(COOLING)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    private static final class Model extends GeoModel<MatrixShutters> {
        @Override public Identifier getModelResource(GeoRenderState state) {
            return ModIds.key("assembly_shutters");
        }
        @Override public Identifier getTextureResource(GeoRenderState state) {
            return ModIds.key("textures/block/factory/fittings.png");
        }
        @Override public Identifier getAnimationResource(MatrixShutters part) {
            return ModIds.key("assembly_shutters");
        }
    }

    static void draw(PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera,
                     int light, float partial, float time) {
        ShutterMotion.draw(poses, time,
                () -> RENDERER.performRenderPass(ASSEMBLY, ASSEMBLY, poses, collector, camera, light, partial));
    }
}
