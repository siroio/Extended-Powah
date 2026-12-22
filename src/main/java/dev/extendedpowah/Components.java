package dev.extendedpowah;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

final class Components {
    record Part(String id, int rank, String station, List<String> inputs, int count, int energy) {
        String item() { return "extendedpowah:" + id; }
        boolean processed() { return !station.equals("table") && !station.equals("orb"); }
        int minimum() { return Math.max(0,rank-1); }
    }
    private record Catalog(List<Part> parts, Map<String,String> upgrades) {}
    private static final Catalog DATA = load();
    static final List<Part> PARTS = List.copyOf(DATA.parts());
    static final Map<String,String> UPGRADES = Map.copyOf(DATA.upgrades());
    static final Map<String,Part> ITEMS = PARTS.stream().collect(Collectors.toUnmodifiableMap(Part::item,Function.identity()));

    private static Catalog load() {
        try (var stream = Components.class.getResourceAsStream("/extendedpowah-components.json");
             var reader = new InputStreamReader(stream,StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader,Catalog.class);
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }
}
