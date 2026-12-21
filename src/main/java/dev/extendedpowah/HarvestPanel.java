package dev.extendedpowah;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import static dev.extendedpowah.PowerGrid.compact;

final class HarvestPanel {
    static final int WIDTH = 296, HEIGHT = 224;
    private static final int TEXT = 0xffe3edfa, CYAN = 0xff84f5e4, DIM = 0xff9cb2cb, GOLD = 0xffffcc83;
    private static final int PANEL = 0xff142537;
    interface Icon { void draw(ItemStack stack, int x, int y); }
    private final Font font;
    private final ConsolePanel.Fill fill;
    private final ConsolePanel.Text text;
    private final Icon icons;

    HarvestPanel(Font font, ConsolePanel.Fill fill, ConsolePanel.Text text, Icon icons) {
        this.font = font;
        this.fill = fill;
        this.text = text;
        this.icons = icons;
    }

    static Component label(String key, Object... args) {
        return Component.translatable("harvest.extendedpowah." + key, args);
    }

    private void print(String value, int x, int y, int width, int color) {
        text.draw(Component.literal(font.plainSubstrByWidth(value, width)).getVisualOrderText(), x, y, color);
    }

    private void right(String value, int y, int color) {
        print(value, WIDTH-12-font.width(value), y, WIDTH, color);
    }

    private String icon(String id, int x, int y) {
        var stack = MachineEntity.item(id).getDefaultInstance();
        icons.draw(stack, x, y);
        return stack.getHoverName().getString();
    }

    void button(int width, Component message, boolean active, boolean hover, boolean upgrade) {
        int edge = !active ? 0xff283746 : hover ? TEXT : upgrade ? GOLD : CYAN;
        fill.draw(0, 0, width, 20, edge);
        fill.draw(1, 1, width-1, 19, !active ? 0xff101c28 : hover ? 0xff2c5368 : PANEL);
        print(message.getString(), (width-font.width(message))/2, 6, width-2, active ? edge : DIM);
    }

    void draw(HarvestMenu menu, Component name) {
        int level = menu.level();
        int installed = menu.installed();
        int accent = menu.amplifier ? GOLD : CYAN;
        fill.draw(0, 0, WIDTH, HEIGHT, 0xff47677d);
        fill.draw(1, 1, WIDTH-1, HEIGHT-1, 0xff08101b);
        fill.draw(7, 8, 9, 22, accent);
        print(name.getString(), 14, 11, 171, TEXT);
        print("Lv." + level + " / " + installed, 214, 11, 54, accent);
        fill.draw(8, 30, 288, 61, PANEL);
        var amount = compact(Extraction.amount(level, menu.amplifier, menu.cosmos()));
        String rate = menu.amplifier ? label("factor", amount).getString()
                : label("bundle", Extraction.RANKS.get(level).lanes(), amount).getString();
        print(rate, 13, 35, 191, accent);
        if (menu.cosmos()) right(label("boost").getString(), 35, GOLD);
        var cost = Extraction.power(level);
        print(label("cost").getString() + "  " + compact(cost.energy()) + " FE  +  "
                + compact(cost.particles()) + " Q", 13, 48, 211, DIM);
        right(label(menu.signal() ? "auto" : "manual").getString(), 48, menu.signal() ? CYAN : DIM);
        print(label("last").getString(), 12, 67, 76, DIM);
        right(label(menu.status()).getString(), 67, menu.status().equals("ready") ? CYAN : GOLD);
        fill.draw(8, 80, 288, 102, PANEL);
        if (menu.output(0).isEmpty()) print(label("empty").getString(), 13, 87, 265, DIM);
        else if (menu.amplifier) {
            print(icon(menu.input(), 12, 83), 32, 87, 100, TEXT);
            print("→", 139, 87, 15, GOLD);
            print(icon(menu.output(0), 157, 83), 177, 87, 108, TEXT);
        } else {
            for (int i = 0; i < HarvestMenu.LANES && !menu.output(i).isEmpty(); i++)
                icon(menu.output(i), 12 + i * 17, 83);
        }
        if (menu.focus().isEmpty()) {
            String hint = menu.amplifier ? "orehint" : level < Extraction.FOCUS_LEVEL ? "early" : "hint";
            print(label(hint).getString(), 12, 111, 272, DIM);
        } else {
            print(label(menu.amplifier ? "lock" : "prefer").getString(), 12, 111, 55, accent);
            print(icon(menu.focus(), 68, 107), 89, 111, 193, TEXT);
        }
        fill.draw(8, 154, 288, 192, PANEL);
        if (installed >= Extraction.MAX) {
            print(label("max").getString(), 14, 161, 266, accent);
            print(label("maxhint").getString(), 14, 176, 266, DIM);
        } else {
            int next = installed + 1;
            var rank = Extraction.RANKS.get(next);
            print(label("next", next).getString(), 13, 158, 132, TEXT);
            print(label("held").getString(), 13, 177, 54, DIM);
            print(icon(Extraction.crystal(next), 66, 173) + " ×1", 86, 177, 98, menu.hasCrystal() ? CYAN : GOLD);
            print(label("vault").getString(), 145, 158, 43, DIM);
            print(icon(rank.feed(), 188, 157), 208, 159, 77, menu.hasMaterial() ? CYAN : GOLD);
            print("×" + compact(HarvestMachine.upgradeAmount(next)), 208, 177, 77, menu.hasMaterial() ? CYAN : GOLD);
        }
    }
}
