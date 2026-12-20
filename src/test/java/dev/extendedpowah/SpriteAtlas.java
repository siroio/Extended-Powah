package dev.extendedpowah;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

final class SpriteAtlas {
    static Map<String, JsonObject> finishes() throws IOException {
        var finishes = new HashMap<String, JsonObject>();
        boolean split = SpriteAtlas.class.getResource("/assets/extendedpowah/items/battery_photon.json") != null;
        for (var atlas : split ? Set.of("items", "blocks") : Set.of("blocks")) {
            try (var stream = SpriteAtlas.class.getResourceAsStream("/assets/minecraft/atlases/" + atlas + ".json")) {
                assertNotNull(stream, atlas);
                var file = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                for (var element : file.getAsJsonArray("sources")) {
                    var entry = element.getAsJsonObject();
                    if (!entry.get("type").getAsString().equals("extendedpowah:spectrum")) continue;
                    String sprite = entry.get("sprite").getAsString();
                    String source = entry.get("source").getAsString();
                    assertEquals(split && sprite.startsWith("extendedpowah:item/") ? "items" : "blocks", atlas, sprite);
                    assertTrue(source.startsWith("powah:"), source);
                    var url = SpriteAtlas.class.getResource("/assets/" + source.replace(":", "/textures/") + ".png");
                    assertNotNull(url, source);
                    assertFalse(url.toString().contains("resources/main/assets/powah"));
                    assertNull(finishes.put(sprite, entry), sprite);
                }
            }
        }
        return finishes;
    }
}
