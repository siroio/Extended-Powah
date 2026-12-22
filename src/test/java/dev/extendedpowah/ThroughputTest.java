package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import static java.math.BigInteger.*;
import static org.junit.jupiter.api.Assertions.*;

class ThroughputTest {
    @Test
    void everyBoundaryAndItsNeighborsInvertExactly() {
        var ends = java.util.List.of(valueOf(64), valueOf(256), valueOf(1024), valueOf(4096),
                TEN.pow(6), TEN.pow(9), TEN.pow(12), TEN.pow(15), TEN.pow(18), TEN.pow(21),
                TEN.pow(24), TEN.pow(27), TEN.pow(30), TEN.pow(33), TEN.pow(33).shiftLeft(4));
        var rates = java.util.List.of(ONE, valueOf(64), valueOf(1024), valueOf(16384), TEN.pow(6),
                TEN.pow(16), TEN.pow(36), TEN.pow(62), TEN.pow(102), TEN.pow(144), TEN.pow(190),
                TEN.pow(242), TEN.pow(302), TEN.pow(390), TEN.pow(390));
        int tested = 0;
        for (var spec : Technology.ALL) {
            if (!spec.kind().equals("factory")) continue;
            tested++;
            var fee = Industry.fee(spec.family());
            var start = ZERO;
            var total = ZERO;
            for (int i = 0; i < ends.size(); i++) {
                var step = rates.get(i).multiply(fee);
                for (var n : java.util.List.of(start.add(ONE), ends.get(i).subtract(ONE), ends.get(i))) {
                    var expected = total.add(n.subtract(start).multiply(step));
                    assertEquals(expected, Throughput.cost(fee,n));
                    assertEquals(n, Throughput.affordable(fee,expected));
                    assertEquals(n.subtract(ONE), Throughput.affordable(fee,expected.subtract(ONE)));
                }
                total = total.add(ends.get(i).subtract(start).multiply(step));
                start = ends.get(i);
            }
        }
        assertEquals(85, tested);
    }

    @Test
    void crushAtTwoPointOneBillionAndFullPower() {
        var fee = valueOf(4000);
        var budget = valueOf(2_100_000_000);
        assertEquals(valueOf(756), Throughput.affordable(fee,budget));
        assertEquals(valueOf(2_592_000), budget.subtract(Throughput.cost(fee,valueOf(756))));
        assertEquals(valueOf(204_521_728_000L), Throughput.cost(fee,valueOf(4096)));
        assertEquals(valueOf(3_983_820_521_728_000L), Throughput.cost(fee,TEN.pow(6)));
    }

    @Test
    void harvestingChangesFeOnly() {
        int[] old = {7,18,22,28,40,60,76,88,96,108,124};
        for (int i = 0; i < old.length; i++)
            assertEquals(new Flux(TEN.pow(old[i]+4), TEN.pow(old[i]-4)), Extraction.power(i));
    }
}
