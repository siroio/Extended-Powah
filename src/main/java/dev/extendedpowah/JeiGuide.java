package dev.extendedpowah;

import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;

@JeiPlugin
public final class JeiGuide implements JeiPlatform {
    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        var icon = registry.getJeiHelpers().getGuiHelper().createDrawableItemStack(RecipeGuide.icon());
        registry.addRecipeCategories(new Category(icon));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registry) {
        registry.addRecipes(TYPE, RecipeGuide.all());
    }

    private record Category(IDrawable icon) implements Layout {
        @Override public Component getTitle() { return RecipeGuide.TITLE; }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return RecipeGuide.WIDTH; }
        @Override public int getHeight() { return RecipeGuide.HEIGHT; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, RecipeGuide page, IFocusGroup focuses) {
            for (var slot : page.slots()) {
                var role = switch (slot.role()) {
                    case INPUT -> RecipeIngredientRole.INPUT;
                    case MACHINE -> STATION;
                    case OUTPUT -> RecipeIngredientRole.OUTPUT;
                };
                builder.addSlot(role, slot.x(), slot.y()).setStandardSlotBackground().addItemStacks(slot.choices());
            }
        }
    }
}
