package dev.extendedpowah;

import com.mojang.blaze3d.vertex.PoseStack;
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
            return ModIds.key("geo/assembly_shutters.geo.json");
        }
        @Override public ResourceLocation getTextureResource(MatrixShutters part) {
            return ModIds.key("textures/block/factory/fittings.png");
        }
        @Override public ResourceLocation getAnimationResource(MatrixShutters part) {
            return ModIds.key("animations/assembly_shutters.animation.json");
        }
    }

    static void draw(PoseStack poses, MultiBufferSource buffers, int light, float partial, float time) {
        ShutterMotion.draw(poses, time, () -> RENDERER.render(poses, ASSEMBLY, buffers, null, null, light, partial));
    }
}
