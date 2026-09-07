package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.client.model.ModelSpectre;
import org.fentanylsolutions.mobrewind.client.render.RenderSpectre;
import org.fentanylsolutions.mobrewind.common.entity.EntitySpectre;
import org.fentanylsolutions.mobrewind.common.entity.ai.SpectreMoveHelper;
import org.junit.Test;

public class SpectreParityTest {

    @Test
    public void altitudeBrakesBeforeOvershoot() {
        for (double target : new double[] { 14, 74, 198 }) {
            double y = 194, v = 0, min = y, max = y;
            for (int i = 0; i < 600; i++) {
                double a = SpectreMoveHelper.verticalAcceleration(v, target - y, 1);
                assertTrue(Math.abs(a) <= .050001);
                v += a;
                y += v;
                v *= .98;
                assertTrue(Math.abs(v) <= .650001);
                min = Math.min(min, y);
                max = Math.max(max, y);
            }
            assertEquals(target, y, .001);
            assertTrue(min >= Math.min(194, target) - .5);
            assertTrue(max <= Math.max(194, target) + .5);
        }
    }

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/spectre.png", "9a7b8de575265ff6034604160d0e1ecd7750a3d428886586363fc99dfa663251" },
            { "textures/entity/spectre_bone.png", "37cf6bb682e608d1587c5a62916ab73b85cebeca041c0d9fa9b4eb7ab0d47559" },
            { "textures/entity/spectre_glow.png", "718a505e5cbecc57be2e188032d97cf5dd954d8d6dbba934737989f794f8c319" },
            { "textures/entity/spectre_lead.png", "6b82263d65ce39f18ee30500c4a8159b7b50c6422e9999e1e0ec47b10913f08a" },
            { "sounds/spectre_hurt_0.ogg", "11fe94b49beabed8e9024f32c62b228d7bb51b62d29da08776c10d23d85789a2" },
            { "sounds/spectre_hurt_1.ogg", "64faa984d4da5da9e3d1369592261d666207320a24920ac2e8daf09761dbafa1" },
            { "sounds/spectre_hurt_2.ogg", "46481739ff26977d9d47eb42dd88beb0ee11c44196337646e7e7d0914188b523" },
            { "sounds/spectre_idle_0.ogg", "d5807e0ed433c2d7d9d5122c5982adb47126a94795e0930fd981d52b656603e8" },
            { "sounds/spectre_idle_1.ogg", "387b50d5dd6a67cfadc6356a760ce488221769cf025ca3d8a1f08741b448221e" },
            { "sounds/spectre_idle_2.ogg", "2153e7360234a4ae29987cb6136f8546ca69dca9682dac5d72486f0c0757fd48" },
            { "sounds/spectre_idle_3.ogg", "221f7b281344dfd420908dde3454bb74071eedb1e56f2f456c38216dc203dc7d" },
            { "sounds/spectre_idle_4.ogg", "80e62042e085a1bd2409472cb3c913d94c6745d84d5f3402e995fce735ee7365" } };
        assertEquals(12, assets.length);
        for (String[] a : assets) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", a[0])));
            StringBuilder s = new StringBuilder();
            for (byte b : hash) s.append(String.format("%02x", b & 255));
            assertEquals(a[0], a[1], s.toString());
        }
    }

    @Test
    public void sourceModel() {
        ModelSpectre m = new ModelSpectre();
        assertEquals(256, m.texWidth);
        assertEquals(256, m.texHeight);
        int n = 0;
        for (Object p : m.getAllParts()) n++;
        assertEquals(8, n);
    }

    @Test
    public void boundedIntent() {
        assertEquals(37, SpectreMoveHelper.intentYaw(37, 0, 0), 0);
        for (int deg = -720; deg <= 720; deg++) {
            float yaw = deg;
            for (int i = 0; i < 40; i++) {
                float next = SpectreMoveHelper.intentYaw(yaw, 1, 0);
                assertTrue(Math.abs(next - yaw) <= 10.001);
                yaw = next;
            }
            assertEquals(0, net.minecraft.util.MathHelper.wrapAngleTo180_float(yaw + 90), .001);
        }
    }

    @Test
    public void membranePulse() {
        for (int t = 0; t < 10000; t++) {
            float a = RenderSpectre.membraneAlpha(t * .1F);
            assertTrue(a >= .54999F && a <= .75001F);
        }
        assertEquals(.65F, RenderSpectre.membraneAlpha(0), 0);
    }

    @Test
    public void signedSquarePull() {
        assertEquals(.4, EntitySpectre.pullAxis(1), 0);
        assertEquals(-.4, EntitySpectre.pullAxis(-1), 0);
        assertEquals(.1, EntitySpectre.pullAxis(.5), 0);
        assertEquals(-.1, EntitySpectre.pullAxis(-.5), 0);
        assertEquals(0, EntitySpectre.pullAxis(0), 0);
    }
}
