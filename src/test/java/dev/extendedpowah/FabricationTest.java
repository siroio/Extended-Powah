package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static java.math.BigInteger.*;
import static org.junit.jupiter.api.Assertions.*;

class FabricationTest {
    @Test
    void everyUpperMachineNeedsSixRealItemsInTrillionsButBasicFactoriesCanBootstrap() {
        var profiles = new HashSet<String>();
        int count = 0;
        for (var spec : Technology.ALL) {
            boolean bulk = Set.of("generator", "storage", "wireless", "charger", "processor", "collector", "press",
                    "portable").contains(spec.kind()) || spec.id().equals("quantum_fluid_tank")
                    || spec.kind().equals("factory") && spec.tier() > 1;
            assertEquals(bulk, spec.manufactured(), spec.id());
            if (!bulk) continue;
            var job = new Fabrication(spec);
            assertEquals(6, job.parts().size());
            assertEquals(6, job.parts().stream().map(Fabrication.Part::item).distinct().count());
            assertTrue(job.parts().stream().allMatch(p -> p.amount().compareTo(TEN.pow(12)) >= 0));
            assertEquals(TEN.pow(10 + spec.tier() * 2).multiply(valueOf(32)), job.missing());
            assertEquals(spec.tier() - 1, job.minimumCoil());
            assertEquals(1200 << (spec.tier() - 1), job.ticksLeft(job.minimumCoil(), 0));
            assertEquals(1, job.ticksLeft(spec.tier(), Fabrication.MAX_TUNING));
            if (spec.tier() == 1) profiles.add(job.parts().toString());
            count++;
        }
        assertEquals(206, count);
        assertEquals(16, profiles.size());
    }

    @Test
    void oneMissingItemCannotBeReplacedByAnyAmountOfEnergyTimeOrOtherMaterial() {
        var fresh = new Fabrication(Technology.byId("battery_photon"));
        for (var p : fresh.parts()) fresh.accept(p.item(), p.amount().subtract(ONE));
        for (var p : fresh.parts().subList(1, 6)) assertEquals(ONE, fresh.accept(p.item(), TEN.pow(70)));
        assertEquals(ONE, fresh.missing());
        for (int i = 0; i < 5000; i++) assertFalse(fresh.advance(5, 13));
        assertFalse(fresh.ready());
        assertEquals(0, fresh.work());
        assertEquals(ZERO, fresh.accept("minecraft:dirt", TEN.pow(70)));
        assertEquals(ONE, fresh.accept(fresh.parts().getFirst().item(), TEN.pow(70)));
        assertTrue(fresh.advance(0, 0));
        assertFalse(fresh.ready());
        assertEquals(1199, fresh.ticksLeft(0, 0));
        assertTrue(fresh.advance(5, 13));
        assertTrue(fresh.ready());
    }

    @Test
    void aNetworkOnlyPaysWhatItActuallyReturnedAndLargeBillsResumeAcrossLongSizedTransfers() {
        var job = new Fabrication(Technology.byId("reactor_graviton"));
        var first = job.parts().getFirst();
        assertTrue(first.amount().compareTo(valueOf(Long.MAX_VALUE)) > 0);
        assertFalse(job.withdraw((item, requested) -> 0));
        assertTrue(job.withdraw((item, requested) -> {
            assertEquals(Long.MAX_VALUE, requested);
            return item.equals(first.item()) ? 17 : 0;
        }));
        assertEquals(valueOf(17), job.stored(first.item()));
        var paid = new java.util.HashMap<String, java.math.BigInteger>();
        for (int i = 0; i < 180; i++) job.withdraw((item, requested) -> {
            paid.merge(item, valueOf(requested), java.math.BigInteger::add);
            return requested;
        });
        assertEquals(ZERO, job.missing());
        assertEquals(first.amount().subtract(valueOf(17)), paid.get(first.item()));
        assertFalse(job.advance(3, 13));
        assertTrue(job.advance(4, 0));
        assertFalse(job.ready());
        assertTrue(job.advance(5, 13));
        assertTrue(job.ready());
        assertTrue(job.parts().stream().allMatch(p -> job.stored(p.item()).signum() == 0));
        assertFalse(job.withdraw((item, requested) -> fail("Already complete")));
    }

    @Test
    void incompleteInventoryCannotBeFinishedByRestoringWork() {
        var job = new Fabrication(Technology.byId("battery_photon"));
        job.restoreWork(Long.MAX_VALUE);
        assertFalse(job.ready());
        assertEquals(0, job.work());
        for (var part : job.parts()) job.accept(part.item(), part.amount());
        job.restoreWork(1199);
        assertEquals(99, job.percent());
        assertTrue(job.advance(0, 0));
        assertEquals(100, job.percent());
    }
}
