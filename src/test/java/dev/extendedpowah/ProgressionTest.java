package dev.extendedpowah;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ProgressionTest {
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
