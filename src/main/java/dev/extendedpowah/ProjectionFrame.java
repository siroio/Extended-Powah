package dev.extendedpowah;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.world.item.ItemStack;

record ProjectionFrame(ItemStack item, float x, float y, float z, float scale, float angle) {
    static ProjectionFrame of(MachineEntity machine, float partial) {
        if (machine.station() != Beamline.Station.PEDESTAL) return null;
        var rack = machine.inventory;
        long tick = machine.getLevel().getGameTime();
        float elapsed = tick - rack.started + partial;
        boolean moving = rack.travel != null && elapsed >= 0 && elapsed < 12;
        var stack = moving ? rack.image : rack.getItem(0);
        if (stack.isEmpty()) return null;
        float t = moving ? elapsed / 12 : 0;
        float advance = t * t * (3 - 2 * t);
        float clock = tick % 360 + partial;
        float height = 1.41f + 0.045f * (float) Math.sin(clock * Math.PI / 18) + 1.8f * t * (1 - t);
        return new ProjectionFrame(stack, 0.5f + (moving ? rack.travel.getStepX() * advance * 2 : 0),
                height, 0.5f + (moving ? rack.travel.getStepZ() * advance * 2 : 0),
                .78f - .59f * advance, clock * 2 + advance * 180);
    }

    void position(PoseStack poses) {
        poses.translate(x, y, z);
        poses.mulPose(Axis.YP.rotationDegrees(angle));
        poses.mulPose(Axis.XP.rotationDegrees(10));
        poses.scale(scale, scale, scale);
    }

    void glow(PoseStack.Pose pose, VertexConsumer buffer) {
        for (int i = 0; i < 4; i++) {
            float a = (i & 1) == 0 ? .15625f : .84375f;
            float b = (i & 2) == 0 ? .15625f : .84375f;
            ray(pose, buffer, a, b, .012f, 0xee85fff7);
            ray(pose, buffer, a, b, .054f, 0x494ee4ff);
        }
        ray(pose, buffer, .5f, .5f, .22f, 0x345899ff);
    }

    private void ray(PoseStack.Pose pose, VertexConsumer buffer, float a, float b, float width, int color) {
        for (int axis = 0; axis < 2; axis++) {
            float dx = axis == 0 ? width : 0;
            float dz = axis == 1 ? width : 0;
            float start = width > .1f ? .72f : .89f;
            buffer.addVertex(pose, a - dx, start, b - dz).setColor(color);
            buffer.addVertex(pose, a + dx, start, b + dz).setColor(color);
            buffer.addVertex(pose, x + dx * .45f, y, z + dz * .45f).setColor(0x0363dfff);
            buffer.addVertex(pose, x - dx * .45f, y, z - dz * .45f).setColor(0x0363dfff);
        }
    }
}
