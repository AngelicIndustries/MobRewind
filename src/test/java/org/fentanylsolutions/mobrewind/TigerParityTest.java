package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.api.tiger.TigerRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelTiger;
import org.fentanylsolutions.mobrewind.common.entity.ai.TigerGoals;
import org.junit.Test;

public final class TigerParityTest {

    @Test
    public void sourceMesh() {
        ModelTiger m = new ModelTiger();
        int count = 0;
        for (Object p : m.getAllParts()) count++;
        assertEquals(12, count);
        assertEquals(64, m.texWidth);
        assertEquals(64, m.texHeight);
    }

    @Test
    public void genetics() {
        assertEquals(.8, TigerRegistry.whiteChance(true, true), 0);
        assertEquals(.4, TigerRegistry.whiteChance(true, false), 0);
        assertEquals(.4, TigerRegistry.whiteChance(false, true), 0);
        assertEquals(.1, TigerRegistry.whiteChance(false, false), 0);
    }

    @Test
    public void providerBoundaries() {
        assertFalse(TigerRegistry.habitat(null));
        assertFalse(TigerRegistry.meat(null));
        assertFalse(TigerRegistry.breeding(null));
        assertFalse(TigerRegistry.prey(null));
    }

    @Test
    public void boundedHeading() {
        for (int yaw = -720; yaw <= 720; yaw++) for (int x = -5; x <= 5; x++)
            for (int z = -5; z <= 5; z++) assertTrue(Math.abs(TigerGoals.Move.heading(yaw, x, z) - yaw) <= 15.001);
        assertEquals(35, TigerGoals.Move.heading(35, 0, 0), 0);
    }

    @Test
    public void sourceAssets() throws Exception {
        String[][] entries = {
            { "textures/entity/tiger/tiger.png", "89016dd466dea25447d8543d3ad51e8017ea040eba388b7b86f9bec5abf266a2" },
            { "textures/entity/tiger/tiger_angry.png",
                "6faa7d5c2e1021546c05a658aab6a2115738155bee2fe5003f6bd8a30a0f0cf1" },
            { "textures/entity/tiger/tiger_angry_eyes.png",
                "ef6f9ee4be0702338f042b91b8d3af89bf28864fbe6aa5ed7d4b8214bbc6e7ef" },
            { "textures/entity/tiger/tiger_eyes.png",
                "96c0b78e4accc8a0e1dc66446ca17a99541b3e567684aa433623093dd525732f" },
            { "textures/entity/tiger/tiger_sleeping.png",
                "79a7b4f5ceda6dbac8cc5f338b6f622245c95dd98b76ec029692dbfd3d484e35" },
            { "textures/entity/tiger/tiger_white.png",
                "e662204970e8be93ce031f48367b1e3678c945b394167a40ad2901bcc8928b85" },
            { "textures/entity/tiger/tiger_white_angry.png",
                "232bc51b4873fa33288246b5edc537c12d43b255f46e510012f60d261dc55372" },
            { "textures/entity/tiger/tiger_white_eyes.png",
                "325e407dc1343bf09faaba011b469048ceef428e89dd5f7af2776d13cbdab835" },
            { "textures/entity/tiger/tiger_white_sleeping.png",
                "ba76b7acc949c80c6d9197ab65129a9574fa7a0340fbaa23b4a8135fb2807ad5" },
            { "sounds/tiger_angry_0.ogg", "58e6a8f00e451fdf0adbf3f90c81616cccca2596a5179eeb2a4e47b2e7c40494" },
            { "sounds/tiger_angry_1.ogg", "0b3e33f00d0fb8e5538d09e4609cb34f7c7a89190958ad839895715bfc595404" },
            { "sounds/tiger_angry_2.ogg", "3861dddbb19f2734248cd8dc38816d1e9cc357850ae4bbd706ab98d7e329997a" },
            { "sounds/tiger_hurt_0.ogg", "94c1c1c60ab3cd0b22fe511ce4ff147836a74f739699e3c844cacdc44dad3dc9" },
            { "sounds/tiger_hurt_1.ogg", "117eb7bc0ac8e5fc6b8feae691961b73973add5db144168a6fd452c82e567876" },
            { "sounds/tiger_hurt_2.ogg", "73fdd631a6bbdd6f86c007eb58643f994c422c511adaa7fbdffd2a395c0ba591" },
            { "sounds/tiger_idle_0.ogg", "6c1ff3a50de6fbd8184070a8a6aa13e4fbbbc09baf4ebe22fec08baa97aa8bae" },
            { "sounds/tiger_idle_1.ogg", "51ed7e4dd9f57aac6d93258c453d10496cd7213439ccbbc2834ab37d22f12122" },
            { "sounds/tiger_idle_2.ogg", "9a7f50ed1f455a31165beb8847495ef02a597a797dec5af441f8d0f7a6699248" },
            { "sounds/tiger_idle_3.ogg", "92f1d4c31723ca01babd81a180ae7beb4b685c85bcba102d7089367c871db21a" },
            { "textures/mob_effect/tigers_blessing.png",
                "8c165ee1815dc41dc88406e4f157a00c6fe896219b78929631ff80f21a996ff5" },
            { "textures/mob_effect/fear.png", "38d08c5addacc48411daf3d94580c2d5db1a8919ea203af18e51b8fa8bb0dfcd" },
            { "textures/items/tiger_shocked.png",
                "b5899fa6c591cb70e1d2d439caa854ac4900d0223a024caa8116190f2051d643" } };
        assertEquals(22, entries.length);
        for (String[] e : entries) {
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/" + e[0]))))
                hash.append(String.format("%02x", b & 255));
            assertEquals(e[0], e[1], hash.toString());
        }
    }
}
