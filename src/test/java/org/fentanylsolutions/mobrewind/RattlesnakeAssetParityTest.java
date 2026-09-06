package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fentanylsolutions.mobrewind.client.model.ModelRattlesnake;
import org.junit.Test;

public class RattlesnakeAssetParityTest {

    @Test
    public void exactPinnedAssets() throws Exception {
        Map<String, String> expected = new LinkedHashMap<>();
        expected
            .put("textures/entity/rattlesnake.png", "a9449da827a52e6dc3cba683a57a61513faaf4dcf573887af76c3c4649af5c43");
        expected.put(
            "textures/items/rattlesnake_rattle.png",
            "936bee5fe18469b7a4564cc8320593c3a31002a7a16105e0011b465b4a584d03");
        expected.put(
            "textures/items/poison_bottle.png",
            "1c5567c93337ae4c38300ddd5f566a58853f7f985396f49bf791bb2de9be58d5");
        expected
            .put("sounds/rattlesnake_attack.ogg", "1f26c6285071abd56ffb30fc9c8f2bb36c0dd046873061c49652f470a2558992");
        expected
            .put("sounds/rattlesnake_hurt_0.ogg", "576172d27c71d7640e817e56bdb0112dd52137e3740da453ffb87709db119cb6");
        expected
            .put("sounds/rattlesnake_hurt_1.ogg", "e7a6cbfec2588af726f9575b90142835de67ca6d23197fa04b26c850e03bc0e7");
        expected.put("sounds/rattlesnake_loop.ogg", "cf568b0cfbc982213ba223867a899afa785b1dcc617f09987d0255047e05d10b");
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", entry.getKey())));
            StringBuilder actual = new StringBuilder();
            for (byte b : hash) actual.append(String.format("%02x", b & 255));
            assertEquals(entry.getKey(), entry.getValue(), actual.toString());
        }
    }

    @Test
    public void modelHierarchyAndAtlasMatchReference() {
        ModelRattlesnake model = new ModelRattlesnake();
        assertEquals(64, model.texWidth);
        assertEquals(64, model.texHeight);
        int count = 0;
        for (Object part : model.getAllParts()) count++;
        assertEquals(7, count);
        int roots = 0;
        for (Object part : model.parts()) roots++;
        assertEquals(1, roots);
    }
}
