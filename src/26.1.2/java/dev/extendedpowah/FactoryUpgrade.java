package dev.extendedpowah;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

final class FactoryUpgrade extends ShapedRecipe {
    private final ItemStackTemplate output;

    private static final MapCodec<FactoryUpgrade> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
            CraftingBookInfo.MAP_CODEC.forGetter(r -> r.bookInfo),
            ShapedRecipePattern.MAP_CODEC.forGetter(r -> r.pattern),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.output)
    ).apply(i, FactoryUpgrade::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, FactoryUpgrade> NETWORK = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo,
            CraftingBookInfo.STREAM_CODEC, r -> r.bookInfo,
            ShapedRecipePattern.STREAM_CODEC, r -> r.pattern,
            ItemStackTemplate.STREAM_CODEC, r -> r.output,
            FactoryUpgrade::new);

    static final RecipeSerializer<ShapedRecipe> SERIALIZER = new RecipeSerializer<>(
            CODEC.xmap(r -> r, FactoryUpgrade.class::cast),
            NETWORK.map(r -> r, FactoryUpgrade.class::cast));

    private FactoryUpgrade(Recipe.CommonInfo info, CraftingBookInfo book, ShapedRecipePattern pattern, ItemStackTemplate output) {
        super(info, book, pattern, output);
        this.output = output;
    }

    @Override
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return Factory.upgrade(input.getItem(1, 1), super.assemble(input));
    }
}
