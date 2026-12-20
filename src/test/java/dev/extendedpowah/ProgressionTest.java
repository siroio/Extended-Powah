package dev.extendedpowah;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ProgressionTest {
    @Test
    void fiveWorkstationsCanBeUpgradedOnACraftingTableThroughNitro() throws IOException {
        for (var family : java.util.List.of("electric_smelter", "impact_crusher", "rolling_mill", "centrifuge", "laser_etcher")) {
            String input = Technology.byId(family + "_photon").line().start();
            for (String rank : java.util.List.of("starter", "basic", "hardened", "blazing", "niotic", "spirited", "nitro")) {
                var id = family + "_" + rank;
                var recipe = resource("recipe/" + id);
                assertEquals(rank.equals("starter") ? "minecraft:crafting_shaped" : "extendedpowah:factory_upgrade",
                        recipe.get("type").getAsString());
                var pattern = recipe.getAsJsonArray("pattern");
                assertEquals(3, pattern.size());
                var key = recipe.getAsJsonObject("key");
                var middle = key.get(pattern.get(1).getAsString().substring(1, 2));
                assertEquals(input, middle.isJsonObject() ? middle.getAsJsonObject().get("item").getAsString() : middle.getAsString());
                assertTrue(key.toString().contains("powah:capacitor_" + (rank.equals("starter") ? "basic_tiny" : rank)), id);
                input = "extendedpowah:" + id;
                assertEquals(input, recipe.getAsJsonObject("result").get("id").getAsString());
                var unlock = resource("advancement/recipes/misc/" + id);
                assertEquals(input, unlock.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString());
            }
        }
    }

    private JsonObject resource(String path) throws IOException {
        var input = getClass().getResourceAsStream("/data/extendedpowah/" + path + ".json");
        assertNotNull(input, path);
        try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void vacuumOpensAfterNitroWithoutNeedingAnythingFromTheVacuum() throws IOException {
        var recipe = resource("recipe/energizing/quantum_key");
        assertEquals("powah:energizing", recipe.get("type").getAsString());
        assertTrue(recipe.get("energy").getAsLong() >= 100_000_000);
        var ingredients = recipe.getAsJsonArray("ingredients");
        assertTrue(ingredients.size() <= 6);
        assertTrue(ingredients.toString().contains("powah:nitro_crystal_block"));
        assertFalse(ingredients.toString().contains("extendedpowah:"));
        assertEquals("extendedpowah:quantum_key", recipe.getAsJsonObject("result").get("id").getAsString());
    }

    @Test
    void filledBucketsUnlockInventoryRecipesUsingOnlyThreeCobblestone() throws IOException {
        for (var fluid : new String[]{"water", "lava"}) {
            var id = "infinite_" + fluid + "_generator";
            var bucket = "minecraft:" + fluid + "_bucket";
            var recipe = resource("recipe/" + id);
            assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
            var ingredients = recipe.getAsJsonArray("ingredients").asList().stream()
                    .map(i -> i.isJsonObject() ? i.getAsJsonObject().get("item").getAsString() : i.getAsString()).toList();
            assertEquals(4, ingredients.size());
            assertEquals(1, java.util.Collections.frequency(ingredients, bucket));
            assertEquals(3, java.util.Collections.frequency(ingredients, "minecraft:cobblestone"));
            var result = recipe.getAsJsonObject("result");
            assertEquals("extendedpowah:" + id, result.get("id").getAsString());
            assertEquals(1, result.get("count").getAsInt());
            var unlock = resource("advancement/recipes/misc/" + id);
            var criterion = unlock.getAsJsonObject("criteria").getAsJsonObject("has_bucket");
            assertEquals("minecraft:inventory_changed", criterion.get("trigger").getAsString());
            assertEquals(bucket, criterion.getAsJsonObject("conditions").getAsJsonArray("items")
                    .get(0).getAsJsonObject().get("items").getAsString());
            assertEquals("extendedpowah:" + id, unlock.getAsJsonObject("rewards").getAsJsonArray("recipes").get(0).getAsString());
        }
    }

    @Test
    void quantumIslandsGenerateOreAndSpires() throws IOException {
        var generator = resource("dimension/quantum_vacuum").getAsJsonObject("generator");
        assertEquals("minecraft:end", generator.get("settings").getAsString());
        assertEquals("extendedpowah:quantum_vacuum", generator.getAsJsonObject("biome_source").get("biome").getAsString());
        var features = resource("worldgen/biome/quantum_vacuum").get("features").toString();
        for (var name : new String[]{"quantum_ore", "quantum_spire"}) {
            assertTrue(features.contains("extendedpowah:" + name));
            assertEquals("extendedpowah:" + name, resource("worldgen/placed_feature/" + name).get("feature").getAsString());
            assertTrue(resource("worldgen/configured_feature/" + name).toString().contains("extendedpowah:quantum_ore"));
        }
    }
}
