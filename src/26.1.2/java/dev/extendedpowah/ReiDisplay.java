package dev.extendedpowah;

import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.util.EntryIngredients;

import java.util.Optional;

abstract class ReiDisplay extends BasicDisplay {
    ReiDisplay(RecipeGuide guide) {
        super(guide.slots().stream().filter(slot -> slot.role() != RecipeGuide.Role.OUTPUT)
                        .map(slot -> EntryIngredients.ofItemStacks(slot.choices())).toList(),
                guide.slots().stream().filter(slot -> slot.role() == RecipeGuide.Role.OUTPUT)
                        .map(slot -> EntryIngredients.of(slot.stack())).toList(), Optional.of(ModIds.key(guide.id())));
    }

    @Override public me.shedaniel.rei.api.common.display.DisplaySerializer<?> getSerializer() { return null; }
}
