package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

public class SpawnEggNamesTest {

    @Test
    public void everyEggUsesTheLegacySpawnPrefixAndItsEntityName() throws Exception {
        Map<String, String> names = new HashMap<>();
        for (String line : Files
            .readAllLines(Paths.get("src/main/resources/assets/mobrewind/lang/en_US.lang"), StandardCharsets.UTF_8)) {
            int equals = line.indexOf('=');
            if (equals > 0) {
                String key = line.substring(0, equals);
                assertNull("Duplicate translation " + key, names.put(key, line.substring(equals + 1)));
            }
        }
        int eggs = 0;
        for (Map.Entry<String, String> entry : names.entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith("item.spawn_egg_") || !key.endsWith(".name")) continue;
            String entity = "entity.mobrewind." + key.substring("item.spawn_egg_".length());
            assertTrue("Missing entity translation " + entity, names.containsKey(entity));
            assertEquals(key, "Spawn " + names.get(entity), entry.getValue());
            eggs++;
        }
        assertEquals("Audit all currently registered eggs (including optional Colossoteus)", 51, eggs);
    }
}
