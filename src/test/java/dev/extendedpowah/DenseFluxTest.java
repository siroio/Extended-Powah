package dev.extendedpowah;

import org.junit.jupiter.api.Test;
import java.math.BigInteger;
import static org.junit.jupiter.api.Assertions.*;

class DenseFluxTest {
    @Test
    void fiveExchangesConsumeThePreviousPowerAndThreeRoundsLeaveTwoUnits() {
        assertEquals(new BigInteger("37218383881977644441306597687849648128"), DenseFlux.E);
        assertEquals(BigInteger.TEN.pow(896), DenseFlux.START.energy());
        var state = DenseFlux.EMPTY;
        for (int round = 1; round <= 3; round++) {
            for (int step = 1; step <= 5; step++) {
                state = state.advance();
                assertEquals(step % 5, state.stage());
                if (step < 5) {
                    assertEquals(1, state.work().coefficient());
                    assertEquals(BigInteger.valueOf(7).shiftLeft(7 + step*23), state.work().exponent());
                }
                assertEquals(state, DenseFlux.decode(state.encode()));
            }
            assertEquals(round*4, state.output().coefficient());
            assertEquals(DenseFlux.E.subtract(BigInteger.ONE), state.output().exponent());
            if (round < 3) assertFalse(DenseFlux.EMPTY.receive(state.output()).funded());
        }
        assertThrows(IllegalStateException.class, state::advance);
        var bank = DenseFlux.EMPTY.receive(state.output());
        assertEquals(DenseFlux.EMPTY, state.sent());
        assertEquals(2, bank.pay().input().coefficient());
        assertThrows(IllegalStateException.class, bank.pay()::pay);
    }

    @Test
    void malformedOrOverfullBalancesCannotCreateEnergy() {
        var unit = DenseFlux.E.subtract(BigInteger.ONE);
        var limit = new DenseFlux(DenseFlux.EMPTY.work(), new DenseFlux.Amount(12,unit), new DenseFlux.Amount(20,unit));
        assertEquals(85,limit.encode().length());
        assertEquals(limit,DenseFlux.decode(limit.encode()));
        for (String pair : new String[]{"-4:0","4:-2","04:2","2:2","4:3","8:22","16:0","4:+2","4:","4:2@"})
            assertEquals(DenseFlux.EMPTY,DenseFlux.decode("0@" + unit + ":" + pair + "@" + unit));
        assertEquals(DenseFlux.EMPTY,DenseFlux.decode("1@" + DenseFlux.E + ":4:2@" + unit));
        assertEquals(DenseFlux.EMPTY,DenseFlux.decode("0@" + unit + ":4:2@" + DenseFlux.E));
        for (String bad : new String[]{"", "-1:4:0","1:4:21","0:13:0","0:2:0","0:4:-10","1:4:1",
                "0:04:0","1:4:0:0", "9".repeat(4096)})
            assertEquals(DenseFlux.EMPTY, DenseFlux.decode(bad));
        assertThrows(IllegalArgumentException.class, () -> new DenseFlux.Amount(-1, DenseFlux.E));
        assertThrows(IllegalArgumentException.class, () -> new DenseFlux.Amount(1, DenseFlux.E.add(BigInteger.ONE)));
        assertThrows(IllegalArgumentException.class, () -> new DenseFlux.Amount(1, BigInteger.ONE.negate()));
        assertThrows(IllegalArgumentException.class, () -> new DenseFlux.Amount(21, BigInteger.ZERO));
        var eight = DenseFlux.EMPTY;
        for (int i=0; i<10; i++) eight = eight.advance();
        var full = DenseFlux.EMPTY.receive(eight.output()).receive(eight.output());
        assertFalse(full.fits(eight.output()));
        assertThrows(IllegalStateException.class, () -> full.receive(full.input()));
    }
}
