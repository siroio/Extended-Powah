package dev.extendedpowah;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import static dev.extendedpowah.ControlMenu.label;

record ResearchPanel(Font font, ConsolePanel.Fill fill, ConsolePanel.Text text) {
    static final int WIDTH=312, HEIGHT=220, BUTTONS=12;
    static final int[] X = {10,10,10,10,78,146,78,220,146,214,270};
    static final int[] Y = {23,48,73,100,100,100,127,73,149,149,149};
    static int x(int id) { return id==11?210:X[id]; }
    static int y(int id) { return id==11?190:Y[id]; }
    static int width(int id) { return id==11?94:id>=9?36:56; }

    static Component button(ResearchMenu menu,int id) {
        if (id==11) return label(menu.done()?"claimed":!menu.unlocked()?"locked":menu.data.get(3)==0?"space":"claim");
        String prefix = (menu.data.get(1)&(1<<id))!=0 ? "+" : menu.data.get(0)==id ? ">" : "";
        return Component.literal(prefix+(id+1)+(id>=9?"":" "+label(ResearchMenu.TOPICS.get(id).id()).getString()));
    }

    void print(String message,int x,int y,int max,int color) {
        text.draw(Component.literal(font.plainSubstrByWidth(message,max)).getVisualOrderText(),x,y,color);
    }

    void draw(ResearchMenu menu,int mx,int my) {
        fill.draw(0,0,WIDTH,HEIGHT,0xff101d2d);
        var topic = menu.topic();
        print(label("research").getString()+"  "+Integer.bitCount(menu.data.get(1))+"/11",10,8,290,0xff70dcff);
        for (int i=0;i<11;i++) for (int j=0;j<i;j++) if ((ResearchMenu.TOPICS.get(i).parents()&(1<<j))!=0) {
            int x1=x(j)+width(j)/2, x2=x(i)+width(i)/2, y1=y(j)+9, y2=y(i)+9;
            int color = (menu.data.get(1)&(1<<j))!=0?0xff87f5b7:0xff68798c;
            fill.draw(Math.min(x1,x2),y1,Math.max(x1,x2)+1,y1+1,color);
            fill.draw(x2,y1,x2+1,y2+1,color);
        }
        print((menu.data.get(0)+1)+"  "+label(topic.id()).getString(),84,28,218,0xffffbf70);
        print(label("tech_"+topic.id()).getString(),84,49,218,-1);
        print(label("goal").getString()+" "+ItemBatch.stack(topic.goal()).getHoverName().getString()+"  "+menu.data.get(2)+"/"+topic.goal().count(),10,174,292,-1);
        print(label("reward").getString()+" "+ItemBatch.stack(topic.reward()).getHoverName().getString()+" ×"+topic.reward().count(),10,195,196,0xff87f5b7);
    }
}
