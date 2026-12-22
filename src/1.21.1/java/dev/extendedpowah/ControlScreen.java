package dev.extendedpowah;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class ControlScreen extends AbstractContainerScreen<ControlMenu> {
    private final Button[] buttons = new Button[ControlPanel.BUTTONS];

    ControlScreen(ControlMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = ControlPanel.WIDTH;
        imageHeight = ControlPanel.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        for (int index = 0; index < ControlPanel.BUTTONS; index++) {
            int id = index;
            buttons[id] = addRenderableWidget(Button.builder(ControlPanel.button(menu, id), button ->
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                    .bounds(leftPos + ControlPanel.x(id), topPos + ControlPanel.y(id), ControlPanel.width(id), 18).build());
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        for (int i = 0; i < ControlPanel.BUTTONS; i++) {
            var button = buttons[i];
            button.setMessage(ControlPanel.button(menu, i));
            button.visible = i < 16 || i == 19 || menu.data.get(18) != 0;
        }
    }

    private ControlPanel panel(GuiGraphics graphics, int left, int top) {
        return new ControlPanel(font, (x, y, r, b, color) -> graphics.fill(left + x, top + y, left + r, top + b, color),
                (text, x, y, color) -> graphics.drawString(font, text, left + x, top + y, color, false));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int x, int y) {}

    @Override
    protected void renderBg(GuiGraphics graphics, float partial, int x, int y) {
        panel(graphics, leftPos, topPos).draw(menu, x - leftPos, y - topPos);
    }
}
