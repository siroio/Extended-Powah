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

class AssetsTest {
    private static final String ASSETS = "/assets/extendedpowah/";

    private JsonObject json(String path) throws IOException {
        try (var stream = getClass().getResourceAsStream(ASSETS + path + ".json")) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void shaderIsPackagedWithTheSharedRefractionFunctionOnEitherRenderer() throws IOException {
        var legacy = getClass().getResource(ASSETS + "shaders/post/refraction.json") != null;
        String path = ASSETS + "shaders/" + (legacy ? "program" : "core") + "/refraction.fsh";
        try (var input = getClass().getResourceAsStream(path)) {
            assertNotNull(input);
            var source = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            assertFalse(source.contains("${refraction}"));
            assertTrue(source.contains("void main()"));
            assertTrue(source.contains("SceneDepth"));
            if (legacy) {
                var program = json("shaders/program/refraction");
                assertEquals("extendedpowah:refraction", program.get("fragment").getAsString());
                assertEquals(2, json("shaders/post/refraction").getAsJsonArray("passes").size());
            }
        }
    }

    @Test
    void eachSoundHasItsOwnVorbisRecordingAndLocalizedSubtitle() throws IOException {
        var sounds = json("sounds");
        for (var id : List.of("acceleration", "impact", "transit", "pulse")) {
            var event = sounds.getAsJsonObject(id);
            String key = event.get("subtitle").getAsString();
            assertTrue(json("lang/en_us").has(key));
            assertTrue(json("lang/ja_jp").has(key));
            assertEquals("extendedpowah:" + id, event.getAsJsonArray("sounds").get(0).getAsString());
            try (var stream = getClass().getResourceAsStream(ASSETS + "sounds/" + id + ".ogg")) {
                assertNotNull(stream);
                var header = new String(stream.readNBytes(64), StandardCharsets.ISO_8859_1);
                assertTrue(header.startsWith("OggS") && header.contains("vorbis"));
            }
        }
    }

    @Test
    void portableLightsMatchRealItemsAndTachyonsGiveFullLight() throws IOException {
        for (String id : List.of("photon_capsule", "quantum_key", "tachyon_particle", "tachyon_core", "quark_core")) {
            var light = json("dynamiclights/item/" + id);
            assertEquals("extendedpowah:" + id, light.getAsJsonObject("match").get("items").getAsString());
            assertTrue(light.get("luminance").getAsInt() >= 8);
            assertTrue(light.get("luminance").getAsInt() <= 15);
            if (id.startsWith("tachyon")) assertEquals(15, light.get("luminance").getAsInt());
        }
    }

    @Test
    void everyCoolantHasAVisibleSourceAndAnAnimatedSurface() throws IOException {
        for (var stage : Technology.STAGES) {
            var fluid = "coolant_" + stage.id();
            assertTrue(json("blockstates/" + fluid).has("variants"));
            for (var variant : List.of("still", "flow")) {
                var path = ASSETS + "textures/block/" + fluid + "_" + variant + ".png";
                try (var stream = getClass().getResourceAsStream(path)) {
                    assertNotNull(stream, path);
                    var image = ImageIO.read(stream);
                    assertTrue(image.getHeight() > image.getWidth());
                    assertNotNull(getClass().getResource(path + ".mcmeta"));
                }
            }
        }
    }

    @Test
    void onlyTheLiquidSurfaceCoversTheVanillaBucket() throws IOException {
        for (var stage : Technology.STAGES) {
            var id = "coolant_bucket_" + stage.id();
            var model = json("models/item/" + id);
            assertEquals("minecraft:item/generated", model.get("parent").getAsString());
            var layers = model.getAsJsonObject("textures");
            assertEquals(2, layers.size());
            assertEquals("minecraft:item/bucket", layers.get("layer0").getAsString());
            assertEquals("extendedpowah:item/" + id, layers.get("layer1").getAsString());
            if (getClass().getResource(ASSETS + "items/battery_photon.json") != null)
                assertEquals("extendedpowah:item/" + id, json("items/" + id).getAsJsonObject("model").get("model").getAsString());
            var image = ImageIO.read(getClass().getResource(ASSETS + "textures/item/" + id + ".png"));
            int tint = Integer.parseInt(stage.color(), 16);
            boolean highlight = false;
            for (int frame = 0; frame < 16; frame++) {
                int colored = 0;
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int pixel = image.getRGB(x, frame * 16 + y);
                    boolean liquid = switch (y) {
                        case 2, 5 -> x >= 5 && x <= 10;
                        case 3, 4 -> x >= 3 && x <= 12;
                        default -> false;
                    };
                    if (!liquid) assertEquals(0, pixel, id);
                    else {
                        assertEquals(255, pixel >>> 24);
                        if ((pixel & 0xffffff) == tint) colored++;
                        if ((pixel & 0xffffff) == 0xf4ffff) highlight = true;
                    }
                }
                assertTrue(colored >= 12, id);
            }
            assertEquals(Technology.byId(id).tier() > Technology.GRAVITON, highlight, id);
            assertEquals(Math.min(15, 10 + Technology.byId(id).tier()), json("dynamiclights/item/" + id).get("luminance").getAsInt());
        }
    }

