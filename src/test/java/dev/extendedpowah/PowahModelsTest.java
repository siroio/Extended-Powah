package dev.extendedpowah;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PowahModelsTest {
    private final Set<String> visited = new HashSet<>();
    private Map<String, JsonObject> finishes;

    @BeforeEach
    void loadAtlas() throws IOException {
        finishes = SpriteAtlas.finishes();
    }

    private JsonElement read(String path) throws IOException {
        try (var stream = getClass().getResourceAsStream("/assets/" + path + ".json")) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
    }

    @Test
    void portablePowahMaterialsHaveOneSurfaceAndNoChargeBadges() throws IOException {
        for (var stage : Technology.STAGES) {
            assertNull(getClass().getResource("/assets/extendedpowah/textures/item/mark_" + stage.id() + ".png"));
            for (var family : Set.of("crystal", "capacitor", "battery", "ender_gate")) {
                var id = family + "_" + stage.id();
                var textures = read("extendedpowah/models/item/" + id).getAsJsonObject().getAsJsonObject("textures");
                assertEquals(Set.of("layer0"), textures.keySet(), id);
                var surface = textures.get("layer0").getAsString();
                assertEquals("extendedpowah:item/" + id, surface);
                var finish = finishes.get(surface);
                assertNotNull(finish, id);
                assertTrue(finish.get("source").getAsString().startsWith("powah:item/" + family + "_"));
                assertEquals(Technology.byId(id).tier(), finish.get("tier").getAsInt(), id);
            }
        }
    }

    @Test
    void theStageChangesTheSurfaceWithoutAddingMeterGeometry() throws IOException {
        for (var spec : Technology.ALL) {
            if (spec.gear() || spec.line().bulkFluid() || Set.of("item", "portable", "bucket", "factory").contains(spec.kind())) continue;
            if (Set.of("photon_collector", "particle_accelerator", "magnetic_coil", "plasma_source").contains(spec.family())) continue;
            var json = read("extendedpowah/models/block/" + spec.id()).getAsJsonObject();
            if (spec.kind().equals("pipe") || spec.family().equals("reactor")) {
                json = json.getAsJsonObject("children").getAsJsonObject("body");
            } else {
                assertFalse(json.has("children") || json.has("elements"), spec.id());
            }
            var textures = json.getAsJsonObject("textures");
            assertNotNull(textures, spec.id());
            assertTrue(textures.entrySet().stream().map(e -> finishes.get(e.getValue().getAsString()))
                    .anyMatch(e -> e != null && e.get("tier").getAsInt() == spec.tier()), spec.id());
        }
    }

    @Test
    void machineFacesKeepTheirOwnSymbolsAndUsePowahForFunctionalSurfaces() throws IOException {
        var materials = Map.of("particle_accelerator", "energy_discharger_comps", "magnetic_coil", "energized_steel_block",
                "photon_collector", "solar_panel_top", "assembly_matrix", "energy_hopper_back");
        for (var family : materials.keySet()) {
            var ids = new HashSet<String>();
            ids.add(family);
            if (!family.equals("assembly_matrix"))
                for (var stage : Technology.STAGES) ids.add(family + "_" + stage.id());
            for (var id : ids) {
                var model = read("extendedpowah/models/block/" + id).getAsJsonObject();
                var textures = model.getAsJsonObject("textures");
                var material = "powah:block/" + materials.get(family);
                var symbol = "extendedpowah:block/" + id;
                assertEquals(symbol, read("extendedpowah/models/item/" + id).getAsJsonObject().get("parent").getAsString());
                if (id.equals("photon_collector") || id.equals("particle_accelerator")) {
                    assertEquals("minecraft:block/cube", model.get("parent").getAsString());
                    for (var face : Set.of("east", "west")) assertEquals(material, textures.get(face).getAsString());
                    for (var face : Set.of("north", "south")) assertEquals(symbol, textures.get(face).getAsString());
                    var cap = id.equals("photon_collector") ? "collector_top" : "accelerator_top";
                    for (var face : Set.of("up", "down")) assertEquals("extendedpowah:block/" + cap, textures.get(face).getAsString());
                } else {
                    assertEquals("minecraft:block/cube_column", model.get("parent").getAsString());
                    assertEquals(symbol, textures.get("side").getAsString());
                    assertEquals(material, textures.get("end").getAsString());
                }
            }
        }
    }

    @Test
    void plasmaChamberKeepsTwoInwardFacingLinersAndAnAnimatedCore() throws IOException {
        for (var stage : Technology.STAGES) {
            var id = "plasma_source_" + stage.id();
            var model = read("extendedpowah/models/block/" + id).getAsJsonObject();
            var body = model.getAsJsonObject("children").getAsJsonObject("body");
            var textures = body.getAsJsonObject("textures");
            assertEquals("powah:block/magmator_inside", textures.get("lining").getAsString());
            assertEquals("extendedpowah:block/" + id, textures.get("plasma").getAsString());
            var liners = new HashSet<String>();
            for (var part : body.getAsJsonArray("elements")) {
                var element = part.getAsJsonObject();
                for (var face : element.getAsJsonObject("faces").entrySet()) {
                    if (face.getValue().getAsJsonObject().get("texture").getAsString().equals("#lining"))
                        liners.add(element.getAsJsonArray("from").get(1).getAsInt() + ":" + face.getKey());
                }
            }
            assertEquals(Set.of("2:up", "12:down"), liners);
        }
    }

    @Test
    void storageAndConduitsOverrideTheTextureSlotUsedByTheInstalledPowahVersion() throws IOException {
        for (var stage : Technology.STAGES) {
            for (var id : Set.of("energy_cell_" + stage.id(), "ender_cell_" + stage.id(),
                    "energy_cable_" + stage.id(), "energy_cable_" + stage.id() + "_multipart")) {
                var model = read("extendedpowah/models/block/" + id).getAsJsonObject();
                if (model.has("children")) model = model.getAsJsonObject("children").getAsJsonObject("body");
                String parent = model.get("parent").getAsString().replace(":", "/models/");
                var slots = read(parent).getAsJsonObject().getAsJsonObject("textures");
                var textures = model.getAsJsonObject("textures");
                assertEquals(slots.keySet(), textures.keySet(), id);
                for (var slot : slots.entrySet()) {
                    var surface = finishes.get(textures.get(slot.getKey()).getAsString());
                    assertEquals(slot.getValue(), surface.get("source"), id);
                }
            }
        }
    }

    @Test
    void everyPowahFamilyAndConduitUsesInstalledPowahResourcesAtAllTenStages() throws IOException {
        int count = 0;
        for (var spec : Technology.ALL) {
            if (spec.gear() || spec.kind().equals("bucket") || spec.kind().equals("factory")) continue;
            String type = spec.kind().equals("portable") || spec.kind().equals("item") ? "item" : "block";
            String path = "extendedpowah/models/" + type + "/" + spec.id();
            var json = read(path);
            assertTrue(json.toString().contains("\"powah:block/") || json.toString().contains("\"powah:item/")
                    || json.toString().contains("\"powah:model/") || finishes.containsKey("extendedpowah:item/" + spec.id())
                    || spec.family().equals("reactor") && finishes.containsKey("extendedpowah:block/" + spec.id()), spec.id());
            verify(json);
            verify(read("extendedpowah/models/item/" + spec.id()));
            if (type.equals("block")) {
                var state = read("extendedpowah/blockstates/" + spec.id()).getAsJsonObject();
                verify(state);
                if (spec.kind().equals("pipe")) assertEquals(7, state.getAsJsonArray("multipart").size());
            }
            count++;
        }
        for (var id : Set.of("assembly_matrix", "photon_collector", "particle_accelerator", "magnetic_coil")) {
            verify(read("extendedpowah/blockstates/" + id));
            verify(read("extendedpowah/models/item/" + id));
            count++;
        }
        assertEquals(277, count);
    }

    @Test
    void everyFactoryHasADistinctHousingAndAWorkingPoseAtAllTwelveRanks() throws IOException {
        var silhouettes = new java.util.HashMap<String, JsonElement>();
        for (var spec : Technology.ALL) {
            if (!spec.kind().equals("factory")) continue;
            var id = spec.id();
            var state = read("extendedpowah/blockstates/" + id).getAsJsonObject();
            var variants = state.getAsJsonObject("variants");
            assertEquals(8, variants.size(), id);
            for (var active : new boolean[]{false, true}) {
                var key = id + (active ? "_on" : "");
                var ref = "extendedpowah:block/" + key;
                int angle = 0;
                for (String side : java.util.List.of("north", "east", "south", "west")) {
                    var variant = variants.getAsJsonObject("facing=" + side + ",lit=" + active);
                    assertEquals(ref, variant.get("model").getAsString());
                    assertEquals(angle, variant.has("y") ? variant.get("y").getAsInt() : 0);
                    angle += 90;
                }
                var model = read(ref.replace(":", "/models/")).getAsJsonObject();
                assertEquals("extendedpowah:block/trim_" + id.substring(spec.family().length() + 1),
                        model.getAsJsonObject("textures").get("trim").getAsString());
                var body = read(model.get("parent").getAsString().replace(":", "/models/")).getAsJsonObject();
                var parts = body.getAsJsonArray("elements");
                assertTrue(parts.size() > 1, key);
                var slots = body.getAsJsonObject("textures");
                assertEquals("extendedpowah:block/factory/" + spec.family() + (active ? "_on" : ""),
                        slots.get("process").getAsString());
                if (active) {
                    for (var texture : slots.entrySet()) {
                        var name = texture.getValue().getAsString();
                        if (!name.endsWith("_on")) continue;
                        var path = "/assets/" + name.replace(":", "/textures/") + ".png";
                        assertNotNull(getClass().getResource(path + ".mcmeta"), name);
                        try (var stream = getClass().getResourceAsStream(path)) {
                            var image = javax.imageio.ImageIO.read(stream);
                            assertEquals(16, image.getWidth(), name);
                            assertEquals(16 * 16, image.getHeight(), name);
                        }
                    }
                }
                for (var element : parts) {
                    var part = element.getAsJsonObject();
                    for (int i = 0; i < 3; i++) {
                        var min = part.getAsJsonArray("from").get(i).getAsDouble();
                        var max = part.getAsJsonArray("to").get(i).getAsDouble();
                        assertTrue(0 <= min && min < max && max <= 16, key);
                    }
                    for (var face : part.getAsJsonObject("faces").entrySet()) {
                        var texture = face.getValue().getAsJsonObject().get("texture").getAsString().substring(1);
                        assertTrue(texture.equals("trim") || slots.has(texture), key + " " + texture);
                    }
                }
                if (!active) {
                    var shape = parts.deepCopy();
                    shape.forEach(part -> {
                        part.getAsJsonObject().remove("faces");
                        part.getAsJsonObject().remove("shade");
                    });
                    var prior = silhouettes.put(spec.family(), shape);
                    if (prior != null) assertEquals(prior, shape, spec.family());
                }
            }
            verify(state);
            var item = read("extendedpowah/models/item/" + id).getAsJsonObject();
            assertTrue(item.get("parent").getAsString().startsWith("extendedpowah:block/" + id));
            verify(item);
        }
        assertEquals(5, new HashSet<>(silhouettes.values()).size());
    }

    private void verifyTexture(String ref) {
        if (finishes.containsKey(ref)) return;
        var location = getClass().getResource("/assets/" + ref.replace(":", "/textures/") + ".png");
        assertNotNull(location, ref);
        if (ref.startsWith("powah:")) assertFalse(location.toString().contains("resources/main/assets/powah"));
    }

    private void verify(JsonElement json) throws IOException {
        if (json.isJsonArray()) {
            for (var entry : json.getAsJsonArray()) verify(entry);
        }
        if (!json.isJsonObject()) return;
        for (var field : json.getAsJsonObject().entrySet()) {
            var value = field.getValue();
            if (field.getKey().equals("textures")) {
                for (var texture : value.getAsJsonObject().entrySet()) {
                    String ref = texture.getValue().getAsString();
                    if (ref.startsWith("#") || !ref.contains(":")) continue;
                    verifyTexture(ref);
                }
            } else if ((field.getKey().equals("parent") || field.getKey().equals("model")) && value.isJsonPrimitive()) {
                String model = value.getAsString();
                if ((model.startsWith("powah:") || model.startsWith("extendedpowah:")) && visited.add(model))
                    verify(read(model.replace(":", "/models/")));
            } else verify(value);
        }
    }
}
