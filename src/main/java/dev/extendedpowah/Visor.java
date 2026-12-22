package dev.extendedpowah;

import net.minecraft.world.item.ItemStack;

import java.util.List;

enum Visor {
    OFF(0, "off"), TOOL(2, "tool"), SURVEY(4, "survey");

    static final List<Visor> MODES = List.of(values());
    final int level;
    final String id;

    Visor(int level, String id) {
        this.level = level;
        this.id = id;
    }

    static Visor selected(ItemStack helmet) {
        int index = helmet.getOrDefault(GearTuning.visorMode.get(), 0);
        if (index <= 0 || index >= MODES.size()) return OFF;
        var spec = ExtendedPowah.spec(helmet.getItem());
        var mode = MODES.get(index);
        return spec != null && spec.family().equals("field_helmet") && GearTuning.CONTROL.level(helmet) >= mode.level
                ? mode : OFF;
    }

    Visor next(int control) {
        var next = MODES.get((ordinal() + 1) % MODES.size());
        return control >= next.level ? next : OFF;
    }
}
