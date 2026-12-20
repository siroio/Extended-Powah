package dev.extendedpowah;

import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@REIPluginClient
public final class ReiGuide implements REIClientPlugin {
    private static final CategoryIdentifier<Page> TYPE = CategoryIdentifier.of(ModIds.key(RecipeGuide.CATEGORY));

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new Category());
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (var page : RecipeGuide.all()) registry.add(new Page(page));
    }

    private static final class Page extends BasicDisplay {
        private final RecipeGuide guide;

        Page(RecipeGuide guide) {
            super(guide.slots().stream().filter(slot -> slot.role() != RecipeGuide.Role.OUTPUT)
                            .map(slot -> EntryIngredients.ofItemStacks(slot.choices())).toList(),
                    List.of(EntryIngredients.of(guide.output())), Optional.of(ModIds.key(guide.id())));
            this.guide = guide;
        }

        @Override public CategoryIdentifier<Page> getCategoryIdentifier() { return TYPE; }
    }

    private static final class Category implements DisplayCategory<Page> {
        @Override public CategoryIdentifier<Page> getCategoryIdentifier() { return TYPE; }
        @Override public Component getTitle() { return RecipeGuide.TITLE; }
        @Override public Renderer getIcon() { return EntryStacks.of(RecipeGuide.icon()); }
        @Override public int getDisplayWidth(Page page) { return RecipeGuide.WIDTH + 8; }
        @Override public int getDisplayHeight() { return RecipeGuide.HEIGHT + 8; }

        @Override
        public List<Widget> setupDisplay(Page page, Rectangle bounds) {
            var widgets = new ArrayList<Widget>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int x = bounds.x + 4, y = bounds.y + 4;
            for (var slot : page.guide.slots()) {
                var widget = Widgets.createSlot(new Point(x + slot.x(), y + slot.y()))
                        .entries(EntryIngredients.ofItemStacks(slot.choices()));
                if (slot.role() == RecipeGuide.Role.INPUT) widget.markInput();
                if (slot.role() == RecipeGuide.Role.OUTPUT) widget.markOutput();
                widgets.add(widget);
            }
            for (var label : page.guide.labels())
                widgets.add(Widgets.createLabel(new Point(x + label.x(), y + label.y()), label.text()).leftAligned().noShadow());
            return widgets;
        }
    }
}
