package dev.extendedpowah;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

interface JeiPlatform extends IModPlugin {
    IRecipeType<RecipeGuide> TYPE = IRecipeType.create(ModIds.key(RecipeGuide.CATEGORY), RecipeGuide.class);
    RecipeIngredientRole STATION = RecipeIngredientRole.CRAFTING_STATION;

    @Override default Identifier getPluginUid() { return ModIds.key("jei"); }

    interface Layout extends IRecipeCategory<RecipeGuide> {
        @Override default IRecipeType<RecipeGuide> getRecipeType() { return TYPE; }
        @Override default Identifier getIdentifier(RecipeGuide page) { return ModIds.key(page.id()); }

        @Override
        default void draw(RecipeGuide page, IRecipeSlotsView slots, GuiGraphicsExtractor gui, double x, double y) {
            for (var label : page.labels())
                gui.text(Minecraft.getInstance().font, label.text(), label.x(), label.y(), 0xff393939, false);
        }
    }
}
