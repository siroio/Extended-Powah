package dev.extendedpowah;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import static dev.extendedpowah.ConsoleInventory.Layout;
import static dev.extendedpowah.ConsoleMenu.label;

final class ConsolePanel {
    static final int WIDTH = 248;
    static final int HEIGHT = 228;
    private static final int DARK = 0xff08101b;
    private static final int DECK = 0xff132330;
    private static final int STEEL = 0xff31485c;
    private static final int WHITE = 0xffeaf6ff;
    private static final int CYAN = 0xff68f6e1;
    private static final int GOLD = 0xffffbf74;
    private static final int MUTED = 0xff9fb8cb;

    interface Fill { void draw(int left, int top, int right, int bottom, int color); }
    interface Text { void draw(FormattedCharSequence text, int x, int y, int color); }

    private final Font font;
    private final Fill fill;
    private final Text text;

    ConsolePanel(Font font, Fill fill, Text text) {
        this.font = font;
        this.fill = fill;
        this.text = text;
    }

    private void rect(int x, int y, int width, int height, int color) {
        fill.draw(x, y, x + width, y + height, color);
    }

    private void print(String value, int x, int y, int color) {
        text.draw(Component.literal(value).getVisualOrderText(), x, y, color);
    }

    private void center(Component value, int x, int y, int color) {
        text.draw(value.getVisualOrderText(), x - font.width(value) / 2, y, color);
    }

    void button(Component value, boolean hovered) {
        rect(0, 0, 80, 20, hovered ? WHITE : CYAN);
        rect(1, 1, 78, 18, hovered ? 0xff337074 : 0xff164149);
        rect(3, 4, 2, 12, CYAN);
        rect(75, 4, 2, 12, CYAN);
        center(value, 40, 6, WHITE);
    }

    private void slot(int x, int y, int tint) {
        rect(x - 1, y - 1, 18, 18, tint);
        rect(x, y, 16, 16, DARK);
        rect(x, y + 1, 16, 15, 0xff1a2b3b);
    }

    private void fields(ConsoleMenu menu) {
        var program = menu.program();
        for (var channel : FieldBank.CHANNELS) {
            int n = channel.ordinal();
            int x = n < 3 ? 11 : 172;
            int y = 81 + (n % 3) * 10;
            var stored = menu.amount(26 + 2*n);
            var need = program.required(channel);
            int color = java.math.BigInteger.valueOf(menu.readings.get(18+n)).compareTo(need) < 0 ? GOLD : need.signum() == 0 ? MUTED : CYAN;
            print(channel.symbol, x, y, color);
            print(stored + "/" + need, x + 18, y, color);
        }
        for (int i = 0; i < 2; i++) {
            int value = menu.readings.get(15 + i);
            int goal = menu.readings.get(24 + i);
            String prefix = i == 0 ? "W  " : "E  ";
            print(prefix + value + " / " + (goal == 0 ? "--" : goal), 15 + i * 85, 114, value == goal && goal != 0 ? CYAN : GOLD);
        }
        print((program.radius * 2 + 1) + " × " + (program.radius * 2 + 1), 179, 114, MUTED);
        var status = font.plainSubstrByWidth(menu.message().getString(), 231);
        print(status, 9, 125, WHITE);
    }

