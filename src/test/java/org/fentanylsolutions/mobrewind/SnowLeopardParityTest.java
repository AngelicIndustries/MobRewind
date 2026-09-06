package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.client.model.ModelSnowLeopard;
import org.fentanylsolutions.mobrewind.common.entity.ai.SnowLeopardMoveHelper;
import org.junit.Test;

public class SnowLeopardParityTest {

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/snow_leopard.png", "5b63d37ace5ef4f53ca807e27fe022e9dfa41dd0b979c682d26f7fae4a4b08e8" },
            { "textures/entity/snow_leopard_sleeping.png",
                "577e3df1e485e5a1f984d5c1dcf4854cb57e4a1963a25e86496c3e8a222d8b99" },
            { "sounds/snow_leopard_hurt_0.ogg", "c047f68e8060014f79a6ed29bdc3172f63224e052490fce75c0d0df3349c16f5" },
            { "sounds/snow_leopard_hurt_1.ogg", "8081eb253d84d34379f68ad8f7c9d93c48dfe5af926fd90c09e6640a3a069d7d" },
            { "sounds/snow_leopard_hurt_2.ogg", "80a3f244f805814b6d5bfd28bc67250637b36aab53910277d115a359af227b69" },
            { "sounds/snow_leopard_idle_0.ogg", "a0ccd6cdf9bb3fbbcbd01ef891d55fa1084a4c856351d53258819ed94c87e808" },
            { "sounds/snow_leopard_idle_1.ogg", "ab6cd520026a0f57e0d048a49b756cb510c3fb8751a5b6e9ac52da0a2f261727" },
            { "sounds/snow_leopard_idle_2.ogg", "68657fe7fb6e1413f2245408320b18b9ddb8b8bacdb0d45cd7fe3dde1504fb61" } };
        assertEquals(8, assets.length);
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
        ModelSnowLeopard m = new ModelSnowLeopard();
        assertEquals(64, m.texWidth);
        assertEquals(64, m.texHeight);
        int count = 0;
        for (Object part : m.getAllParts()) count++;
        assertEquals(13, count);
    }

    @Test
    public void boundedIntent() {
        assertEquals(37, SnowLeopardMoveHelper.intentYaw(37, 0, 0), 0);
        for (int deg = -720; deg <= 720; deg++) {
            float yaw = deg;
            for (int i = 0; i < 40; i++) {
                float next = SnowLeopardMoveHelper.intentYaw(yaw, 1, 0);
                assertTrue(Math.abs(next - yaw) <= 12.001);
                yaw = next;
            }
            assertEquals(0, net.minecraft.util.MathHelper.wrapAngleTo180_float(yaw + 90), .001);
        }
    }
}
