package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.client.model.ModelMimicube;
import org.junit.Test;

public class MimicubeAssetParityTest {

    @Test
    public void exactAssets() throws Exception {
        String[][] expected = {
            { "textures/entity/mimicube.png", "1da54a3e54c16975fbe26d2329ab6cc12cd6f3bbd0cb507e1ffab7ba2e1996cf" },
            { "textures/entity/mimicube_outer.png",
                "c7557d6daa753972c6a38dd26ee691ee29de93dfef9d247814f08f75b329cc40" },
            { "textures/items/mimicream.png", "abadad560e39e43694ef78384788b75a07b6c2f182616bb3c79eb4d5873365ba" },
            { "sounds/mimicube_hurt_0.ogg", "e6db98c6fa6846a4c55de2fa7dc4adf52d60d90d49c2e8a74f08d9942e2be748" },
            { "sounds/mimicube_hurt_1.ogg", "65f27c96ec4322d39d4699fefc9ab6ca8d79bd7ed6de013739914e21f71406c8" },
            { "sounds/mimicube_jump_0.ogg", "570b8d2ee6febe3aa4a2795513b8568a09395daf4d7128194ab6d73dd8ffad75" },
            { "sounds/mimicube_jump_1.ogg", "d9376ededdabaafb876d28cd285607854b3fb7d68432fd764a896326e1be5800" },
            { "sounds/mimicube_jump_2.ogg", "cbc400f1e96e01fa6c3703e5f00ffedeb841b3d7e4f1aee5a565d32bcab5e7c1" } };
        for (String[] entry : expected) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", entry[0])));
            StringBuilder actual = new StringBuilder();
            for (byte b : hash) actual.append(String.format("%02x", b & 255));
            assertEquals(entry[0], entry[1], actual.toString());
        }
    }

    @Test
    public void modelHierarchy() {
        ModelMimicube m = new ModelMimicube();
        assertEquals(64, m.texWidth);
        assertEquals(64, m.texHeight);
        int parts = 0;
        for (Object ignored : m.getAllParts()) parts++;
        assertEquals(6, parts);
        assertEquals(24, m.root.rotationPointY, 0);
        assertEquals(-7, m.innerbody.rotationPointY, 0);
        assertEquals(.3054F, m.eye_left.rotateAngleZ, 0);
        assertEquals(-.3927F, m.eye_right.rotateAngleZ, 0);
    }
}
