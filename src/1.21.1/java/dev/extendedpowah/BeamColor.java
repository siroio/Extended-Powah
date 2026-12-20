package dev.extendedpowah;

import net.minecraft.core.particles.DustParticleOptions;
import org.joml.Vector3f;

final class BeamColor {
    static DustParticleOptions dust(int rgb, float size) {
        var color = new Vector3f((rgb >> 16) / 255F, ((rgb >> 8) & 255) / 255F, (rgb & 255) / 255F);
        return new DustParticleOptions(color, size);
    }
}
