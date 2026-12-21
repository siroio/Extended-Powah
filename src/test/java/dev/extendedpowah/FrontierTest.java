package dev.extendedpowah;

import dev.extendedpowah.Beamline.Process;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FrontierTest {
    @Test
    void fivePhysicalFramesHaveFourIndependentBanksEightCoilsAndFourAnalogPorts() {
        assertEquals(5, Frontier.values().length);
        for (var line : Frontier.values()) {
            var points = line.frame.parts();
            assertTrue(points.size() > 1500, line.name());
            assertEquals(points.size(), points.stream().map(Megastructure.Part::point).distinct().count());
            assertEquals(4, points.stream().filter(p -> p.kind() == Megastructure.Kind.CELL).count());
            assertEquals(8, points.stream().filter(p -> p.kind() == Megastructure.Kind.COIL).count());
            assertEquals(4, points.stream().filter(p -> p.kind() == Megastructure.Kind.LAMP).count());
            assertTrue(points.stream().noneMatch(p -> Math.abs(p.point().x()) + Math.abs(p.point().z()) <= 2 && p.point().y() == 0));
            for (var point : points) {
                assertTrue(Math.abs(point.point().x()) <= line.x);
                assertTrue(Math.abs(point.point().y()) <= line.y);
                assertTrue(Math.abs(point.point().z()) <= line.z);
            }
            assertTrue(line.x >= 64 && line.y >= 16 && line.z >= 24);
        }
    }

    @Test
    void eachRunHasAnUnambiguousWorkingConfigurationAndSilenceNeverTriggersIt() {
        for (var line : Frontier.values()) {
            assertNull(line.resolve(0, 0, 0, 0));
            assertEquals(line.runs.size(), line.runs.stream().map(Frontier.Run::target).distinct().count());
        }
        assertEquals(Process.AXIAL, Frontier.HALOSCOPE.resolve(8, 4, 3, 1));
        assertEquals(Process.ECHO, Frontier.HALOSCOPE.resolve(1, 12, 9, 5));
        assertEquals(Process.AXION, Frontier.HALOSCOPE.resolve(9, 7, 10, 2));
        assertEquals(Process.RECOIL, Frontier.TPC.resolve(8, 6, 5, 3));
        assertEquals(Process.VETO, Frontier.TPC.resolve(5, 7, 13, 1));
        assertEquals(Process.NEUTRALINO, Frontier.TPC.resolve(14, 5, 1, 9));
        assertEquals(Process.INJECTION, Frontier.COLLIDER.resolve(10, 3, 9, 8));
        assertEquals(Process.COUNTER, Frontier.COLLIDER.resolve(4, 11, 7, 13));
        assertEquals(Process.GRAVITINO, Frontier.COLLIDER.resolve(14, 8, 7, 12));
        assertEquals(Process.BUBBLE, Frontier.INFLATOR.resolve(8, 4, 2, 1));
        assertEquals(Process.INFLATION, Frontier.INFLATOR.resolve(1, 3, 6, 12));
        assertEquals(Process.INFLATON, Frontier.INFLATOR.resolve(12, 8, 5, 2));
        assertEquals(Process.CLOCK, Frontier.OBSERVATORY.resolve(3, 6, 7, 9));
        assertEquals(Process.ROD, Frontier.OBSERVATORY.resolve(8, 5, 14, 2));
        assertEquals(Process.PLANCK, Frontier.OBSERVATORY.resolve(9, 1, 11, 15));
        assertEquals(Process.GENESIS, Frontier.OBSERVATORY.resolve(15, 11, 13, 7));
        assertEquals(Process.AXIAL, Frontier.HALOSCOPE.resolve(6, 5, 1, 2));
    }

    @Test
    void eachTierHasAReachableFeedChainAndAllFiveAreRequiredForGenesis() {
        var produced = new HashSet<String>();
        var needed = new HashSet<String>();
        for (var line : Frontier.values()) {
            for (var run : line.runs) for (var out : run.recipe().outputs) needed.add(out.id());
        }
        for (var line : Frontier.values()) {
            for (var run : line.runs) {
                var recipe = run.recipe();
                assertEquals(line.station, recipe.station);
                for (var part : recipe.inputs)
                    if (needed.contains(part.id())) assertTrue(produced.contains(part.id()), part.id());
                for (var part : recipe.outputs) {
                    assertFalse(BulkStock.ALLOWED.contains("extendedpowah:" + part.id()));
                    assertTrue(produced.add(part.id()));
                }
                var plan = Stellar.from(recipe);
                if (plan != null) for (var part : plan.parts) {
                    assertTrue(BulkStock.ALLOWED.contains(part.item()));
                    assertTrue(part.amount().compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0);
                    assertTrue(part.amount().compareTo(BulkStock.LIMIT) <= 0);
                }
            }
            var seed = line.runs.get(2).recipe().outputs.getFirst().id();
            assertEquals("extendedpowah:" + seed, Technology.STAGES.get(line.tier - 1).seed());
            assertTrue(Process.GENESIS.inputs.stream().anyMatch(part -> part.id().equals(seed)));
        }
        assertEquals(21, produced.size());
        assertEquals(List.of(new Beamline.Part("universe_seed")), Process.GENESIS.outputs);
    }

    @Test
    void constructionGuideAndRunningHullsHaveDistinctMeshesAndFiniteLightAtEveryStage() {
        for (var line : Frontier.values()) {
            var preview = new BeamHull(line, true);
            var complete = new BeamHull(line, false);
            assertFalse(preview.vertices().isEmpty());
            assertTrue(complete.vertices().size() > preview.vertices().size());
            assertTrue(complete.vertices().size() < 150000);
            assertTrue(complete.vertices().stream().anyMatch(v -> Math.abs(v.x()) < 10 && v.y() > 5
                    && v.y() < 12 && Math.abs(v.z()) < 10), "Missing central instrument for " + line.name());
            for (int time : List.of(0, 12, 28, 36, 53, 71)) {
                int[] points = {0};
                CollisionMesh.experiment(time, time, line, 0, 102, 0, (x,y,z,color,alpha) -> {
                    assertTrue(Double.isFinite(x + y + z + alpha));
                    assertTrue(alpha >= 0 && alpha <= 1);
                    points[0]++;
                });
                assertTrue(points[0] > 0 && points[0] % 4 == 0);
            }
        }
    }
}
