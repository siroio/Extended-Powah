package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.*;

class CoolantTankTest {
    @Test
    void fourBucketsFitAndOnlyMatchingCoolantCanTopUp() {
        var tank = CoolantTank.EMPTY.fill(3, 1000);
        assertEquals(1000, tank.amount());
        assertSame(tank, tank.fill(2, 1));
        assertSame(tank, tank.fill(0, 1));
        assertSame(tank, tank.fill(3, -1));
        tank = tank.fill(3, Integer.MAX_VALUE);
        assertEquals(4000, tank.amount());
        assertEquals(3, tank.tier());
        assertSame(tank, tank.fill(3, 1));
    }

    @Test
    void onlyUnusedMillibucketsCanBeDrainedAndTheLastDoseLastsExactlyTwentyTicks() {
        var tank = CoolantTank.EMPTY.fill(5, 1000).advance();
        assertEquals(999, tank.amount());
        tank = tank.drain(Integer.MAX_VALUE);
        assertEquals(0, tank.amount());
        assertEquals(19, tank.ticks());
        assertSame(tank, tank.fill(4, 1000));
        for (int tick = 0; tick < 19; tick++) {
            assertEquals(BigInteger.TEN.pow(64), tank.factor());
            tank = tank.advance();
        }
        assertEquals(CoolantTank.EMPTY, tank);
        assertEquals(2, tank.fill(2, 1000).tier());
    }

    @Test
    void missingOrInvalidSavedFieldsDoNotCreateCoolant() {
        assertEquals(CoolantTank.EMPTY, CoolantTank.restore(0, 0));
        assertEquals(CoolantTank.EMPTY, CoolantTank.restore(11, 20000));
        assertEquals(CoolantTank.EMPTY, CoolantTank.restore(1, -1));
        assertEquals(CoolantTank.EMPTY, CoolantTank.restore(5, Long.MAX_VALUE));
        var tank = CoolantTank.EMPTY.fill(5, 4000).advance();
        assertEquals(tank, CoolantTank.restore(tank.tier(), tank.ticks()));
        assertEquals(79999, tank.ticks());
        assertSame(tank, tank.fill(5, 1));
    }
}
