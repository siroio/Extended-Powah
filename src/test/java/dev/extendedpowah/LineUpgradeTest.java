package dev.extendedpowah;

import dev.extendedpowah.Beamline.Process;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LineUpgradeTest {
    @Test
    void everySignalHasOneStableRouteAndEveryModuleHasOneConstructionRoute() {
        assertEquals(List.of(Process.REFRACT, Process.RESOLVE, Process.POLARIZE, Process.NUCLEATE, Process.STABILIZE,
                Process.MULTIPLY, Process.ALIGN, Process.REFLECT, Process.CAVITY, Process.TRAP, Process.COHERENCE),
                LineUpgrade.ROUTES);
        for (var upgrade : LineUpgrade.values()) {
            assertEquals(1, LineUpgrade.ROUTES.stream().filter(recipe ->
                    recipe.outputs.contains(new Beamline.Part(upgrade.id))).count());
        }
    }

    @Test
    void aBiggerYieldNeverMultipliesCartridgesTracesOrModules() {
        for (var recipe : Process.values()) {
            var upgrade = LineUpgrade.forRecipe(recipe);
            if (LineUpgrade.ROUTES.indexOf(recipe) >= 5 || recipe == Process.GENESIS) {
                assertNull(upgrade);
                continue;
            }
            assertNotNull(upgrade, recipe.name());
            var products = upgrade.products(recipe);
            assertEquals(recipe.outputs.size(), products.size());
            for (int i = 0; i < products.size(); i++) {
                var base = recipe.outputs.get(i);
                var extra = products.get(i);
                assertEquals(base.id(), extra.id());
                int factor = switch (recipe) {
                    case SEPARATE, RECOVER -> base.id().endsWith("_cartridge") ? 1 : 8;
                    case LATTICE, MUON, TAU, ELECTRON_SCAN, MUON_SCAN, TAU_SCAN -> 4;
                    case AXION, NEUTRALINO, GRAVITINO, INFLATON, PLANCK -> i == 0 ? 2 : 1;
                    default -> 2;
                };
                assertEquals(base.count() * factor, extra.count(), recipe.name());
            }
        }
    }
}
