package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.client.model.ModelSoulVulture;
import org.fentanylsolutions.mobrewind.common.effect.PotionSoulsteal;
import org.fentanylsolutions.mobrewind.common.entity.ai.SoulVultureMoveHelper;
import org.junit.Test;

public class SoulVultureParityTest {

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/soul_vulture/soul_vulture.png",
                "e1cd1d053ce3a84384e5b96b52b88ca9a5c8cc9be223e9327ad83c2c42b7c586" },
            { "textures/entity/soul_vulture/soul_vulture_flames_0.png",
                "309e2ab6c978568263ee6ad2f5fde0bf0d914c3a1922fabea951cd7f9d4670c5" },
            { "textures/entity/soul_vulture/soul_vulture_flames_1.png",
                "3c1972fd457f4379b89c6d1697ace16ccd0b1885cf611006b2d9abd102cbb1e5" },
            { "textures/entity/soul_vulture/soul_vulture_flames_2.png",
                "7e934c491cc30542c67079426f785141be5df1edc8a950d52a11e15164777002" },
            { "textures/entity/soul_vulture/soul_vulture_glow.png",
                "16334d6b268c8057a43ec0215e8517a99d3678a6390e36ea7bdaff282e71f0ad" },
            { "textures/items/soul_heart.png", "c32ff81541e77e020fc8e639d76e50bedac789722a4f71e00e56c6221c69aae8" },
            { "textures/mob_effect/soulsteal.png", "858e21b3d391d49ab6e4a8de17671395e679bfbdedb3585d1db1ab76b6b6777a" },
            { "sounds/soul_vulture_hurt_0.ogg", "407f589e00b1793348d7cba7597691df3aa32b50ac32bd0fdaa39e48363d5a14" },
            { "sounds/soul_vulture_hurt_1.ogg", "ef794df7969f5177479eae085d8856f6543e824deec431c5f0131b3b4a2120ec" },
            { "sounds/soul_vulture_idle_0.ogg", "65a43e7e3bd1fbf174a32c520646cf8d5ff8c5dd233e2405b9f7350cb4e5798a" },
            { "sounds/soul_vulture_idle_1.ogg", "64fc9ca698cb5eb9c5bcfc7da5c162813901e08ab280a1793fe9d065ca347590" },
            { "sounds/soul_vulture_idle_2.ogg", "cd631099e84d2cdec9e33b4db654f8bc4ad4ccee14984c0400a4909af16448a7" } };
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
        ModelSoulVulture m = new ModelSoulVulture();
        assertEquals(128, m.texWidth);
        assertEquals(128, m.texHeight);
        int count = 0;
        for (Object p : m.getAllParts()) count++;
        assertEquals(11, count);
        assertEquals(-.3054F, m.body.rotateAngleX, 0);
        assertEquals(1.1345F, m.leftWing.rotateAngleX, 0);
        assertEquals(-1.3265F, m.leftWing.rotateAngleY, 0);
        assertEquals(.48F, m.neck.rotateAngleX, 0);
        assertEquals(-.1745F, m.head.rotateAngleX, 0);
    }

    @Test
    public void boundedIntent() {
        assertEquals(37, SoulVultureMoveHelper.intentYaw(37, 0, 0), 0);
        for (int deg = -720; deg <= 720; deg++) {
            float yaw = deg;
            for (int i = 0; i < 40; i++) {
                float next = SoulVultureMoveHelper.intentYaw(yaw, 1, 0);
                assertTrue(Math.abs(next - yaw) <= 10.001);
                yaw = next;
            }
            assertEquals(0, net.minecraft.util.MathHelper.wrapAngleTo180_float(yaw + 90), .001);
        }
    }

    @Test
    public void soulstealFormula() {
        assertEquals(.5F, PotionSoulsteal.chance(0), 0);
        assertEquals(.75F, PotionSoulsteal.chance(1), 0);
        assertEquals(1, PotionSoulsteal.chance(2), 0);
        assertEquals(1, PotionSoulsteal.chance(255), 0);
        assertEquals(2, PotionSoulsteal.healing(4, 0), 0);
        assertEquals(4, PotionSoulsteal.healing(4, 1), 0);
        assertEquals(4, PotionSoulsteal.healing(100, 0), 0);
        assertEquals(6, PotionSoulsteal.healing(100, 1), 0);
        assertEquals(0, PotionSoulsteal.healing(0, 1), 0);
    }
}
