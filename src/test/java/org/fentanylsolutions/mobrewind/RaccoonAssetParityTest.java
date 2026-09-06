package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.client.model.ModelRaccoon;
import org.junit.Test;

public class RaccoonAssetParityTest {

    @Test
    public void exactAssets() throws Exception {
        String[][] expected = {
            { "textures/entity/raccoon.png", "eb1a8ae4165ca810a5b78adf1758d6445b25d06fef2bb220305c673d14506fa3" },
            { "textures/entity/raccoon_bandana.png",
                "3f64bbc6a01ede6053289cbb4b2d0083824cba0decdeff2b2a1ba9874ee8e977" },
            { "textures/entity/raccoon_eyes.png", "f1ea81f299e9bc4f0af3b0afe9c6abad7c1b66ea6caa31ac64f21b86259259a4" },
            { "textures/entity/raccoon_rigby.png", "015957ba8307043057407214e1d2100ff8eaadcafa150e370ae52229e92c4a0e" },
            { "textures/items/raccoon_tail.png", "78483203f50fc3ad44eeb9601e9bb43cf0e95425f6ac8529bd07cd14756ba0fb" },
            { "textures/items/frontier_cap.png", "8d30e513d76ec94649f88ebd1951ca91f989dc13347e46180380c01700c24007" },
            { "textures/armor/frontier_cap.png", "ba984d64cf25345872345e2f3d20045622d3a7737c3967e7bb205a1e27e38e8f" },
            { "sounds/raccoon_hurt_0.ogg", "6a807d2395f361a8f4a1fb747eadc484fcd68662e2f4f7c6e948212663198689" },
            { "sounds/raccoon_hurt_1.ogg", "9eb822a5a7f4a969dac29626d9514d1aab3519d7b3782c41ac584571f68f87ca" },
            { "sounds/raccoon_idle_0.ogg", "779d3fb9dda5ae9923d6db4051746a6713ec0b3bc458c9a5440e24c0ff441239" },
            { "sounds/raccoon_idle_1.ogg", "d97ec5d08abf1ab484a0695a4209a38c0d744280bbfe7826bdad347c1b946701" },
            { "sounds/raccoon_idle_2.ogg", "77c06efa98cde5794a2859ab93af28010d6e4ac1393274b21618da402e5e5d2f" } };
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
        ModelRaccoon m = new ModelRaccoon();
        assertEquals(64, m.texWidth);
        assertEquals(64, m.texHeight);
        int parts = 0;
        for (Object ignored : m.getAllParts()) parts++;
        assertEquals(11, parts);
        assertEquals(24, m.root.rotationPointY, 0);
        assertEquals(-11, m.body.rotationPointY, 0);
        assertEquals(7.5F, m.tail.rotationPointZ, 0);
        assertEquals(-8.5F, m.head.rotationPointZ, 0);
    }
}
