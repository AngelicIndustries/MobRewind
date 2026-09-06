package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fentanylsolutions.mobrewind.client.model.ModelAncientDart;
import org.fentanylsolutions.mobrewind.client.model.ModelCapuchinMonkey;
import org.junit.Test;

public class CapuchinAssetParityTest {

    @Test
    public void pinnedAssets() throws Exception {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(
            "textures/entity/capuchin_monkey_0.png",
            "8a1615901e6870b0bbe002e400f53b8c726fc28748d297a50bb874e6fab80266");
        expected.put(
            "textures/entity/capuchin_monkey_1.png",
            "acd0d62c2aa4ac5efb3aa8cb7fdb7f6d453628e4a76281e2f66904457d350e83");
        expected.put(
            "textures/entity/capuchin_monkey_2.png",
            "91ec14f71f6ada2c12ed3c09cc9af71d0614b0977a2fccde8052e7e2555ba996");
        expected.put(
            "textures/entity/capuchin_monkey_3.png",
            "3c5f4fc76eb66d10be31d78b466d77129f2e1f2f8c471fab419575ff1cdd73bc");
        expected.put(
            "textures/entity/ancient_dart.png",
            "3f854b3ca82a5c3f670683b4a092a52e24009464d3ef3bb25f858295b901d88a");
        expected
            .put("textures/items/ancient_dart.png", "d702dfb9582f77ccf04b026abc146a0586a5428f4909bcc9141850e7450a4878");
        expected
            .put("textures/items/banana_peel.png", "cb143fe18ef60a570d3085bb502c2d89841d83aba173e99ab37c6f58887f21a2");
        expected
            .put("textures/blocks/banana_peel.png", "8626e34be380f6bfdde20c24fede92e8268ba821e715194f90b5ec7ae5e7933d");
        expected.put(
            "textures/blocks/banana_peel_top.png",
            "a99b37a3cd2c72edf02ec523e8d577a2f772cfc670d3af9d86ed73cda9a21272");
        expected.put(
            "textures/blocks/banana_peel_bottom.png",
            "57570b2d5f3ec93ab18acba07c98d1596008d2a87099253f1ca70f873c4f0d25");
        expected.put(
            "sounds/capuchin_monkey_idle_0.ogg",
            "62ce38c6b58bbcb502a8427e4d7da6a89c9b262a5ce2d17c2391fb65a8786200");
        expected.put(
            "sounds/capuchin_monkey_idle_1.ogg",
            "148f30c5531e55ce3b3d93aa1aa8da2b7bb846220667fe93ee06f598d33fa32b");
        expected.put(
            "sounds/capuchin_monkey_idle_2.ogg",
            "fa16b410942c223d2fff487a711ed6245f1f44bc23da844c006a5116447b88a3");
        expected.put(
            "sounds/capuchin_monkey_idle_3.ogg",
            "79983d3b8a6698b5ce4395ddeb3ba9d19ca922ce61976d14826e6104aed76dd8");
        expected.put(
            "sounds/capuchin_monkey_idle_4.ogg",
            "da80c108b049a56f2cab9e18fdc1d5cb088a9992462d08e545067d0367dc6b79");
        expected.put(
            "sounds/capuchin_monkey_hurt_0.ogg",
            "e2615bbfd14eddf295f7e2be1b5d788f3fb4301517d19794e9862de326f14e9e");
        expected.put(
            "sounds/capuchin_monkey_hurt_1.ogg",
            "e10a35ee8355a3004d38213849fd9bccfb498cf9f6479b9daa0d27bcc3d93959");
        expected.put(
            "sounds/capuchin_monkey_hurt_2.ogg",
            "d82652f62dabc0d4b142e663d9735e413cc792a2c3a800c0699a66dfe9194f78");
        expected.put(
            "sounds/capuchin_monkey_hurt_3.ogg",
            "48e494926cf15bec21447b2a440bf3f25292e9cfd0d65b457178d0fb55201898");
        expected
            .put("models/block/banana_peel.json", "f88ecaff438d9dc944428d64210951199df3526f1f24ffa6c02fba607bc049fd");
        for (Map.Entry<String, String> e : expected.entrySet()) {
            byte[] bytes = Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", e.getKey()));
            // The pinned JSON lacks a trailing newline; source formatting adds one without changing its bytes
            // otherwise.
            if (e.getKey()
                .endsWith(".json") && bytes[bytes.length - 1] == '\n')
                bytes = java.util.Arrays.copyOf(bytes, bytes.length - 1);
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(bytes);
            StringBuilder actual = new StringBuilder();
            for (byte b : hash) actual.append(String.format("%02x", b & 255));
            assertEquals(e.getKey(), e.getValue(), actual.toString());
        }
    }

    @Test
    public void monkeyModel() {
        ModelCapuchinMonkey model = new ModelCapuchinMonkey();
        assertEquals(64, model.texWidth);
        assertEquals(64, model.texHeight);
        int parts = 0;
        for (Object p : model.getAllParts()) parts++;
        assertEquals(12, parts);
    }

    @Test
    public void dartModel() {
        ModelAncientDart model = new ModelAncientDart();
        assertEquals(32, model.texWidth);
        assertEquals(32, model.texHeight);
        int parts = 0;
        for (Object p : model.getAllParts()) parts++;
        assertEquals(5, parts);
    }
}
