package dev.extendedpowah;

import net.minecraft.resources.Identifier;

final class ModIds {
    static Identifier key(String path) {
        return Identifier.fromNamespaceAndPath(ExtendedPowah.ID, path);
    }
}
