package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fentanylsolutions.mobrewind.client.model.ModelGorilla;
import org.junit.Test;

public class GorillaAssetParityTest {

    @Test
    public void exactUpstreamBinaryAssetsArePresent() throws IOException, NoSuchAlgorithmException {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("textures/entity/gorilla.png", "b88afbd39ad16dce2f0181e5768a5fe04587ac360c284802ca96ac696fab8156");
        expected.put(
            "textures/entity/gorilla_silverback.png",
            "0bec4a67117124137bdd79bf4ad62a333215462124f9f20886884ea946a2e9f7");
        expected
            .put("textures/entity/gorilla_dk.png", "30c33e23b11abb334bb54fe90585b05c3116770f844d1f3827e4f8f4b18849c0");
        expected.put(
            "textures/entity/gorilla_funky.png",
            "57c978338ea01f6778296bd15205f653302ef3ec0e836386c46fc8aa6e42db62");
        expected.put("textures/items/banana.png", "cdcbe690afc5cf0c7935b68fc24f4237f811bc17fc1d962b21ac020745329484");
        expected.put("textures/items/halo.png", "224d09cddcd3a0132ca26e15842d9abe76d4d6a88476d37fdec1a87a484d5388");
        expected.put("sounds/gorilla_idle_0.ogg", "6d8c58dab50a07789550647aedd7c5672078110d76a3d90f3f716da7aa82cd9f");
        expected.put("sounds/gorilla_idle_1.ogg", "ca384945f6ca887e0745e8effcf97ac5e63b9b2a04552e4e868a83aa9436df83");
        expected.put("sounds/gorilla_idle_2.ogg", "cf791bd609f52f8ded06d06b620fa7706f8d8850dc9d298d15890aae4847887a");
        expected.put("sounds/gorilla_idle_3.ogg", "8da4a9215eb90451dedd2a3fff57515710d622c82676fe7840169ae35db6c170");
        expected.put("sounds/gorilla_hurt_0.ogg", "c06bb5a6ee553d770752e85a1b2286e4df3957060705de5dc3be60bcd9d94965");
        expected.put("sounds/gorilla_hurt_1.ogg", "a54ac61595f5bf3ae46853fe8086d13e858f6ddb876ac1359909140dc72741dd");
        expected.put("sounds/gorilla_hurt_2.ogg", "d3046b8cee4c3fa2c6d0eca10fd4ecbda8b78d988ccf3d11e6b2d30acdec0718");
        for (Map.Entry<String, String> asset : expected.entrySet()) {
            Path path = Paths.get("src/main/resources/assets/mobrewind")
                .resolve(asset.getKey());
            assertEquals(asset.getKey(), asset.getValue(), sha256(path));
        }
    }

    @Test
    public void sourceSoundEventsAreRegistered() throws IOException {
        String json = new String(
            Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/sounds.json")),
            StandardCharsets.UTF_8);
        assertTrue(json.contains("\"entity.gorilla.ambient\""));
        assertTrue(json.contains("\"entity.gorilla.hurt\""));
    }

    @Test
    public void modelUsesSourceAtlasDimensions() {
        ModelGorilla model = new ModelGorilla();
        assertEquals(128, model.texWidth);
        assertEquals(128, model.texHeight);
    }

    @Test
    public void haloAvoidsLegacyEquippedItemRotations() throws IOException {
        String renderer = new String(
            Files.readAllBytes(
                Paths.get("src/main/java/org/fentanylsolutions/mobrewind/client/render/RenderGorilla.java")),
            StandardCharsets.UTF_8);
        int haloStart = renderer.indexOf("private void renderHalo");
        int textureStart = renderer.indexOf("private static ResourceLocation texture", haloStart);
        String haloRendering = renderer.substring(haloStart, textureStart);
        assertTrue(haloRendering.contains("ItemRenderer.renderItemIn2D"));
        assertTrue(!haloRendering.contains("renderManager.itemRenderer.renderItem"));
        assertTrue(haloRendering.contains("GL11.glTranslatef(0, 0.25F, 0)"));
    }

    private static String sha256(Path path) throws IOException, NoSuchAlgorithmException {
        byte[] hash = MessageDigest.getInstance("SHA-256")
            .digest(Files.readAllBytes(path));
        StringBuilder result = new StringBuilder(hash.length * 2);
        for (byte value : hash) result.append(String.format("%02x", value & 0xFF));
        return result.toString();
    }
}
