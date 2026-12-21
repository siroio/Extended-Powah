package dev.extendedpowah;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class GearScreen extends AbstractContainerScreen<GearMenu> {
    GearScreen(GearMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GearPanel.WIDTH, GearPanel.HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        if (menu.drill()) {
            addRenderableWidget(new Button(leftPos + 151, topPos + 5, 107, 18, GearPanel.modeName(menu),
                    button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GearMenu.CHANGE_MODE), name -> name.get()) {
                @Override
                protected void extractContents(GuiGraphicsExtractor graphics, int x, int y, float partial) {
                    active = menu.level(GearTuning.CONTROL) >= DrillMode.PLANE.level;
                    setMessage(GearPanel.modeName(menu));
                    panel(graphics, getX(), getY()).drill(menu, isHoveredOrFocused());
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
                protected void extractContents(GuiGraphicsExtractor graphics, int x, int y, float partial) {
                    active = menu.canUpgrade(track);
                    setMessage(GearPanel.action(menu, track));
                    panel(graphics, getX(), getY()).button(menu, track, isHoveredOrFocused());
                }
            });
        }
    }

    private void icon(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int scale) {
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate((float) x, (float) y);
        pose.scale((float) scale, (float) scale);
        graphics.fakeItem(stack, 0, 0);
        pose.popMatrix();
    }

    private GearPanel panel(GuiGraphicsExtractor graphics, int left, int top) {
        return new GearPanel(font, (x, y, r, b, color) -> graphics.fill(left + x, top + y, left + r, top + b, color),
                (text, x, y, color) -> graphics.text(font, text, left + x, top + y, color, false),
                (stack, x, y, scale) -> icon(graphics, stack, left + x, top + y, scale));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int x, int y) {}

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float partial) {
        super.extractBackground(graphics, x, y, partial);
        panel(graphics, leftPos, topPos).draw(menu, x - leftPos, y - topPos);
    }
}
