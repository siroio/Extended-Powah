package dev.extendedpowah;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

final class FactoryUpgrade extends ShapedRecipe {
    static final RecipeSerializer<ShapedRecipe> SERIALIZER = new Serializer() {
        @Override
        public MapCodec<ShapedRecipe> codec() {
            return Serializer.CODEC.xmap(FactoryUpgrade::new, recipe -> recipe);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ShapedRecipe> streamCodec() {
            return Serializer.STREAM_CODEC.map(FactoryUpgrade::new, recipe -> recipe);
        }
    };

    private FactoryUpgrade(ShapedRecipe recipe) {
        super(recipe.getGroup(), recipe.category(), recipe.pattern, recipe.getResultItem(null), recipe.showNotification());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return Factory.upgrade(input.getItem(1, 1), super.assemble(input, registries));
    }
}
