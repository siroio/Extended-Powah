package dev.extendedpowah;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class GearScreen extends AbstractContainerScreen<GearMenu> {
    private Button moduleButton;

    GearScreen(GearMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = GearPanel.WIDTH;
        imageHeight = GearPanel.HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        if (menu.drill()) {
            moduleButton = addRenderableWidget(Button.builder(GearMenu.label("module_" + menu.module()), button ->
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GearMenu.MODULE))
                    .bounds(leftPos + 48, topPos + 5, 100, 18).build());
        }
        if (menu.hasModes()) {
            addRenderableWidget(new Button(leftPos + 151, topPos + 5, 107, 18, GearPanel.modeName(menu),
                    button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GearMenu.CHANGE_MODE), name -> name.get()) {
                @Override
                protected void renderWidget(GuiGraphics graphics, int x, int y, float partial) {
                    if (menu.drill()) {
                        moduleButton.active = menu.level(GearTuning.CONTROL) >= 4;
                        moduleButton.setMessage(GearMenu.label("module_" + menu.module()));
                    }
                    active = menu.canSwitch();
                    setMessage(GearPanel.modeName(menu));
                    panel(graphics, getX(), getY()).modeButton(menu, isHoveredOrFocused());
                }
            });
        }
        for (var track : GearTuning.TRACKS) {
            addRenderableWidget(new Button(leftPos + GearPanel.BUTTON_X, topPos + GearPanel.row(track) + 37,
                    GearPanel.BUTTON_WIDTH, GearPanel.BUTTON_HEIGHT, GearPanel.action(menu, track),
                    button -> {
                        if (menu.canUpgrade(track))
                            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, track.button(menu.level(track)));
                    }, name -> name.get()) {
                @Override
                protected void renderWidget(GuiGraphics graphics, int x, int y, float partial) {
                    active = menu.canUpgrade(track);
                    setMessage(GearPanel.action(menu, track));
                    panel(graphics, getX(), getY()).button(menu, track, isHoveredOrFocused());
                }
            });
        }
    }

    private void icon(GuiGraphics graphics, ItemStack stack, int x, int y, int scale) {
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1);
        graphics.renderFakeItem(stack, 0, 0);
        pose.popPose();
    }

    private GearPanel panel(GuiGraphics graphics, int left, int top) {
        return new GearPanel(font, (x, y, r, b, color) -> graphics.fill(left + x, top + y, left + r, top + b, color),
                (text, x, y, color) -> graphics.drawString(font, text, left + x, top + y, color, false),
                (stack, x, y, scale) -> icon(graphics, stack, left + x, top + y, scale));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int x, int y) {}

    @Override
    protected void renderBg(GuiGraphics graphics, float partial, int x, int y) {
        panel(graphics, leftPos, topPos).draw(menu, x - leftPos, y - topPos);
    }
}
