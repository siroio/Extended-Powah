package dev.extendedpowah;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class HarvestScreen extends AbstractContainerScreen<HarvestMenu> {
    HarvestScreen(HarvestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = HarvestPanel.WIDTH;
        imageHeight = HarvestPanel.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        button(HarvestMenu.DOWN, 188, 5, 20);
        button(HarvestMenu.UP, 268, 5, 20);
        button(HarvestMenu.MODE, 8, 128, 138);
        button(HarvestMenu.CLEAR, 150, 128, 138);
        button(HarvestMenu.RUN, 8, 197, 138);
        button(HarvestMenu.UPGRADE, 150, 197, 138);
    }

    private void button(int action, int x, int y, int width) {
        addRenderableWidget(new Button(leftPos+x, topPos+y, width, 20, Component.empty(),
                button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                        action == HarvestMenu.UPGRADE ? action + menu.installed() : action), name -> name.get()) {
            @Override
            protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
                active = switch (action) {
                    case HarvestMenu.DOWN -> menu.level() > 0;
                    case HarvestMenu.UP -> menu.level() < menu.installed();
                    case HarvestMenu.MODE -> menu.amplifier || menu.level() >= Extraction.BAND_LEVEL;
                    case HarvestMenu.CLEAR -> !menu.focus().isEmpty();
                    case HarvestMenu.UPGRADE -> menu.canUpgrade();
                    default -> menu.status().equals("ready");
                };
                setMessage(switch (action) {
                    case HarvestMenu.DOWN -> Component.literal("-");
                    case HarvestMenu.UP -> Component.literal("+");
                    case HarvestMenu.MODE -> HarvestPanel.label(menu.mode());
                    case HarvestMenu.CLEAR -> HarvestPanel.label("clear");
                    case HarvestMenu.UPGRADE -> HarvestPanel.label("upgrade");
                    default -> HarvestPanel.label("run");
                });
                panel(graphics, getX(), getY()).button(getWidth(), getMessage(), active, isHoveredOrFocused(),
                        action == HarvestMenu.UPGRADE);
            }
        });
    }

    private HarvestPanel panel(GuiGraphics graphics, int left, int top) {
        return new HarvestPanel(font, (x, y, r, b, color) -> graphics.fill(left + x, top + y, left + r, top + b, color),
                (text, x, y, color) -> graphics.drawString(font, text, left + x, top + y, color, false),
                (stack, x, y) -> graphics.renderFakeItem(stack, left + x, top + y));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int x, int y) {}

    @Override
    protected void renderBg(GuiGraphics graphics, float partial, int x, int y) {
        panel(graphics, leftPos, topPos).draw(menu, title);
    }
}
