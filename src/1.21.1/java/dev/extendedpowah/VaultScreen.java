package dev.extendedpowah;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class VaultScreen extends AbstractContainerScreen<VaultMenu> {
    VaultScreen(VaultMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = VaultPanel.WIDTH;
        imageHeight = VaultPanel.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        for (int index = 0; index < VaultMenu.ROWS; index++) {
            int row = index;
            addRenderableWidget(new Button(leftPos + 8, topPos + 22 + 28 * row, 272, 26, Component.empty(),
                    button -> {
                        int id = menu.button(row);
                        if (id >= 0) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
                    }, name -> name.get()) {
                @Override
                protected void renderWidget(GuiGraphics graphics, int x, int y, float partial) {
                    var stack = VaultPanel.item(menu, row);
                    active = !stack.isEmpty();
                    if (!active) return;
                    setMessage(stack.getHoverName());
                    panel(graphics, getX(), getY()).row(menu, row, stack, isHoveredOrFocused());
                    graphics.renderFakeItem(stack, getX()+5, getY()+5);
                }
            });
        }
        for (int index = 0; index < 3; index++) {
            int id = index;
            var name = VaultPanel.title(index == 0 ? "previous" : index == 1 ? "next" : "stop");
            int x = index == 0 ? 8 : index == 1 ? 208 : 84;
            addRenderableWidget(Button.builder(name,
                    b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                    .bounds(leftPos+x, topPos+194, index == 2 ? 120 : 72, 20).build());
        }
    }

    private VaultPanel panel(GuiGraphics graphics, int left, int top) {
        return new VaultPanel(font, (x, y, r, b, color) -> graphics.fill(left + x, top + y, left + r, top + b, color),
                (text, x, y, color) -> graphics.drawString(font, text, left + x, top + y, color, false));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int x, int y) {}

    @Override
    protected void renderBg(GuiGraphics graphics, float partial, int x, int y) {
        panel(graphics, leftPos, topPos).draw(menu, title);
    }
}
