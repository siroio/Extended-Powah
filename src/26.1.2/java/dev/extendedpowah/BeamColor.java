package dev.extendedpowah;

import net.minecraft.core.particles.DustParticleOptions;

final class BeamColor {
    static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(rgb, size);
    }
}
