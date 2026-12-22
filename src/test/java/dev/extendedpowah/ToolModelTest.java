package dev.extendedpowah;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ToolModelTest {
    private static final String ROOT = "/assets/extendedpowah/";
    private static final List<String> TOOLS = List.of("phase_blade", "resonance_drill", "frame_projector", "flux_probe");

    private JsonObject model(String name) throws IOException {
        try (var in = getClass().getResourceAsStream(ROOT + "models/item/" + name + ".json")) {
            assertNotNull(in, name);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void eachTierCoversEveryOpaquePixelOnceWithTheSameFrontAndBackTexture() throws IOException {
        for (var tool : TOOLS) {
            var parent = model("tools/" + tool);
            var silhouette = new BitSet(256);
            var depths = new HashSet<Double>();
            for (var part : parent.getAsJsonArray("elements")) {
                var from = part.getAsJsonObject().getAsJsonArray("from");
                var to = part.getAsJsonObject().getAsJsonArray("to");
                int x = from.get(0).getAsInt(), endX = to.get(0).getAsInt();
                int y = 16 - to.get(1).getAsInt(), endY = 16 - from.get(1).getAsInt();
                assertTrue(0 <= x && x < endX && endX <= 16 && 0 <= y && y < endY && endY <= 16);
                double front = to.get(2).getAsDouble(), back = from.get(2).getAsDouble();
                assertEquals(16, front + back);
                assertTrue(front > back && front - back <= 8);
                depths.add(front - back);
                var faces = part.getAsJsonObject().getAsJsonObject("faces");
                assertEquals("[" + x + "," + y + "," + endX + "," + endY + "]",
                        faces.getAsJsonObject("south").get("uv").toString());
                assertEquals("[" + endX + "," + y + "," + x + "," + endY + "]",
                        faces.getAsJsonObject("north").get("uv").toString());
                for (var face : faces.entrySet())
                    assertEquals("#layer0", face.getValue().getAsJsonObject().get("texture").getAsString());
                for (int j = y; j < endY; j++) for (int i = x; i < endX; i++) {
                    assertFalse(silhouette.get(j * 16 + i), tool);
                    silhouette.set(j * 16 + i);
                }
            }
            assertTrue(depths.size() > 1);
            for (var spec : Technology.ALL) {
                if (!tool.equals(spec.family())) continue;
                var item = model(spec.id());
                assertEquals("extendedpowah:item/tools/" + tool, item.get("parent").getAsString());
                assertEquals("extendedpowah:item/" + spec.id(), item.getAsJsonObject("textures").get("layer0").getAsString());
                var sprite = ImageIO.read(getClass().getResource(ROOT + "textures/item/" + spec.id() + ".png"));
                for (int i = 0; i < 256; i++)
                    assertEquals(silhouette.get(i), sprite.getRGB(i % 16, i / 16) >>> 24 != 0, spec.id());
            }
        }
    }

    @Test
    void bothHandsKeepTheTipInFrameWithoutRotatingTheInventoryIcon() throws IOException {
        for (var tool : TOOLS) {
            var display = model("tools/" + tool).getAsJsonObject("display");
            assertFalse(display.has("gui"));
            for (var view : List.of("firstperson", "thirdperson")) {
                var left = display.getAsJsonObject(view + "_lefthand");
                var right = display.getAsJsonObject(view + "_righthand");
                assertEquals(left.get("scale"), right.get("scale"));
                if (view.equals("firstperson")) {
                    assertEquals(left.get("translation"), right.get("translation"));
                    for (var pose : List.of(left, right)) {
                        int side = pose == left ? -1 : 1;
                        double yaw = Math.toRadians(side * pose.getAsJsonArray("rotation").get(1).getAsDouble());
                        double roll = Math.toRadians(side * pose.getAsJsonArray("rotation").get(2).getAsDouble());
                        double scale = pose.getAsJsonArray("scale").get(0).getAsDouble();
                        var t = pose.getAsJsonArray("translation");
                        for (var part : model("tools/" + tool).getAsJsonArray("elements")) {
                            var box = part.getAsJsonObject();
                            for (int corner = 0; corner < 8; corner++) {
                                double[] v = new double[3];
                                for (int i = 0; i < 3; i++)
                                    v[i] = (box.getAsJsonArray((corner & (1 << i)) == 0 ? "from" : "to").get(i).getAsDouble() / 16 - .5) * scale;
                                double u = Math.cos(roll) * v[0] - Math.sin(roll) * v[1];
                                double x = side * (.56 + t.get(0).getAsDouble()/16) + Math.cos(yaw)*u + Math.sin(yaw)*v[2];
                                double y = -.52 + t.get(1).getAsDouble()/16 + Math.sin(roll)*v[0] + Math.cos(roll)*v[1];
                                double depth = .72 - t.get(2).getAsDouble()/16 + Math.sin(yaw)*u - Math.cos(yaw)*v[2];
                                assertTrue(Math.abs(x) < 1.24 * depth && Math.abs(y) < .70 * depth, tool + " " + side + " " + x + " " + y + " " + depth);
                            }
                        }
                    }
                    continue;
                }
                for (int i : List.of(1, 2))
                    assertEquals(left.getAsJsonArray("rotation").get(i).getAsInt(),
                            -right.getAsJsonArray("rotation").get(i).getAsInt());
            }
        }
    }
}
