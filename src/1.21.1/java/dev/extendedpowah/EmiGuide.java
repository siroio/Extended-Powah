package dev.extendedpowah;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

@EmiEntrypoint
public final class EmiGuide implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        var category = new EmiRecipeCategory(ModIds.key(RecipeGuide.CATEGORY), EmiStack.of(RecipeGuide.icon()));
        registry.addCategory(category);
        for (var page : RecipeGuide.all()) registry.addRecipe(new Recipe(category, page));
    }

    private static final class Recipe extends BasicEmiRecipe {
        private final RecipeGuide page;

        Recipe(EmiRecipeCategory category, RecipeGuide page) {
            super(category, ModIds.key("/" + page.id()), RecipeGuide.WIDTH, RecipeGuide.HEIGHT);
            this.page = page;
            for (var slot : page.slots()) {
                switch (slot.role()) {
                    case INPUT -> inputs.add(EmiStack.of(slot.stack()));
                    case MACHINE -> catalysts.add(ingredient(slot));
                    case OUTPUT -> outputs.add(EmiStack.of(slot.stack()));
                }
            }
        }

        private static EmiIngredient ingredient(RecipeGuide.Slot slot) {
            return slot.choices().size() == 1 ? EmiStack.of(slot.stack())
                    : EmiIngredient.of(slot.choices().stream().map(EmiStack::of).toList());
        }

        @Override public boolean supportsRecipeTree() {
            return page.parts().isEmpty() && page.layers() == 0 && !page.id().startsWith("synthesis/")
                    && !page.id().startsWith("beamline/");
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            for (var slot : page.slots()) {
                var widget = widgets.addSlot(ingredient(slot), slot.x() - 1, slot.y() - 1);
                if (slot.role() == RecipeGuide.Role.OUTPUT) widget.recipeContext(this);
            }
            for (var label : page.labels())
                widgets.addText(label.text(), label.x(), label.y(), 0xff393939, false);
        }
    }
}
