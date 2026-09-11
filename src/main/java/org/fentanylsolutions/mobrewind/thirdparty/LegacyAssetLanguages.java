package org.fentanylsolutions.mobrewind.thirdparty;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Keep original JSON untouched and generate the UTF-8, region-capitalized files read by 1.7.10. */
final class LegacyAssetLanguages {

    private LegacyAssetLanguages() {}

    static void convert(Path pack, String namespace) throws IOException {
        Path languages = pack.resolve("assets")
            .resolve(namespace)
            .resolve("lang");
        if (!Files.isDirectory(languages)) return;
        try (java.util.stream.Stream<Path> files = Files.list(languages)) {
            for (Path source : (Iterable<Path>) files.filter(
                p -> p.getFileName()
                    .toString()
                    .endsWith(".json"))::iterator) {
                String locale = source.getFileName()
                    .toString()
                    .replaceFirst("\\.json$", "");
                if (!locale.matches("[a-z]{2,3}_[a-z0-9]{2,3}")) continue;
                String[] parts = locale.split("_");
                Path target = languages.resolve(parts[0] + "_" + parts[1].toUpperCase(Locale.ROOT) + ".lang");
                if (Files.exists(target)) continue;
                JsonObject json;
                try (Reader reader = Files.newBufferedReader(source, StandardCharsets.UTF_8)) {
                    json = new JsonParser().parse(reader)
                        .getAsJsonObject();
                }
                Map<String, String> entries = new TreeMap<>();
                for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                    String key = entry.getKey();
                    if (key.contains("=") || key.contains("\n") || key.contains("\r") || key.startsWith("#")) continue;
                    if (!entry.getValue()
                        .isJsonPrimitive()
                        || !entry.getValue()
                            .getAsJsonPrimitive()
                            .isString())
                        continue;
                    entries.put(
                        key,
                        entry.getValue()
                            .getAsString()
                            .replace('\n', ' ')
                            .replace('\r', ' '));
                }
                // Only implemented integrations receive aliases; never overwrite another port's names.
                if (namespace.equals("thalassophobia")) {
                    alias(entries, "entity.thalassophobia.colossoteus", "entity.mobrewind.colossoteus.name");
                    alias(entries, "item.thalassophobia.colossoteus_spawn_egg", "item.spawn_egg_colossoteus.name");
                    // Keep the legacy English "Spawn <mob>" convention used by every other Mob Rewind egg.
                    if (locale.equals("en_us") && entries.containsKey("entity.thalassophobia.colossoteus")) entries.put(
                        "item.spawn_egg_colossoteus.name",
                        "Spawn " + entries.get("entity.thalassophobia.colossoteus"));
                    alias(
                        entries,
                        "item.thalassophobia.colossoteus_fossil",
                        "item.thalassophobia_colossoteus_fossil.name");
                    alias(entries, "item.thalassophobia.sonar_organ", "item.thalassophobia_sonar_organ.name");
                    alias(entries, "item.thalassophobia.raw_fish_meat", "item.thalassophobia_raw_fish_meat.name");
                    alias(
                        entries,
                        "entity.thalassophobia.colossoteus_fossil_entity",
                        "entity.mobrewind.colossoteus_fossil.name");
                }
                StringBuilder text = new StringBuilder();
                for (Map.Entry<String, String> entry : entries.entrySet()) text.append(entry.getKey())
                    .append('=')
                    .append(entry.getValue())
                    .append('\n');
                Files.write(
                    target,
                    text.toString()
                        .getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    private static void alias(Map<String, String> entries, String from, String to) {
        if (entries.containsKey(from)) entries.put(to, entries.get(from));
    }
}
