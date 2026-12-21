package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.HashSet;

import static dev.extendedpowah.Beamline.*;
import dev.extendedpowah.Beamline.Process;
import static java.math.BigInteger.*;
import static org.junit.jupiter.api.Assertions.*;

class StellarTest {
    @Test
    void everyBulkIngredientHasASupplyRouteBeforeTheFirstDiracCore() {
        var materials = new HashSet<>(Strata.SAMPLES);
        for (var recipe : Industry.RECIPES)
            if (materials.contains(recipe.input())) materials.add(recipe.output());
        for (var machine : Technology.ALL) {
            if (!machine.manufactured()) continue;
            for (var part : new Fabrication(machine).parts())
                assertTrue(materials.contains(part.item()), part.item());
        }
        assertFalse(Strata.SAMPLES.contains("extendedpowah:dirac_core"));
        assertFalse(Strata.SAMPLES.contains("extendedpowah:pulsar_core"));
        assertFalse(Strata.SAMPLES.contains("ae2:logic_processor"));
        assertEquals(TEN.pow(12), Strata.QUARK.yield());
        assertEquals(TEN.pow(20), Strata.HIGGS.yield());
    }

    @Test
    void aVaultCannotCreateStockOrGrowBeyondThePerMaterialLimit() {
        var inventory = new BulkStock();
        String id = "minecraft:raw_iron";
        assertEquals(LOT, inventory.insert(id, LOT, true));
        assertEquals(ZERO, inventory.extract(id, LOT, false));
        assertEquals(BulkStock.LIMIT, inventory.insert(id, TEN.pow(100), false));
        assertEquals(ZERO, inventory.insert(id, ONE, false));
        assertEquals(LOT, inventory.extract(id, LOT, true));
        assertEquals(LOT, inventory.extract(id, LOT, false));
        assertEquals(BulkStock.LIMIT.subtract(LOT), inventory.count(id));
        assertEquals(ZERO, inventory.insert("extendedpowah:pulsar_core", ONE, false));
        assertEquals(ZERO, inventory.extract(id, ONE.negate(), false));
    }

    @Test
    void theGiantDetectorNeedsAllThreeLongArmsAndTheCorrectPhase() {
        assertFalse(Stellar.giant(64, 24, 24, 23));
        assertFalse(Stellar.giant(63, 24, 24, 24));
        assertTrue(Stellar.giant(68, 24, 24, 24));
        assertEquals(Process.ELECTRON_SCAN, Stellar.scan(tune(0,0,0)));
        assertEquals(Process.MUON_SCAN, Stellar.scan(tune(4,8,0)));
        assertEquals(Process.TAU_SCAN, Stellar.scan(tune(8,4,0)));
        assertNull(Stellar.scan(tune(0,8,8)));
    }

    @Test
    void fourStagesConsume116LotsAndOppositePolaritiesBeforeIgnition() {
        var total = ZERO;
        var flux = Flux.EMPTY;
        for (var plan : java.util.List.of(Stellar.ISOTOPE, Stellar.NEUTRON, Stellar.PLASMA, Stellar.PULSAR)) {
            assertEquals(3, plan.parts.size());
            for (var part : plan.parts) {
                total = total.add(part.amount());
                assertTrue(BulkStock.ALLOWED.contains(part.item()));
            }
            flux = flux.plus(plan.recipe.cost);
        }
        assertEquals(LOT.multiply(valueOf(116)), total);
        assertEquals(GENERATION.times(valueOf(15)), flux);
        assertEquals(15, Stellar.NEUTRON.mask ^ Stellar.PLASMA.mask);
        assertEquals(2, Stellar.ISOTOPE.recipe.outputs.getFirst().count());
    }

    @Test
    void aPartialTransferCannotFundAnotherProductOrExceedTheRecipe() {
        var delivery = new Stellar.Delivery();
        var first = Stellar.NEUTRON.parts.getFirst();
        assertEquals(ZERO, delivery.receive(Stellar.NEUTRON, first, ZERO));
        assertNull(delivery.plan());
        assertEquals(ONE, delivery.receive(Stellar.NEUTRON, first, ONE));
        assertEquals(ZERO, delivery.receive(Stellar.PLASMA, Stellar.PLASMA.parts.getFirst(), LOT));
        assertEquals(first.amount().subtract(ONE), delivery.receive(Stellar.NEUTRON, first, TEN.pow(100)));
        assertEquals(ZERO, delivery.receive(Stellar.NEUTRON, first, ONE));
        assertFalse(delivery.complete());
        for (var part : Stellar.NEUTRON.parts) delivery.receive(Stellar.NEUTRON, part, part.amount());
        assertTrue(delivery.complete());
    }
}
