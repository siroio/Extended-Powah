package dev.extendedpowah;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import static dev.extendedpowah.ControlMenu.label;

record ControlPanel(Font font, ConsolePanel.Fill fill, ConsolePanel.Text text) {
    static final int WIDTH = 304, HEIGHT = 218, BUTTONS = 12;
    static int x(int id) { return id < 4 ? 10 + 72*id : 96 + 50*((id-4)%4); }
    static int y(int id) { return id < 4 ? 27 : id < 8 ? 69 : 90; }
    static int width(int id) { return id < 4 ? 68 : 48; }

    static Component button(ControlMenu menu, int id) {
        var data = menu.data;
        return switch (id) {
            case 0 -> label(Regulator.MODES[data.get(0)]);
            case 1 -> label(data.get(1) == 0 ? "self" : Regulator.SIDES[data.get(1)-1].getName());
            case 2 -> data.get(2) < 7 ? label(Regulator.INPUTS[data.get(2)]) : Component.literal(Regulator.INPUTS[data.get(2)]);
            case 3 -> Component.literal(Regulator.OPS[data.get(3)]);
            default -> Component.literal(new String[]{"-10","-1","+1","+10","-12","-1","+1","+12"}[id-4]);
        };
    }

    void print(String value, int x, int y, int color) {
        text.draw(Component.literal(font.plainSubstrByWidth(value,WIDTH-x-8)).getVisualOrderText(),x,y,color);
    }

    void draw(ControlMenu menu, int mx, int my) {
        fill.draw(0,0,WIDTH,HEIGHT,0xff101d2d);
        var d = menu.data;
        print(label("title").getString(),10,9,0xff70dcff);
        String value = Integer.toString(d.get(6));
        if (d.get(7) >= 4) value = value.charAt(0)+"."+value.substring(1)+"E"+d.get(7);
        print((d.get(6)<0 ? "—" : value)+" "+Regulator.OPS[d.get(3)]+" "+d.get(4)+"E"+d.get(5)
                +"    "+(d.get(8)==1 ? "TRUE" : "FALSE"),12,52,d.get(8)==1 ? 0xff87f5b7 : 0xffffbf70);
        print(label("digits").getString()+" "+d.get(4),12,74,-1);
        print(label("exponent").getString()+" "+d.get(5),12,95,-1);
    }
}