    void draw(ConsoleMenu menu, Component title) {
        var layout = menu.layout;
        boolean pedestal = layout == Layout.PEDESTAL;
        boolean dense = layout == Layout.LINE && menu.readings.get(26) > 0;
        boolean sink = dense && menu.readings.get(26) == VacuumAmplifier.Mode.SINK.ordinal();
        int units = menu.readings.get(sink ? 29 : 28);
        rect(2, 3, WIDTH, HEIGHT, 0x77000000);
        rect(0, 0, WIDTH, HEIGHT, STEEL);
        rect(1, 1, WIDTH - 2, HEIGHT - 2, DARK);
        rect(3, 3, WIDTH - 6, 17, DECK);
        rect(4, 4, 2, 15, CYAN);
        rect(4, 4, 6, 2, CYAN);
        for (int i = 0; i < 3; i++) rect(233 + 3 * i, 8, 2, 8, i == 2 ? CYAN : STEEL);
        var burn = menu.burn();
        if (layout == Layout.CONTROL) title = Component.literal("0" + (menu.program().ordinal() + 1) + "  /  ")
                .append(ItemBatch.stack(menu.program().product).getHoverName());
        if (burn != null) title = label("compression_title", burn.tier);
        if (dense) title = label(sink ? "vacuum_sink" : "vacuum_source");
        if (menu.star()) title = label("star");
        print(font.plainSubstrByWidth(title.getString(), 180), 13, 8, WHITE);
        String signal = menu.readings.get(5) == 1 ? "RS  ON" : "RS  OFF";
        if (dense) signal = "RS  " + menu.readings.get(30);
        if (!pedestal) print(signal, 192, 8, menu.readings.get(5) == 1 ? GOLD : MUTED);
        if (dense) center(label("vacuum_unit"),124,26,CYAN);
        else if (pedestal) center(label("dial"), 124, 26, CYAN);
        else {
            print("FE", 15, 26, CYAN);
            print(menu.amount(0), 32, 26, WHITE);
            if (layout == Layout.FACTORY) {
                print(label("peak", menu.amount(26)).getString(), 103, 26, GOLD);
            } else {
                print("Q", 143, 26, GOLD);
                print(menu.amount(2), 155, 26, WHITE);
            }
        }
        rect(6, 38, 236, 72, DECK);
        if (layout == Layout.CONTROL) fields(menu);
        else if (pedestal) {
            center(label("material"), 40, 46, CYAN);
            center(label("settings"), 162, 46, GOLD);
            for (int i = 0; i < 5; i++) center(Component.literal("0" + (i + 1)), 112 + 25 * i, 86, MUTED);
            rect(79, 48, 1, 52, STEEL);
        } else {
            center(label(layout == Layout.MATRIX ? "base" : "input"), 43, 41, CYAN);
            if (layout.auxiliary > 0) center(label(layout == Layout.CORE ? "sample" : "output"), 205, 41, GOLD);
            if (dense) {
                center(Component.literal(units+" U / "+(sink ? "10" : "12")+" U"),124,41,GOLD);
                String step = sink ? "10 U" : "n=" + (7+23*menu.readings.get(27)) + " → " + (30+23*menu.readings.get(27));
                center(Component.literal(step),124,70,CYAN);
                rect(10,103,228,4,STEEL);
                rect(10,103,Math.min(228,228*units/(sink ? 10 : 12)),4,sink ? GOLD : CYAN);
            } else if (menu.linked()) {
                for (int i = 0; i < 4; i++) center(label("side" + i), 94 + 20 * i, 41,
                        (menu.readings.get(6) & 1 << i) == 0 ? MUTED : CYAN);
            } else if (layout != Layout.SOURCE) {
                rect(86, 67, 76, 1, STEEL);
                for (int i = 0; i < 5; i++) rect(157 + i, 63 + i, 1, 9 - 2 * i, CYAN);
                if (layout == Layout.FACTORY) {
                    center(label("progressive"), 124, 51, GOLD);
                    center(Component.literal(menu.amount(28) + "/t"), 124, 78, CYAN);
                } else if (!menu.canStart()) center(label("auto"), 124, 78, CYAN);
            }
        }
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            int tint = i >= menu.playerStart ? STEEL : i < layout.inputs ? 0xff388a89
                    : i < layout.inputs + layout.auxiliary ? 0xffa97b51 : 0xff5f678e;
            slot(slot.x, slot.y, tint);
        }
        if (menu.star()) {
            print("DE 4  AM 4", 175, 43, CYAN);
            print("GW 4  VE 4", 175, 53, CYAN);
            center(label("compression_yield"), 203, 66, MUTED);
            print("FE 1E1200", 175, 77, CYAN);
            print("Q  1E1196", 175, 87, GOLD);
            print("NE +8", 175, 97, WHITE);
        }
        if (burn != null) {
            center(label("compression_cost"), 203, 42, MUTED);
            print("FE 1E" + burn.ignitionFE, 179, 53, CYAN);
            print("Q  1E" + burn.ignitionQ, 179, 63, GOLD);
            center(label("compression_yield"), 203, 76, MUTED);
            print("FE 1E" + burn.outputFE, 179, 87, CYAN);
            print("Q  1E" + burn.outputQ, 179, 97, GOLD);
        }
        if (menu.readings.get(7) > 0) {
            rect(83, 106, 82, 2, STEEL);
            rect(83, 106, (menu.readings.get(7) - 1) * 82 / 100, 2, CYAN);
        }
        if (dense) {
            String key = ConsoleMenu.RESULTS.get(menu.readings.get(4));
            var status = key.equals("ready") ? label("vacuum_run") : LineOperations.message(key);
            center(sink ? label("vacuum_reward") : label("vacuum_phase",menu.readings.get(27)+1),124,114,WHITE);
            print(font.plainSubstrByWidth(status.getString(),230),9,125,GOLD);
        } else if (layout != Layout.CONTROL) {
            var lines = font.split(menu.message(), 230);
            int status = menu.readings.get(4);
            for (int i = 0; i < Math.min(2, lines.size()); i++)
                text.draw(lines.get(i), 9, (lines.size() > 1 ? 114 : 119) + i * 10, status == 0 ? MUTED : WHITE);
        }
        rect(7, 137, WIDTH - 14, 1, STEEL);
        for (int x : new int[]{20, 226}) {
            rect(x, 145, 1, 72, STEEL);
            for (int y = 145; y < 218; y += 9) rect(x - 2, y, 5, 1, y == 145 || y == 217 ? CYAN : STEEL);
        }
        rect(4, HEIGHT - 6, 10, 2, STEEL);
        rect(WIDTH - 14, HEIGHT - 6, 10, 2, STEEL);
    }
}
