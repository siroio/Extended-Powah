package dev.extendedpowah;

import net.minecraft.resources.ResourceLocation;

final class ModIds {
    static ResourceLocation key(String path) {
        return ResourceLocation.fromNamespaceAndPath(ExtendedPowah.ID, path);
    }
}
