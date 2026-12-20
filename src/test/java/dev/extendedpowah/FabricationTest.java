package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static java.math.BigInteger.*;
import static org.junit.jupiter.api.Assertions.*;

class FabricationTest {
    @Test
    void fiveDistinctBulkMaterialsAreRequiredOnEveryMachineButNeverOnBootstrapParts() {
        var profiles = new HashSet<String>();
        int count = 0;
        for (var spec : Technology.ALL) {
            boolean machine = Set.of("generator", "storage", "wireless", "charger", "processor",
                    "collector", "press", "portable").contains(spec.kind()) || spec.id().equals("quantum_fluid_tank");
            assertEquals(machine, spec.manufactured(), spec.id());
            if (!machine) continue;
            var job = new Fabrication(spec);
            assertEquals(5, job.parts().size());
            assertEquals(5, job.parts().stream().map(Fabrication.Part::item).distinct().count());
            assertTrue(job.parts().stream().allMatch(p -> p.amount().compareTo(TEN.pow(12)) >= 0));
            assertEquals(TEN.pow(10 + spec.tier() * 2).multiply(valueOf(31)), job.missing());
            assertEquals(spec.tier() - 1, job.minimumCoil());
            if (spec.tier() == 1) profiles.add(job.parts().toString());
            count++;
        }
        assertEquals(81, count);
        assertEquals(16, profiles.size());
    }

    @Test
    void minimumFramesTakeTwoToThirtyTwoMinutesAndFullTuningAlwaysTakesTwoTicks() {
        for (var spec : Technology.ASSEMBLY) {
            if (!spec.manufactured()) continue;
            var job = new Fabrication(spec);
            for (var part : job.parts()) job.accept(part.item(), valueOf(part.seed()));
            assertEquals(1200 << spec.tier(), job.ticksLeft(job.minimumCoil(), 0), spec.id());
            assertEquals(2, job.ticksLeft(5, Fabrication.MAX_TUNING), spec.id());
            assertEquals(31 << (spec.tier() - 1), job.parts().stream().mapToInt(Fabrication.Part::seed).sum());
        }
    }

    @Test
    void aRestartInTheMiddleOfAssemblyOnlyNeedsTheRemainingTicks() {
        var job = new Fabrication(Technology.byId("battery_photon"));
        for (var part : job.parts()) job.accept(part.item(), part.amount());
        var empty = new PowerGrid();
        job.restoreWork(1199);
        assertTrue(job.powered(empty));
        assertEquals(1, job.ticksLeft(0, 0));
        assertEquals(99, job.percent());
        assertTrue(job.advance(empty, 0, 0));
        assertEquals(100, job.percent());
        assertTrue(job.ready());
    }

    @Test
    void fullPhysicalDeliverySkipsReplicationButNeverSkipsTheAssemblyClock() {
        var job = new Fabrication(Technology.byId("reactor_graviton"));
        assertTrue(job.missing().compareTo(valueOf(Long.MAX_VALUE)) > 0);
        for (var part : job.parts()) {
            assertEquals(part.amount(), job.accept(part.item(), TEN.pow(80)));
            assertEquals(ZERO, job.accept(part.item(), ONE));
        }
        assertEquals(ZERO, job.accept("minecraft:dirt", TEN.pow(40)));
        var grid = new PowerGrid();
        assertFalse(job.advance(grid, 3, 13));
        assertFalse(job.ready());
        assertTrue(job.advance(grid, 5, 13));
        assertTrue(job.ready());
        assertFalse(job.advance(grid, 5, 13));
        assertTrue(job.parts().stream().allMatch(p -> job.stored(p.item()).signum() == 0));
    }

    @Test
    void noFreeMatterWithoutAllSeedsEvenWithPlentyOfPower() {
        var job = new Fabrication(Technology.byId("battery_photon"));
        var grid = new PowerGrid(Flux.HIGGS, ONE, 0);
        for (var part : job.parts()) job.accept(part.item(), valueOf(part.seed() - 1));
        assertFalse(job.advance(grid, 0, 0));
        assertEquals(Flux.HIGGS, grid.stored());
        for (var part : job.parts()) job.accept(part.item(), ONE);
        assertTrue(job.seeded());
        var cost = job.replicationCost();
        grid = new PowerGrid(cost.minus(new Flux(ZERO, ONE)), ONE, 0);
        for (int i = 0; i < 1200; i++) job.advance(grid, 0, 0);
        assertEquals(ONE, job.missing());
        assertFalse(job.advance(grid, 0, 0));
        grid.credit(new Flux(ZERO, ONE));
        assertTrue(job.advance(grid, 0, 0));
        assertEquals(Flux.EMPTY, grid.stored());
        assertEquals(ZERO, job.missing());
        assertEquals(1200, job.ticksLeft(0, 0));
        for (int i = 0; i < 1199; i++) assertTrue(job.advance(grid, 0, 0));
        assertFalse(job.ready());
        assertTrue(job.advance(grid, 0, 0));
        assertTrue(job.ready());
    }

    @Test
    void bothKindsOfUpgradeSpeedUpWorkAlreadyInProgressWithoutChangingTheBill() {
        var job = new Fabrication(Technology.byId("solar_panel_tachyon"));
        for (var part : job.parts()) job.accept(part.item(), valueOf(part.seed()));
        var grid = new PowerGrid(job.replicationCost(), ONE, 0);
        assertTrue(job.advance(grid, 2, 0));
        assertTrue(job.ticksLeft(3, 0) < job.ticksLeft(2, 0));
        assertTrue(job.ticksLeft(3, 1) < job.ticksLeft(3, 0));
        int ticks = job.ticksLeft(3, 1);
        for (int i = 0; i < ticks; i++) assertTrue(job.advance(grid, 3, 1));
        assertTrue(job.ready());
        assertEquals(Flux.EMPTY, grid.stored());
        assertEquals(0, job.ticksLeft(3, 1));
    }
}
