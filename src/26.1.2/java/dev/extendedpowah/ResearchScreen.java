package dev.extendedpowah;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class ResearchScreen extends AbstractContainerScreen<ResearchMenu> {
    ResearchScreen(ResearchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ResearchPanel.WIDTH, ResearchPanel.HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        for (int index = 0; index < ResearchPanel.BUTTONS; index++) {
            int id = index;
            addRenderableWidget(Button.builder(ResearchPanel.button(menu, id), button ->
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id == 11 ? 20 + menu.data.get(0) : id))
                    .bounds(leftPos + ResearchPanel.x(id), topPos + ResearchPanel.y(id), ResearchPanel.width(id), 18).build());
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        for (int i = 0; i < ResearchPanel.BUTTONS; i++) {
            var button = (Button)children().get(i);
            button.setMessage(ResearchPanel.button(menu, i));
            button.active = i != 11 || menu.ready();
        }
    }

    private ResearchPanel panel(GuiGraphicsExtractor graphics, int left, int top) {
        return new ResearchPanel(font, (x, y, r, b, color) -> graphics.fill(left + x, top + y, left + r, top + b, color),
                (text, x, y, color) -> graphics.text(font, text, left + x, top + y, color, false));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int x, int y) {}

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float partial) {
        super.extractBackground(graphics, x, y, partial);
        panel(graphics, leftPos, topPos).draw(menu, x - leftPos, y - topPos);
    }
}
