package dev.extendedpowah;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PowahModelsTest {
    private final Set<String> visited = new HashSet<>();

    private JsonElement read(String path) throws IOException {
        try (var stream = getClass().getResourceAsStream("/assets/" + path + ".json")) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
    }

    @Test
    void everyPowahFamilyAndConduitUsesInstalledPowahResourcesAtAllFiveStages() throws IOException {
        int count = 0;
        for (var spec : Technology.ALL) {
            if (spec.kind().equals("bucket")) continue;
            if (Set.of("photon_collector", "particle_accelerator", "magnetic_coil").contains(spec.family())) continue;
            String type = spec.kind().equals("portable") || spec.kind().equals("item") ? "item" : "block";
            String path = "extendedpowah/models/" + type + "/" + spec.id();
            var json = read(path);
            assertTrue(json.toString().contains("\"powah:block/") || json.toString().contains("\"powah:item/")
                    || json.toString().contains("\"powah:model/"), spec.id());
            verify(json);
            verify(read("extendedpowah/models/item/" + spec.id()));
            if (type.equals("block")) {
                var state = read("extendedpowah/blockstates/" + spec.id()).getAsJsonObject();
                verify(state);
                if (spec.kind().equals("pipe")) assertEquals(7, state.getAsJsonArray("multipart").size());
            }
            count++;
        }
        assertEquals(123, count);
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
                    assertNotNull(getClass().getResource("/assets/" + ref.replace(":", "/textures/") + ".png"), ref);
                    if (ref.startsWith("powah:"))
                        assertFalse(getClass().getResource("/assets/" + ref.replace(":", "/textures/") + ".png")
                                .toString().contains("resources/main/assets/powah"));
                }
            } else if ((field.getKey().equals("parent") || field.getKey().equals("model")) && value.isJsonPrimitive()) {
                String model = value.getAsString();
                if ((model.startsWith("powah:") || model.startsWith("extendedpowah:")) && visited.add(model))
                    verify(read(model.replace(":", "/models/")));
            } else verify(value);
        }
    }
}
