package dev.extendedpowah;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public final class ConsoleScreen extends AbstractContainerScreen<ConsoleMenu> {
    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(ExtendedPowah.CONSOLE.get(), ConsoleScreen::new);
    }

    private ConsoleScreen(ConsoleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ConsolePanel.WIDTH, ConsolePanel.HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        if (!menu.canStart()) return;
        addRenderableWidget(new Button(leftPos + 84, topPos + 80, 80, 20, ConsoleMenu.label("start"),
                button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0), name -> name.get()) {
            @Override
            protected void extractContents(GuiGraphicsExtractor graphics, int x, int y, float partial) {
                panel(graphics, getX(), getY()).button(getMessage(), isHoveredOrFocused());
            }
        });
    }

    private ConsolePanel panel(GuiGraphicsExtractor graphics, int left, int top) {
        return new ConsolePanel(font, (x, y, r, b, color) -> graphics.fill(left + x, top + y, left + r, top + b, color),
                (text, x, y, color) -> graphics.text(font, text, left + x, top + y, color, false));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int x, int y) {}

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float partial) {
        super.extractBackground(graphics, x, y, partial);
        panel(graphics, leftPos, topPos).draw(menu, title);
    }
}
