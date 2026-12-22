package dev.extendedpowah;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class ControlScreen extends AbstractContainerScreen<ControlMenu> {
    ControlScreen(ControlMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ControlPanel.WIDTH, ControlPanel.HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        for (int index = 0; index < ControlPanel.BUTTONS; index++) {
            int id = index;
            addRenderableWidget(Button.builder(ControlPanel.button(menu, id), button ->
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                    .bounds(leftPos + ControlPanel.x(id), topPos + ControlPanel.y(id), ControlPanel.width(id), 18).build());
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        for (int i = 0; i < ControlPanel.BUTTONS; i++) {
            var button = (Button)children().get(i);
            button.setMessage(ControlPanel.button(menu, i));
            button.visible = i < 16 || menu.data.get(18) != 0;
        }
    }

    private ControlPanel panel(GuiGraphicsExtractor graphics, int left, int top) {
        return new ControlPanel(font, (x, y, r, b, color) -> graphics.fill(left + x, top + y, left + r, top + b, color),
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
