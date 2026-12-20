package dev.extendedpowah;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public final class JeiGuide implements IModPlugin {
    private static final RecipeType<RecipeGuide> TYPE = new RecipeType<>(RecipeGuide.CATEGORY, RecipeGuide.class);

    @Override public ResourceLocation getPluginUid() { return RecipeGuide.key("jei"); }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        var icon = registry.getJeiHelpers().getGuiHelper().createDrawableItemStack(RecipeGuide.icon());
        registry.addRecipeCategories(new Category(icon));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registry) {
        registry.addRecipes(TYPE, RecipeGuide.all());
    }

    private record Category(IDrawable icon) implements IRecipeCategory<RecipeGuide> {
        @Override public RecipeType<RecipeGuide> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return RecipeGuide.TITLE; }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return RecipeGuide.WIDTH; }
        @Override public int getHeight() { return RecipeGuide.HEIGHT; }
        @Override public ResourceLocation getRegistryName(RecipeGuide page) { return page.id(); }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, RecipeGuide page, IFocusGroup focuses) {
            for (var slot : page.slots()) {
                var role = switch (slot.role()) {
                    case INPUT -> RecipeIngredientRole.INPUT;
                    case MACHINE -> RecipeIngredientRole.CATALYST;
                    case OUTPUT -> RecipeIngredientRole.OUTPUT;
                };
                builder.addSlot(role, slot.x(), slot.y()).setStandardSlotBackground().addItemStacks(slot.choices());
            }
        }

        @Override
        public void draw(RecipeGuide page, IRecipeSlotsView slots, GuiGraphics gui, double x, double y) {
            for (var label : page.labels())
                gui.drawString(Minecraft.getInstance().font, label.text(), label.x(), label.y(), 0xff393939, false);
        }
    }
}
