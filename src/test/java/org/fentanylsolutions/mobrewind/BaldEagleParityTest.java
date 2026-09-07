package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.api.baldeagle.BaldEagleRegistry;
import org.fentanylsolutions.mobrewind.client.model.FalconryGloveGeometry;
import org.fentanylsolutions.mobrewind.client.model.ModelBaldEagle;
import org.junit.Test;

public final class BaldEagleParityTest {

    @Test
    public void sourceMesh() {
        ModelBaldEagle m = new ModelBaldEagle();
        int count = 0;
        for (Object p : m.getAllParts()) count++;
        assertEquals(20, count);
        assertEquals(64, m.texWidth);
        assertEquals(32, m.texHeight);
    }

    @Test
    public void gloveFaceUvs() {
        assertEquals(6, FalconryGloveGeometry.HAND.faces.size());
        assertArrayEquals(new float[] { 2.5F, 2.5F, 4.5F, 4.5F }, FalconryGloveGeometry.HAND.faces.get(0).uv, 0);
        assertArrayEquals(new float[] { 4.5F, 2.5F, 2.5F, 0 }, FalconryGloveGeometry.HAND.faces.get(4).uv, 0);
    }

    @Test
    public void exactProviders() {
        assertFalse(BaldEagleRegistry.habitat(null));
        assertFalse(BaldEagleRegistry.prey(null));
        assertFalse(BaldEagleRegistry.fish(null));
        assertFalse(BaldEagleRegistry.food(null));
        assertFalse(BaldEagleRegistry.tameable(null));
    }

    @Test
    public void sourceAssets() throws Exception {
        String[][] entries = {
            { "textures/entity/bald_eagle.png", "896856d336dd7aeb910df8b1773ca4d6494012f6dc56a716de4f035fedb27402" },
            { "textures/entity/bald_eagle_hood.png",
                "a29453625624850c88f7e0efd4865baf81b2a7e2f6cb06ad8a28aa5ac18982e7" },
            { "textures/items/falconry_glove.png", "9e1f89c678472e7787f5e385cf91e2ab1c3857e461f527b866cdcb201c87108c" },
            { "textures/items/falconry_glove_model.png",
                "0c27ad615b62a0d7ff931700f9e5acef4dfa8aea8478c0b2b4be42431b4c860d" },
            { "textures/items/falconry_hood.png", "3d87d68a4f013d597ce829deffbf01c5a2243a07348ee4557f4f7bf29adde98b" },
            { "textures/falconry_radius.png", "a448d391eb67edfd40007644828a54fb3badabd98fd1b56b7e272a31c64dcdbc" },
            { "sounds/bald_eagle_hurt_0.ogg", "bcff8aaf6341051b879977523fa1f5113d6fa75174651fe196248e604c7da064" },
            { "sounds/bald_eagle_hurt_1.ogg", "8a5dd918ad1e4443eb993a9318e3de6992412930c69d463569067220db73b756" },
            { "sounds/bald_eagle_idle_0.ogg", "9b6cdfbea699e9db098637a904cb2ced79e38466c8c8a6a88a2e9ce6081cf91d" },
            { "sounds/bald_eagle_idle_1.ogg", "e89e8b637c75babc4010484450b9e5f0ea5ba0765b8b67903e7792537278f018" },
            { "sounds/bald_eagle_idle_2.ogg", "77ad53a596b77ded9b83c68b562b53ac06597bbaedb5b1138f2dddaba1709e9b" } };
        assertEquals(11, entries.length);
        for (String[] e : entries) {
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/" + e[0]))))
                hash.append(String.format("%02x", b & 255));
            assertEquals(e[0], e[1], hash.toString());
        }
    }
}
