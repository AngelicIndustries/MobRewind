package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.client.model.ModelMysteriousWorm;
import org.fentanylsolutions.mobrewind.client.model.ModelVoidWorm;
import org.fentanylsolutions.mobrewind.client.model.ModelVoidWormBeak;
import org.fentanylsolutions.mobrewind.client.model.ModelVoidWormBody;
import org.fentanylsolutions.mobrewind.client.model.ModelVoidWormShot;
import org.fentanylsolutions.mobrewind.client.model.ModelVoidWormTail;
import org.junit.Test;

public final class VoidWormParityTest {

    @Test
    public void sourceMeshesAndAtlasSizes() {
        com.github.alexthe666.citadel.client.model.AdvancedEntityModel<?>[] models = { new ModelVoidWorm(0),
            new ModelVoidWormBody(0), new ModelVoidWormTail(0), new ModelVoidWormShot(), new ModelVoidWormBeak(),
            new ModelMysteriousWorm() };
        int[] parts = { 11, 10, 6, 3, 3, 5 }, atlas = { 256, 128, 256, 64, 64, 32 };
        for (int i = 0; i < models.length; i++) {
            int count = 0;
            for (Object p : models[i].getAllParts()) count++;
            assertEquals(
                models[i].getClass()
                    .getName(),
                parts[i],
                count);
            assertEquals(atlas[i], models[i].texWidth);
            assertEquals(atlas[i], models[i].texHeight);
        }
    }

    @Test
    public void allPinnedAssetsRetainOriginalBytes() throws Exception {
        int count = 0;
        for (String line : Files
            .readAllLines(Paths.get("src/test/resources/void-worm-assets.sha256"), StandardCharsets.UTF_8)) {
            String[] entry = line.split("  ", 2);
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/" + entry[1]))))
                hash.append(String.format("%02x", b & 255));
            assertEquals(entry[1], entry[0], hash.toString());
            count++;
        }
        assertEquals(81, count);
    }

    @Test
    public void nativeCarvingFallbackReferencesInstalledAssetsOnly() throws Exception {
        String json = new String(
            Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/sounds.json")),
            StandardCharsets.UTF_8);
        com.google.gson.JsonArray sounds = new com.google.gson.JsonParser().parse(json)
            .getAsJsonObject()
            .getAsJsonObject("carver.hit")
            .getAsJsonArray("sounds");
        assertEquals(4, sounds.size());
        for (int i = 0; i < 4; i++) assertEquals(
            "minecraft:dig/stone" + (i + 1),
            sounds.get(i)
                .getAsString());
    }
}
