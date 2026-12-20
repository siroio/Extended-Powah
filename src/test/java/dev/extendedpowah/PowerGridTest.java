package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;

import static java.math.BigInteger.*;
import static org.junit.jupiter.api.Assertions.*;

class PowerGridTest {
    @Test
    void higgsCoreMultipliesOverdriveAndDoesNotReduceUpgradeCosts() {
        var collector = new PowerGrid(Flux.EMPTY, TEN.pow(36), 0);
        var press = new PowerGrid();
        assertTrue(collector.harvest(press, true, true, true));
        assertEquals(Flux.OVERDRIVE.times(TEN.pow(48)), press.stored());
        assertEquals(Flux.OVERDRIVE.times(TEN.pow(36)), collector.upgradeCost());
        assertEquals(new Flux(TEN.pow(36), TEN.pow(32)), Flux.HIGGS);
    }

    @Test
    void fourNormalStrikesPayForOneTenfoldUpgrade() {
        var collector = new PowerGrid();
        var press = new PowerGrid();
        assertTrue(collector.refill(4));
        for (int i = 0; i < 4; i++) assertTrue(collector.harvest(press, false, false));
        assertEquals(new Flux(valueOf(240_000_000), valueOf(24_000)), press.stored());
        assertTrue(collector.upgrade(press));
        assertEquals(Flux.EMPTY, press.stored());
        assertEquals(TEN, collector.multiplier());
        assertFalse(collector.harvest(press, false, false));
    }

    @Test
    void overdriveNeedsFourCoolantUnitsAndNeverConsumesPartialSupplies() {
        var collector = new PowerGrid();
        var press = new PowerGrid();
        assertTrue(collector.refill(3));
        assertFalse(collector.harvest(press, true, false));
        assertEquals(3, collector.coolant());
        assertFalse(collector.refill(64));
        assertEquals(Flux.EMPTY, press.stored());
        assertFalse(collector.upgrade(press));
        assertEquals(ONE, collector.multiplier());
    }

    @Test
    void unlimitedScalingAndTransfersRemainExactWellBeyondLongMax() {
        var collector = new PowerGrid();
        var press = new PowerGrid();
        for (int i = 0; i < 100; i++) {
            assertTrue(collector.harvest(press, true, true));
            assertTrue(collector.upgrade(press));
        }
        assertTrue(collector.harvest(press, false, true));
        assertEquals(valueOf(60_000_000).multiply(TEN.pow(100)), press.stored().energy());
        assertEquals(valueOf(6_000).multiply(TEN.pow(100)), press.stored().particles());
        assertEquals(0, collector.coolant());
    }

    @Test
    void compressionConsumesExactlyKeiThenGaiAndCannotSpendEitherTwice() {
        assertEquals(new Flux(TEN.pow(20), TEN.pow(16)), Flux.KEI);
        assertEquals(new Flux(TEN.pow(24), TEN.pow(20)), Flux.GAI);
        var press = new PowerGrid(Flux.KEI.plus(Flux.GAI), ONE, 0);
        assertTrue(press.spend(Flux.KEI));
        assertEquals(Flux.GAI, press.stored());
        assertTrue(press.spend(Flux.GAI));
        assertFalse(press.spend(Flux.KEI));
        assertEquals(Flux.EMPTY, press.stored());
    }

    @Test
    void ordinaryMachinesCanOnlyDrainAcceptedEnergy() {
        var press = new PowerGrid(Flux.GAI, ONE, 0);
        int sent = press.export(offer -> {
            assertEquals(Integer.MAX_VALUE, offer);
            return 42;
        });
        assertEquals(42, sent);
        assertEquals(new Flux(TEN.pow(24).subtract(valueOf(42)), TEN.pow(20)), press.stored());
        assertFalse(press.spend(Flux.GAI));
        assertEquals(TEN.pow(20), press.stored().particles());
        var low = new PowerGrid(new Flux(TEN, ONE), ONE, 0);
        assertEquals(10, low.export(offer -> offer));
        assertEquals(new Flux(ZERO, ONE), low.stored());
        assertThrows(IllegalArgumentException.class, () -> new Flux(ONE.negate(), ZERO));
    }

    @Test
    void binaryStorageAndDisplayDoNotRoundLargeValues() {
        BigInteger number = TEN.pow(1000).add(ONE);
        assertEquals(number, PowerGrid.readAmount(number.toByteArray()));
        assertEquals(ZERO, PowerGrid.readAmount(new byte[0]));
        assertEquals(ZERO, PowerGrid.readAmount(new byte[]{-1}));
        assertEquals("1.00e1000", PowerGrid.compact(number));
        assertEquals("1000000", PowerGrid.compact(valueOf(1_000_000)));
    }
}
