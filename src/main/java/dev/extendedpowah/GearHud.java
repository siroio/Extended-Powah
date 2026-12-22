package dev.extendedpowah;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import static dev.extendedpowah.GearMenu.label;

final class GearHud {
    static void draw(Minecraft client, ConsolePanel.Fill fill, ConsolePanel.Text text) {
        var player = client.player;
        if (player == null || client.options.hideGui || client.screen != null || player.isSpectator()) return;
        var visor = Visor.selected(player.getItemBySlot(EquipmentSlot.HEAD));
        if (visor == Visor.OFF) return;
        String title;
        String detail;
        if (visor == Visor.TOOL) {
            var held = player.getMainHandItem();
            var spec = ExtendedPowah.spec(held.getItem());
            if (spec == null || !spec.gear()) return;
            title = held.getHoverName().getString();
            detail = label("visor_levels", GearTuning.OUTPUT.level(held), GearTuning.CONTROL.level(held)).getString();
            if (spec.family().equals("resonance_drill")) {
                var mode = player.isShiftKeyDown() ? DrillMode.SINGLE : DrillMode.selected(held);
                detail += "   " + label(mode == DrillMode.PLANE && DrillMode.module(held) == 1 ? "drill_wide" : "drill_" + mode.id).getString();
            }
        } else {
            if (!(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
            var pos = hit.getBlockPos();
            title = player.level().getBlockState(pos).getBlock().getName().getString();
            double distance = player.getEyePosition().distanceTo(hit.getLocation());
            detail = pos.toShortString() + "   " + hit.getDirection().getAxis().getName().toUpperCase(java.util.Locale.ROOT)
                    + "   " + Math.round(distance * 10) / 10.0 + " m";
        }
        var font = client.font;
        title = font.plainSubstrByWidth(title, 180);
        int width = Math.max(font.width(title), font.width(detail));
        int accent = visor == Visor.TOOL ? 0xff70dcff : 0xff87f5b7;
        fill.draw(6, 6, width + 19, 36, 0xca090f1b);
        fill.draw(6, 6, 8, 36, accent);
        text.draw(net.minecraft.network.chat.Component.literal(title).getVisualOrderText(), 13, 11, 0xfff1f8ff);
        text.draw(net.minecraft.network.chat.Component.literal(detail).getVisualOrderText(), 13, 23, accent);
    }
}