    @Test
    void coolantAndAcceleratorTexturesMoveInsideAFixedSilhouette() throws IOException {
        for (var stage : Technology.STAGES) {
            for (var family : List.of("item/coolant_bucket", "block/magnetic_coil", "block/photon_collector",
                    "block/particle_accelerator", "block/trim")) {
                var file = ASSETS + "textures/" + family + "_" + stage.id() + ".png";
                try (var stream = getClass().getResourceAsStream(file)) {
                    assertNotNull(stream, file);
                    var image = ImageIO.read(stream);
                    assertNotNull(getClass().getResource(file + ".mcmeta"), file);
                    assertEquals(16 * 16, image.getHeight(), file);
                    boolean changed = false;
                    for (int y = 16; y < image.getHeight(); y++) {
                        for (int x = 0; x < 16; x++) {
                            int base = image.getRGB(x, y % 16);
                            int current = image.getRGB(x, y);
                            assertEquals(base >>> 24, current >>> 24, file);
                            changed |= current != base;
                        }
                    }
                    assertTrue(changed, file);
                }
            }
        }
    }

    @Test
    void industrialMaterialsHaveDistinctPixelArtWithFixedEdgesDuringHighlights() throws IOException {
        var silhouettes = new HashSet<BitSet>();
        for (var product : Industry.PRODUCTS) {
            var file = ASSETS + "textures/item/" + product.id() + ".png";
            try (var stream = getClass().getResourceAsStream(file)) {
                assertNotNull(stream, file);
                var image = ImageIO.read(stream);
                assertEquals(16, image.getWidth(), file);
                assertEquals(16 * 16, image.getHeight(), file);
                var mask = new BitSet(256);
                var palette = new HashSet<Integer>();
                boolean animated = false;
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < 16; x++) {
                        int base = image.getRGB(x, y % 16);
                        int pixel = image.getRGB(x, y);
                        assertEquals(base >>> 24, pixel >>> 24, file);
                        if ((pixel >>> 24) == 0) continue;
                        assertEquals(255, pixel >>> 24, file);
                        mask.set((y % 16) * 16 + x);
                        palette.add(base);
                        animated |= pixel != base;
                    }
                }
                assertTrue(silhouettes.add(mask), "Reused outline in " + file);
                assertTrue(palette.size() >= 8, "Missing material shading in " + file);
                assertTrue(animated, file);
            }
        }
    }

    @Test
    void allItemsHaveTranslatedInstructionsAndResolvablePixelArt() throws IOException {
        var finishes = SpriteAtlas.finishes();
        var en = json("lang/en_us");
        var ja = json("lang/ja_jp");
        assertEquals(en.keySet(), ja.keySet());
        var ids = new java.util.ArrayList<>(List.of("quantum_key", "quantum_ore", "quantum_alloy", "cryogel", "photon_capsule",
                "particle_accelerator", "photon_collector", "quantum_pipe", "magnetic_coil", "quark_core", "higgs_core",
                "tachyon_particle", "tachyon_core", "assembly_matrix"));
        Technology.ALL.forEach(spec -> ids.add(spec.id()));
        Components.PARTS.forEach(part -> ids.add(part.id()));
        Industry.PRODUCTS.forEach(product -> ids.add(product.id()));
        ids.addAll(List.of("positron_trap", "antiproton_trap", "vacuum_resonator"));
        ids.addAll(Beamline.ITEMS);
        ids.add("beam_prism");
        ids.add("horizon_key");
        for (var station : Beamline.Station.values()) ids.add(station.id);
        ids.addAll(List.of("flavor_detector", "matter_bus", "field_conduit", "field_probe", "cosmic_anchor"));
        for (var upgrade : LineUpgrade.values()) ids.add(upgrade.id);
        assertEquals(971, ids.size());
        for (var id : ids) {
            var model = json("models/item/" + id);
            boolean block = getClass().getResource(ASSETS + "blockstates/" + id + ".json") != null;
            if (block) {
                var state = json("blockstates/" + id);
                assertTrue(state.has("variants") || state.has("multipart"), id);
                model = json("models/block/" + id);
            }
            for (var texture : model.getAsJsonObject("textures").entrySet()) {
                var sprite = texture.getValue().getAsString();
                if (!sprite.startsWith("extendedpowah:") || finishes.containsKey(sprite)) continue;
                var file = sprite.replace("extendedpowah:", ASSETS + "textures/") + ".png";
                try (var stream = getClass().getResourceAsStream(file)) {
                    assertNotNull(stream, file);
                    var image = ImageIO.read(stream);
                    assertEquals(16, image.getWidth());
                    if (Technology.byId(id) != null || id.equals("assembly_matrix") || Industry.isProduct(id)) {
                        assertEquals(16 * 16, image.getHeight());
                        assertNotNull(getClass().getResource(file + ".mcmeta"));
                    } else if (Components.ITEMS.containsKey("extendedpowah:" + id) && Components.ITEMS.get("extendedpowah:" + id).rank() >= 12) {
                        assertEquals(16 * 9, image.getHeight());
                        assertNotNull(getClass().getResource(file + ".mcmeta"));
                    } else assertEquals(16, image.getHeight());
                }
            }
            var name = (block ? "block" : "item") + ".extendedpowah." + id;
            assertTrue(ja.has(name), name);
            assertTrue(ja.has(name + ".hint"), name);
        }
    }

    @Test
    void allGearSpritesAnimateWithinOneFixedSixteenPixelSilhouette() throws IOException {
        var seen = new HashSet<String>();
        for (var spec : Technology.ALL) {
            if (!spec.gear()) continue;
            var path = ASSETS + "textures/item/" + spec.id() + ".png";
            try (var input = getClass().getResourceAsStream(path)) {
                assertNotNull(input, path);
                var sprite = ImageIO.read(input);
                assertEquals(16, sprite.getWidth());
                assertEquals(256, sprite.getHeight());
                var colors = new HashSet<Integer>();
                var glints = new BitSet(256);
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int base = sprite.getRGB(x, y);
                    colors.add(base);
                    for (int f = 1; f < 16; f++) {
                        int pixel = sprite.getRGB(x, y + f * 16);
                        assertEquals(base >>> 24, pixel >>> 24, path);
                        if (base != pixel) glints.set(y * 16 + x);
                    }
                }
                assertTrue(colors.size() >= 10 && glints.cardinality() >= 8, spec.id());
                assertTrue(seen.add(java.util.Arrays.toString(sprite.getRGB(0, 0, 16, 16, null, 0, 16))), path);
            }
        }
        assertEquals(187, seen.size());
    }

    @Test
    void toolUpgradesRetainTheirSilhouetteAndOnlyTheEnergyInlaysPulse() throws IOException {
        var silhouettes = new HashSet<BitSet>();
        for (var family : List.of("phase_blade", "resonance_drill", "frame_projector", "flux_probe")) {
            BitSet reference = null;
            int ranks = 0;
            for (var spec : Technology.ALL) {
                if (!family.equals(spec.family())) continue;
                var path = ASSETS + "textures/item/" + spec.id() + ".png";
                var sprite = ImageIO.read(getClass().getResource(path));
                try (var metadata = getClass().getResourceAsStream(path + ".mcmeta")) {
                    assertNotNull(metadata);
                    var animation = JsonParser.parseReader(new InputStreamReader(metadata, StandardCharsets.UTF_8))
                            .getAsJsonObject().getAsJsonObject("animation");
                    assertEquals(2, animation.get("frametime").getAsInt());
                }
                var silhouette = new BitSet(256);
                for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                    int base = sprite.getRGB(x, y);
                    if (base == 0) continue;
                    silhouette.set(y * 16 + x);
                    assertEquals(base, sprite.getRGB(x, y + 240), spec.id());
                    if (base == 0xff080d18 || base == 0xffb5ceda || base == 0xff677e92)
                        for (int frame = 1; frame < 16; frame++)
                            assertEquals(base, sprite.getRGB(x, y + 16 * frame), spec.id());
                }
                if (reference == null) reference = silhouette;
                assertEquals(reference, silhouette, spec.id());
                ranks++;
            }
            assertEquals(17, ranks, family);
            assertTrue(silhouettes.add(reference), family);
        }
    }

    @Test
    void everyStageIncludesTwoWearableArmorLayersAndTheCorrectCuriosTags() throws IOException {
        for (var spec : Technology.ALL) {
            if (!spec.family().equals("field_helmet")) continue;
            var stageId = spec.id().substring("field_helmet_".length());
            var name = "field_" + stageId;
            boolean legacy = getClass().getResource(ASSETS + "equipment/" + name + ".json") == null;
            for (int layer : List.of(1, 2)) {
                String path = legacy ? "models/armor/" + name + "_layer_" + layer
                        : "entity/equipment/" + (layer == 1 ? "humanoid/" : "humanoid_leggings/") + name;
                try (var input = getClass().getResourceAsStream(ASSETS + "textures/" + path + ".png")) {
                    assertNotNull(input, path);
                    var skin = ImageIO.read(input);
                    assertEquals(64, skin.getWidth());
                    assertEquals(32, skin.getHeight());
                    assertNotEquals(0, skin.getRGB(layer == 1 ? 10 : 5, layer == 1 ? 10 : 24) >>> 24);
                }
            }
            for (var kind : List.of("gravity_ring", "reach_bracelet", "vitality_necklace")) {
                var slot = kind.substring(kind.indexOf('_') + 1);
                try (var input = getClass().getResourceAsStream("/data/curios/tags/item/" + slot + ".json")) {
                    assertNotNull(input, slot);
                    assertTrue(JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8))
                            .getAsJsonObject().getAsJsonArray("values").contains(
                                    new com.google.gson.JsonPrimitive("extendedpowah:" + kind + "_" + stageId)));
                }
            }
        }
    }

    @Test
    void milestonesLeadFromTheQuantumKeyToStellarIgnition() throws IOException {
        String previous = null;
        for (String id : List.of("quantum_key",
                "assembly_matrix",
                "crystal_graviton",
                "vacuum_resonator",
                "dirac_core",
                "axion_condensate",
                "neutralino_relic",
                "gravitino_residue",
                "pulsar_core",
                "inflaton_mode",
                "planck_metric",
                "crystal_planck",
                "universe_seed",
                "field_cell",
                "casimir_plate",
                "stellar_nucleus",
                "cosmic_anchor",
                "artificial_universe",
                "artificial_star")) {
            try (var in = getClass().getResourceAsStream("/data/extendedpowah/advancement/frontier/" + id + ".json")) {
                assertNotNull(in, id);
                var node = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                if (previous == null) assertFalse(node.has("parent"));
                else assertEquals("extendedpowah:frontier/" + previous, node.get("parent").getAsString());
                var criteria = node.getAsJsonObject("criteria");
                if (id.equals("artificial_universe")) {
                    var arrival = criteria.getAsJsonObject("arrive");
                    assertEquals("minecraft:changed_dimension", arrival.get("trigger").getAsString());
                    assertEquals("extendedpowah:artificial_universe", arrival.getAsJsonObject("conditions").get("to").getAsString());
                } else if (id.equals("artificial_star")) {
                    assertEquals("minecraft:impossible", criteria.getAsJsonObject("ignite").get("trigger").getAsString());
                } else {
                    var parts = id.equals("field_cell") ? List.of("field_cell", "field_conduit", "field_probe", "spacetime_controller")
                            : List.of(id);
                    assertEquals(parts.size(), criteria.size());
                    for (String part : parts) {
                        var task = criteria.getAsJsonObject(parts.size() == 1 ? "collect" : part);
                        assertEquals("minecraft:inventory_changed", task.get("trigger").getAsString());
                        assertEquals("extendedpowah:" + part, task.getAsJsonObject("conditions").getAsJsonArray("items")
                                .get(0).getAsJsonObject().get("items").getAsString());
                    }
                }
                for (var lang : List.of("lang/en_us", "lang/ja_jp"))
                    for (var label : List.of("title", "description"))
                        assertTrue(json(lang).has(node.getAsJsonObject("display").getAsJsonObject(label).get("translate").getAsString()));
            }
            previous = id;
        }
    }
}
