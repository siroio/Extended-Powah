package dev.extendedpowah;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

interface JeiPlatform extends IModPlugin {
    RecipeType<RecipeGuide> TYPE = new RecipeType<>(ModIds.key(RecipeGuide.CATEGORY), RecipeGuide.class);
    RecipeIngredientRole STATION = RecipeIngredientRole.CATALYST;

    @Override default ResourceLocation getPluginUid() { return ModIds.key("jei"); }

    interface Layout extends IRecipeCategory<RecipeGuide> {
        @Override default RecipeType<RecipeGuide> getRecipeType() { return TYPE; }
        @Override default ResourceLocation getRegistryName(RecipeGuide page) { return ModIds.key(page.id()); }

        @Override
        default void draw(RecipeGuide page, IRecipeSlotsView slots, GuiGraphics gui, double x, double y) {
            for (var label : page.labels())
                gui.drawString(Minecraft.getInstance().font, label.text(), label.x(), label.y(), 0xff393939, false);
        }
    }
}
