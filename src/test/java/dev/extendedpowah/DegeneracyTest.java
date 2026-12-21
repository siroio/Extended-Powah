package dev.extendedpowah;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DegeneracyTest {
    @Test
    void everyTraceIgnitesOneGradeAndSuppliesTwoCompleteFivePortBatchesOfTheNextObjective() {
        Set<String> traces = new HashSet<>();
        Set<Integer> settings = new HashSet<>();
        int tier = 6;
        for (var mode : Degeneracy.values()) {
            assertEquals(tier++, mode.tier);
            assertEquals(15, mode.west + mode.east);
            assertTrue(settings.add(mode.west));
            assertTrue(traces.add(mode.trace));
            assertEquals(List.of(new Beamline.Part("neutron_lamella"), new Beamline.Part("quark_plasma"),
                    new Beamline.Part(mode.trace)), mode.fuel);
            var source = Frontier.values()[mode.tier - 6];
            assertEquals(source.runs.get(0).recipe().cost, mode.ignition);
            assertEquals(source.runs.get(2).recipe().outputs.get(1).id(), mode.trace);
            var goal = mode.tier < 10 ? Frontier.values()[mode.tier - 5].runs.get(2).recipe() : Beamline.Process.GENESIS;
            assertEquals(goal.cost.times(BigInteger.TEN), mode.output);
            assertTrue(mode.output.covers(mode.ignition.times(BigInteger.TWO)));
            assertTrue(mode.synchronizedAt(mode.west, mode.east));
            assertFalse(mode.synchronizedAt(mode.east, mode.west));
            assertFalse(mode.synchronizedAt(mode.west, mode.east - 1));
        }
        assertEquals(5, traces.size());
        assertEquals(new Flux(BigInteger.TEN.pow(651), BigInteger.TEN.pow(155)), Degeneracy.PLANCK.output);
    }

    @Test
    void bothCasingsStayInBoundsAndTheDischargePeaksAtTheConvergencePoint() {
        var near = new BeamHull(10, false);
        var far = new BeamHull(10, true);
        assertTrue(near.vertices().size() < 30000 && far.vertices().size() < near.vertices().size() * .6);
        for (var hull : List.of(near,far)) {
            assertFalse(hull.vertices().isEmpty());
            assertEquals(0, hull.vertices().size() % 4);
            for (var v : hull.vertices()) assertTrue(Math.abs(v.x() - .5) < 26.5
                    && Math.abs(v.y() - .5) < 17.5 && Math.abs(v.z() - .5) < 15.5);
        }
        for (int tick = -1; tick <= Degeneracy.PERIOD; tick++) {
            int[] count = {0,0};
            CollisionMesh.compression(tick,tick,near.reactorLight,0,CollisionMesh.CONVERGENCE,0,
                    (x,y,z,color,alpha) -> {
                        assertTrue(Math.abs(x) < 26.5 && Math.abs(y) < 17.5 && Math.abs(z) < 15.5);
                        assertTrue(alpha >= 0 && alpha <= 1);
                        count[0]++;
                        if (Math.abs(x) < .01 && y == CollisionMesh.CONVERGENCE && z == 0 && alpha > .5) count[1]++;
                    });
            assertEquals(0, count[0] % 4);
            if (tick < 0) assertEquals(0, count[0]);
            else assertTrue(count[0] > 0 && count[0] < 3300);
            if (tick == 34) assertTrue(count[1] > 0);
            if (tick == Degeneracy.PERIOD) assertEquals(0, count[1]);
        }
    }

    @Test
    void opposingEnginesHaveIndependentBanksSensorsAndEightCoilsEach() {
        var parts = Degeneracy.FRAME;
        assertEquals(22, parts.size());
        assertEquals(22, parts.stream().map(p -> List.of(p.x(),p.y(),p.z())).distinct().count());
        for (var part : parts) {
            assertTrue(Math.abs(part.x()) <= 24 && Math.abs(part.y()) <= 12 && Math.abs(part.z()) <= 12);
            assertTrue(parts.contains(new Degeneracy.Part(-part.x(), part.y(), part.z(), part.kind())));
        }
        for (var kind : Degeneracy.Kind.values())
            assertEquals(kind == Degeneracy.Kind.COIL ? 16 : 2, parts.stream().filter(p -> p.kind() == kind).count());
    }
}
