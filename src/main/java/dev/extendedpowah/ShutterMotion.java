package dev.extendedpowah;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

final class ShutterMotion {
    private static float ease(float fraction) {
        var t = Math.clamp(fraction, 0f, 1f);
        return t * t * (3 - 2 * t);
    }

    static void draw(PoseStack poses, float time, Runnable render) {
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
            render.run();
            poses.popPose();
        }
    }
}
