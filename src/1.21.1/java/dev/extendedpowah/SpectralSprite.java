package dev.extendedpowah;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceMetadata;
import net.minecraft.util.FastColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;

import java.util.List;

@EventBusSubscriber(modid = ExtendedPowah.ID, value = Dist.CLIENT)
public record SpectralSprite(ResourceLocation source, ResourceLocation sprite, int tier) implements SpriteSource {
    private static final MapCodec<SpectralSprite> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("source").forGetter(SpectralSprite::source),
            ResourceLocation.CODEC.fieldOf("sprite").forGetter(SpectralSprite::sprite),
            Codec.intRange(1, Technology.STAGES.size()).fieldOf("tier").forGetter(SpectralSprite::tier)
    ).apply(instance, SpectralSprite::new));
    private static final SpriteSourceType TYPE = new SpriteSourceType(CODEC);

    @SubscribeEvent
    public static void register(RegisterSpriteSourceTypesEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(ExtendedPowah.ID, "spectrum"), TYPE);
    }

    @Override public SpriteSourceType type() { return TYPE; }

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
        return FastColor.ABGR32.fromArgb32(image.getPixelRGBA(x, y));
    }

    static void write(NativeImage image, int x, int y, int argb) {
        image.setPixelRGBA(x, y, FastColor.ABGR32.fromArgb32(argb));
    }

    SpriteContents contents(NativeImage image, int height, int count) {
        var size = new FrameSize(image.getWidth(), height);
        var animation = new AnimationMetadataSection(List.of(), size.width(), height, SpectralFinish.PERIOD / count, true);
        var metadata = new ResourceMetadata.Builder().put(AnimationMetadataSection.SERIALIZER, animation).build();
        return new SpriteContents(sprite, size, image, metadata);
    }
}
