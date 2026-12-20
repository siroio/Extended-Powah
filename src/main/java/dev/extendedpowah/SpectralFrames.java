package dev.extendedpowah;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;

final class SpectralFrames {
    static SpriteContents render(SpectralSprite spec, SpriteContents input) {
        int width = input.width(), height = input.height();
        int count = SpectralFinish.frames(width, height);
        var finish = new SpectralFinish(spec.tier(), spec.source().getPath());
        var image = input.getOriginalImage();
        var frames = new NativeImage(width, height * count, false);
        try {
            int columns = image.getWidth() / width;
            int total = columns * (image.getHeight() / height);
            for (int frame = 0; frame < count; frame++) {
                double time = (double) frame / count;
                int source = (int) (time * total);
                int left = source % columns * width, top = source / columns * height;
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int original = SpectralSprite.read(image, left + x, top + y);
                        int color = finish.shade(original, (x + 0.5) / width, (y + 0.5) / height, time);
                        SpectralSprite.write(frames, x, frame * height + y, color);
                    }
                }
            }
            return spec.contents(frames, height, count);
        } catch (RuntimeException | Error ex) {
            frames.close();
            throw ex;
        }
    }
}
