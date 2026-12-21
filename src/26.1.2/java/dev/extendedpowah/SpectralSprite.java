package dev.extendedpowah;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterSpriteSourcesEvent;

import java.util.List;
import java.util.Optional;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public record SpectralSprite(Identifier source, Identifier sprite, int tier) implements SpriteSource {
    private static final MapCodec<SpectralSprite> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Identifier.CODEC.fieldOf("source").forGetter(SpectralSprite::source),
            Identifier.CODEC.fieldOf("sprite").forGetter(SpectralSprite::sprite),
            Codec.intRange(1, Technology.STAGES.size()).fieldOf("tier").forGetter(SpectralSprite::tier)
    ).apply(instance, SpectralSprite::new));

    @SubscribeEvent
    public static void register(RegisterSpriteSourcesEvent event) {
        event.register(Identifier.fromNamespaceAndPath(ExtendedPowah.ID, "spectrum"), CODEC);
    }

    @Override public MapCodec<SpectralSprite> codec() { return CODEC; }

    @Override
    public void run(ResourceManager resources, Output output) {
        resources.getResource(TEXTURE_ID_CONVERTER.idToFile(source)).ifPresent(resource ->
                output.add(sprite, loader -> {
                    try (var input = loader.loadSprite(source, resource)) {
                        return input == null ? null : SpectralFrames.render(this, input);
                    }
                }));
    }

    static int read(NativeImage image, int x, int y) {
        return image.getPixel(x, y);
    }

    static void write(NativeImage image, int x, int y, int argb) {
        image.setPixel(x, y, argb);
    }

    SpriteContents contents(NativeImage image, int height, int count) {
        var size = new FrameSize(image.getWidth(), height);
        var animation = new AnimationMetadataSection(Optional.empty(), Optional.of(size.width()), Optional.of(height),
                SpectralFinish.PERIOD / count, true);
        return new SpriteContents(sprite, size, image, Optional.of(animation), List.of(), Optional.empty());
    }
}
