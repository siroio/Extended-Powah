package dev.extendedpowah;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;

import static dev.extendedpowah.GearMenu.label;

final class GearPanel {
    static final int WIDTH = 266;
    static final int HEIGHT = 214;
    static final int BUTTON_X = 182;
    static final int BUTTON_WIDTH = 68;
    static final int BUTTON_HEIGHT = 23;
    private static final int INK = 0xff090f1b;
    private static final int FRAME = 0xff314559;
    private static final int CARD = 0xff152334;
    private static final int WHITE = 0xfff1f8ff;
    private static final int MUTED = 0xffa7bacd;
    private static final int RED = 0xffff917d;

    interface Icon { void draw(ItemStack stack, int x, int y, int scale); }

    private final Font font;
    private final ConsolePanel.Fill fill;
    private final ConsolePanel.Text text;
    private final Icon icon;

    GearPanel(Font font, ConsolePanel.Fill fill, ConsolePanel.Text text, Icon icon) {
        this.font = font;
        this.fill = fill;
        this.text = text;
        this.icon = icon;
    }

    private static int color(GearTuning track) {
        return track == GearTuning.OUTPUT ? 0xff68f6da : 0xffffbf70;
    }

    private void rect(int x, int y, int width, int height, int color) {
        fill.draw(x, y, x + width, y + height, color);
    }

    private void print(String value, int x, int y, int color) {
        text.draw(Component.literal(value).getVisualOrderText(), x, y, color);
    }

    private void right(String value, int x, int y, int color) {
        print(value, x - font.width(value), y, color);
    }

    static int row(GearTuning track) {
        return 51 + 72 * track.ordinal();
    }

    static Component action(GearMenu menu, GearTuning track) {
        return label(menu.level(track) == GearTuning.MAX ? "max" : menu.canUpgrade(track) ? "upgrade" : "missing");
    }

    static Component modeName(GearMenu menu) {
        if (!menu.canSwitch()) return label("drill_locked");
        if (menu.drill() && menu.mode() == DrillMode.PLANE && menu.module() == 1) return label("drill_wide");
        return label(menu.drill() ? "drill_" + menu.mode().id : "visor_" + menu.visor().id);
    }

    void modeButton(GearMenu menu, boolean hovered) {
        int edge = menu.canSwitch() ? color(GearTuning.CONTROL) : FRAME;
        rect(0, 0, 107, 18, edge);
        rect(1, 1, 105, 16, hovered ? FRAME : INK);
        var name = modeName(menu).getString();
        print(name, (107 - font.width(name)) / 2, 5, WHITE);
    }

    void button(GearMenu menu, GearTuning track, boolean hovered) {
        boolean enabled = menu.canUpgrade(track);
        int edge = enabled ? color(track) : FRAME;
        rect(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, edge);
        if (!enabled || !hovered) rect(1, 1, BUTTON_WIDTH - 2, BUTTON_HEIGHT - 2, enabled
                ? track == GearTuning.OUTPUT ? 0xff134344 : 0xff493529 : INK);
        var name = action(menu, track).getString();
        print(name, (BUTTON_WIDTH - font.width(name)) / 2, 8, enabled ? hovered ? INK : WHITE : MUTED);
    }

    private static String number(GearTuning track, Technology.Spec spec, int level) {
        double value = track.value(spec, level);
        String sign = track == GearTuning.CONTROL && !spec.family().equals("gravity_ring") ? "+" : "";
        return sign + BigDecimal.valueOf(value).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private Component part(String id, int stock, int required, int x, int y, int mouseX, int mouseY) {
        var stack = MachineEntity.item(id).getDefaultInstance();
        boolean hover = mouseX >= x && mouseX < x + 74 && mouseY >= y && mouseY < y + 22;
        rect(x, y, 74, 22, hover ? FRAME : INK);
        icon.draw(stack, x + 3, y + 3, 1);
        print((stock > 999 ? "999+" : stock) + "/" + required, x + 24, y + 7, stock >= required ? WHITE : RED);
        return hover ? label("cost", stack.getHoverName(), stock, required) : null;
    }

    void draw(GearMenu menu, int mouseX, int mouseY) {
        rect(0, 0, WIDTH, HEIGHT, FRAME);
        rect(1, 1, WIDTH - 2, HEIGHT - 2, INK);
        rect(2, 2, WIDTH - 4, 43, 0xff101d2d);
        rect(9, 6, 36, 36, FRAME);
        rect(10, 7, 34, 34, INK);
        var gear = MachineEntity.item("extendedpowah:" + menu.spec.id()).getDefaultInstance();
        icon.draw(gear, 11, 8, 2);
        if (!menu.drill()) print(label("title").getString(), 54, 11, MUTED);
        print(font.plainSubstrByWidth(gear.getHoverName().getString(), 201), 54, 27, WHITE);
        int sum = 0;
        Component detail = null;
        for (var track : GearTuning.TRACKS) {
            int current = menu.level(track);
            sum += current;
            int y = row(track);
            int accent = color(track);
            rect(8, y, WIDTH - 16, 66, CARD);
            rect(8, y, 2, 66, accent);
            print(label(track.id).getString(), 18, y + 8, accent);
            print("Lv." + current, 67, y + 8, WHITE);
            for (int i = 0; i < GearTuning.MAX; i++)
                rect(99 + 14 * i, y + 9, 11, 6, i < current ? accent : FRAME);
            print(label(track.stat(menu.spec)).getString(), 18, y + 23, WHITE);
            var value = number(track, menu.spec, current);
            if (current < GearTuning.MAX) {
                var next = number(track, menu.spec, current + 1);
                right(value + "  →  ", 249 - font.width(next), y + 23, MUTED);
                right(next, 249, y + 23, accent);
                var cap = part(GearTuning.CAPACITORS.get(current), menu.capacitors(track), 1, 18, y + 37, mouseX, mouseY);
                var material = part(track.material, menu.stock(track), GearTuning.cost(current), 97, y + 37, mouseX, mouseY);
                if (cap != null || material != null) detail = cap != null ? cap : material;
            } else {
                right(value, 249, y + 23, accent);
                print(label("done").getString(), 18, y + 44, accent);
            }
        }
        if (!menu.hasModes()) right(sum + " / 10", 254, 11, WHITE);
        if (detail == null && menu.helmet()) detail = label("visor_hint");
        if (detail == null && menu.drill()) detail = label("drill_hint");
        if (detail == null) detail = label(sum == 10 ? "finished" : menu.creative() ? "creative" : "help");
        print(font.plainSubstrByWidth(detail.getString(), WIDTH - 22), 11, 199, MUTED);
    }
}
