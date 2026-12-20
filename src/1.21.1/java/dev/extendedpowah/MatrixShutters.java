package dev.extendedpowah;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

final class MatrixShutters implements GeoAnimatable {
    private static final RawAnimation COOLING = RawAnimation.begin().thenLoop("animation.assembly.cooling");
    private static final MatrixShutters ASSEMBLY = new MatrixShutters();
    private static final GeoObjectRenderer<MatrixShutters> RENDERER = new GeoObjectRenderer<>(new Model());
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this, false);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, state -> state.setAndContinue(COOLING)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
    @Override public double getTick(Object instance) { return Minecraft.getInstance().level.getGameTime(); }

    private static final class Model extends GeoModel<MatrixShutters> {
        @Override public ResourceLocation getModelResource(MatrixShutters part) {
            return RecipeGuide.key("geo/assembly_shutters.geo.json");
        }
        @Override public ResourceLocation getTextureResource(MatrixShutters part) {
            return RecipeGuide.key("textures/block/factory/fittings.png");
        }
        @Override public ResourceLocation getAnimationResource(MatrixShutters part) {
            return RecipeGuide.key("animations/assembly_shutters.animation.json");
        }
    }

    private static float ease(float fraction) {
        var t = Math.clamp(fraction, 0f, 1f);
        return t * t * (3 - 2 * t);
    }

    static void draw(PoseStack poses, MultiBufferSource buffers, int light, float partial, float time) {
        float lift = ease(time / 9) * ease((QuantumShow.CONDENSE.duration - time) / 10);
        float focus = ease((time - 8) / 17);
        float recoil = ease((time - 25) / 2) * ease((34 - time) / 7);
        float radius = 0.46f * (1 - focus) + 0.21f * recoil;
        for (int i = 0; i < 4; i++) {
            poses.pushPose();
            poses.translate(0.5, 0.5, 0.5);
            poses.mulPose(Axis.YP.rotationDegrees(90 * i + 45 + 90 * focus));
            poses.translate(0, 0, 0.88 + radius);
            poses.mulPose(Axis.XP.rotationDegrees(12 * focus - 17 * recoil));
            poses.scale(1, 0.2f + 0.87f * lift, 1);
            poses.translate(-0.5, -0.51, -1.38);
            RENDERER.render(poses, ASSEMBLY, buffers, null, null, light, partial);
            poses.popPose();
        }
    }
}
