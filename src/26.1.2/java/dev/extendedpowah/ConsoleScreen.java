package dev.extendedpowah;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public final class ConsoleScreen extends AbstractContainerScreen<ConsoleMenu> {
    @SubscribeEvent
    public static void visor(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ModIds.key("visor"), (graphics, partial) -> {
            var client = Minecraft.getInstance();
            GearHud.draw(client, graphics::fill,
                    (text, x, y, color) -> graphics.text(client.font, text, x, y, color, false));
        });
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(ExtendedPowah.CONSOLE.get(), ConsoleScreen::new);
        event.register(ExtendedPowah.REGULATOR.get(), ControlScreen::new);
        event.register(ExtendedPowah.RESEARCH.get(), ResearchScreen::new);
        event.register(ExtendedPowah.TUNING.get(), GearScreen::new);
        event.register(ExtendedPowah.HARVEST_MENU.get(), HarvestScreen::new);
        event.register(ExtendedPowah.VAULT_MENU.get(), VaultScreen::new);
    }

    private ConsoleScreen(ConsoleMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ConsolePanel.WIDTH, ConsolePanel.HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        if (!menu.canStart()) return;
        if (menu.layout == ConsoleInventory.Layout.CONTROL) {
            addControl(2, 42, "program");
            addControl(1, 64, "field_scan");
            addControl(0, 86, "start");
            return;
        }
        if (menu.layout == ConsoleInventory.Layout.ARRAY || menu.layout == ConsoleInventory.Layout.PULSAR) {
            addControl(1, 71, menu.layout == ConsoleInventory.Layout.PULSAR ? "compression_check" : "probe");
            addControl(0, 92, "start");
            return;
        }
        addControl(0, 80, "start");
        if (menu.layout == ConsoleInventory.Layout.SOURCE) addControl(1, 50, "check");
    }

    private void addControl(int id, int y, String label) {
        addRenderableWidget(new Button(leftPos + 84, topPos + y, 80, 20, ConsoleMenu.label(label),
                button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id), name -> name.get()) {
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
