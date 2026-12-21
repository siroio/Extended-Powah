package dev.extendedpowah;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

final class VaultPanel {
    static final int WIDTH = 288, HEIGHT = 222;
    private static final int TEXT = 0xffe3edfa, CYAN = 0xff84f5e4, DIM = 0xff91a7bd;
    private final Font font;
    private final ConsolePanel.Fill fill;
    private final ConsolePanel.Text text;

    VaultPanel(Font font, ConsolePanel.Fill fill, ConsolePanel.Text text) {
        this.font = font;
        this.fill = fill;
        this.text = text;
    }

    static Component title(String key) { return Component.translatable("vault.extendedpowah." + key); }

    static ItemStack item(VaultMenu menu, int row) {
        String id = menu.key(row);
        return id.isEmpty() ? ItemStack.EMPTY : MachineEntity.item(id).getDefaultInstance();
    }

    private void print(String value, int x, int y, int color) {
        text.draw(Component.literal(value).getVisualOrderText(), x, y, color);
    }

    void draw(VaultMenu menu, Component name) {
        fill.draw(0, 0, WIDTH, HEIGHT, 0xff456172);
        fill.draw(1, 1, WIDTH-1, HEIGHT-1, 0xff08101b);
        print(name.getString(), 10, 8, CYAN);
        print((menu.page()+1) + " / " + VaultMenu.PAGES, 243, 8, TEXT);
    }

    void row(VaultMenu menu, int row, ItemStack stack, boolean hovered) {
        var amount = menu.quantity(row);
        boolean selected = menu.selected().equals(menu.key(row));
        fill.draw(0, 0, 272, 26, hovered ? 0xff254358 : selected ? 0xff124243 : 0xff152334);
        fill.draw(0, 0, 2, 26, selected ? CYAN : 0xff374d60);
        print(font.plainSubstrByWidth(stack.getHoverName().getString(), 174), 25, 3, TEXT);
        print(amount.toString(), 25, 14, amount.signum() == 0 ? DIM : selected ? CYAN : TEXT);
        if (selected) {
            String label = title("selected").getString();
            print(label, 266-font.width(label), 3, CYAN);
        }
    }
}
