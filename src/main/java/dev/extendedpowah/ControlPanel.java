package dev.extendedpowah;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import static dev.extendedpowah.ControlMenu.label;

record ControlPanel(Font font, ConsolePanel.Fill fill, ConsolePanel.Text text) {
    static final int WIDTH = 304, HEIGHT = 254, BUTTONS = 20;
    static int x(int id) { return id == 19 ? 235 : id >= 16 ? 10 + 95*(id-16) : id >= 12 ? 10 + 56*(id-12) : id < 4 ? 10 + 72*id : 96 + 50*((id-4)%4); }
    static int y(int id) { return id == 19 ? 210 : id >= 16 ? 231 : id >= 12 ? 210 : id < 4 ? 27 : id < 8 ? 69 : 90; }
    static int width(int id) { return id >= 16 ? id == 19 ? 59 : 93 : id >= 12 ? 54 : id < 4 ? 68 : 48; }

    static Component button(ControlMenu menu, int id) {
        var data = menu.data;
        return switch (id) {
            case 0 -> label(Regulator.MODES[data.get(0)]);
            case 1 -> label(data.get(1) == 0 ? "self" : Regulator.SIDES[data.get(1)-1].getName());
            case 2 -> data.get(2) < 7 ? label(Regulator.INPUTS[data.get(2)]) : Component.literal(Regulator.INPUTS[data.get(2)]);
            case 3 -> Component.literal(Regulator.OPS[data.get(3)]);
            case 12 -> Component.literal("< "+data.get(9)+"/"+data.get(10));
            case 13 -> label("next");
            case 14 -> label("all_on");
            case 15 -> label("all_off");
            case 19 -> label("restore");
            case 16 -> label("priority","NESW".charAt(data.get(12))+"");
            case 17 -> label("reserve",data.get(13)==0 ? "0" : "1E"+(data.get(13)-1));
            case 18 -> data.get(68)==0 ? label("filter") : MachineEntity.item(ControlMenu.FILTERS.get(data.get(68)-1)).getDefaultInstance().getHoverName();
            default -> Component.literal(new String[]{"-10","-1","+1","+10","-12","-1","+1","+12"}[id-4]);
        };
    }

    void print(String value, int x, int y, int color) {
        text.draw(Component.literal(font.plainSubstrByWidth(value,WIDTH-x-8)).getVisualOrderText(),x,y,color);
    }

    void draw(ControlMenu menu, int mx, int my) {
        fill.draw(0,0,WIDTH,HEIGHT,0xff101d2d);
        var d = menu.data;
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.byId(d.get(14));
        print(label("title").getString()+"   "+block.getName().getString()+"  Δ "+d.get(15)+","+d.get(16)+","+d.get(17),10,9,0xff70dcff);
        int max = 1;
        for (int i=20; i<68; i++) max = Math.max(max,d.get(i));
        fill.draw(10,111,155,153,0xff071120);
        for (int i=20; i<68; i++) {
            int x = 11 + (i-20)*3;
            int h = (40*d.get(i)+max-1)/max;
            if (h>0) fill.draw(x,152-h,x+3,152,i%2==0 ? 0xff87f5b7 : 0xffffbf70);
        }
        print(label("made").getString(),160,113,0xff87f5b7);
        print(label("spent").getString(),160,126,0xffffbf70);
        print("FE log₂ / 20t   24s",160,140,0xffb9cbe1);
        int status = d.get(11);
        String key = ConsoleMenu.RESULTS.get(status);
        var reason = status <= ConsoleMenu.RESULTS.indexOf("job") ? ConsoleMenu.label(key) : LineOperations.message(key);
        if (d.get(99) == 1 && key.equals("success")) {
            print(ConsoleMenu.label("rate", ConsoleMenu.amount(d,102), ConsoleMenu.amount(d,100)).getString(),10,158,-1);
        } else print((d.get(19)>0 ? "▶ " : "· ")+(status>0 ? reason.getString() : "—"),10,158,-1);
        int stopped = d.get(69), active = d.get(70), blocked = d.get(71);
        print(label("totals",stopped+active+blocked,active,stopped,blocked).getString(),10,172,0xffb9cbe1);
        int peak = 1;
        for (int i=72; i<=95; i++) peak = Math.max(peak,d.get(i));
        fill.draw(10,185,155,206,0xff071120);
        for (int i=72; i<=95; i++) {
            int x = 11+(i-72)*6;
            int h = (19*d.get(i)+peak-1)/peak;
            if (h>0) fill.draw(x,205-h,x+5,205,0xff70dcff);
        }
        String sum = Integer.toString(d.get(96));
        if (d.get(97)>=4) sum = sum.charAt(0)+"."+sum.substring(1)+"E"+d.get(97);
        print("Σ "+sum+" FE",160,185,0xff70dcff);
        print(label(d.get(98)==0 ? "restore" : d.get(98)==1 ? "all_off" : "all_on").getString()+"   log₂ 24s",160,197,-1);
        String value = Integer.toString(d.get(6));
        if (d.get(7) >= 4) value = value.charAt(0)+"."+value.substring(1)+"E"+d.get(7);
        print((d.get(6)<0 ? "—" : value)+" "+Regulator.OPS[d.get(3)]+" "+d.get(4)+"E"+d.get(5)
                +"    "+(d.get(8)==1 ? "TRUE" : "FALSE"),12,52,d.get(8)==1 ? 0xff87f5b7 : 0xffffbf70);
        print(label("digits").getString()+" "+d.get(4),12,74,-1);
        print(label("exponent").getString()+" "+d.get(5),12,95,-1);
    }
}
