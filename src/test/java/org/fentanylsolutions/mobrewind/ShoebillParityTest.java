package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.client.model.ModelShoebill;
import org.fentanylsolutions.mobrewind.common.entity.ShoebillFishingLoot;
import org.fentanylsolutions.mobrewind.common.entity.ai.ShoebillMoveHelper;
import org.junit.Test;

public class ShoebillParityTest {

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/shoebill.png", "b1a078769629d73cabdb933804e39e3c6f1fa0b2fc00a36d3d7135147dd513c5" },
            { "sounds/shoebill_hurt_0.ogg", "dd4dc2074a714b7d699c54f7cc89bb00fad63a2eeb6bd29c21cb1bf98f1aad8e" },
            { "sounds/shoebill_hurt_1.ogg", "729f9ec96d4f310779d984b8db1db9d389a92ebaae7b0f454dbbef8ebd97e90a" },
            { "sounds/shoebill_hurt_2.ogg", "30f93e698cd59fcb3eafb3ec65306ad2d5e30cc7a525ae0554682b0a74873e7a" } };
        for (String[] asset : assets) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", asset[0])));
            StringBuilder s = new StringBuilder();
            for (byte b : hash) s.append(String.format("%02x", b & 255));
            assertEquals(asset[0], asset[1], s.toString());
        }
    }

    @Test
    public void modelHierarchy() {
        ModelShoebill m = new ModelShoebill();
        assertEquals(128, m.texWidth);
        assertEquals(128, m.texHeight);
        int count = 0;
        for (Object part : m.getAllParts()) count++;
        assertEquals(18, count);
        assertEquals(-17, m.body.rotationPointY, 0);
        assertEquals(-.9599F, m.body.rotateAngleX, 0);
        assertEquals(.9599F, m.leftLeg.rotateAngleX, 0);
        assertEquals(-.6109F, m.headPivot.rotateAngleX, 0);
        assertEquals(.3927F, m.beak.rotateAngleX, 0);
        assertEquals(-.1745F, m.jaw_r1.rotateAngleX, 0);
    }

    @Test
    public void exactLootWeights() {
        int[] fish = new int[4], junk = new int[12];
        for (int t = 0; t < 100; t++) fish[ShoebillFishingLoot.index(t, true)]++;
        for (int t = 0; t < 100; t++) junk[ShoebillFishingLoot.index(t, false)]++;
        assertArrayEquals(new int[] { 60, 25, 2, 13 }, fish);
        assertArrayEquals(new int[] { 17, 10, 10, 10, 10, 5, 2, 10, 5, 1, 10, 10 }, junk);
        assertEquals(10, ShoebillFishingLoot.junkWeight(0));
        assertEquals(0, ShoebillFishingLoot.junkWeight(10));
        assertEquals(85, ShoebillFishingLoot.fishWeight(0));
        assertEquals(84, ShoebillFishingLoot.fishWeight(1));
        assertEquals(80, ShoebillFishingLoot.fishWeight(10));
    }

    @Test
    public void intentFacing() {
        assertEquals(10, ShoebillMoveHelper.intentYaw(0, -1, 0), 0);
        assertEquals(-10, ShoebillMoveHelper.intentYaw(0, 1, 0), 0);
        assertEquals(37, ShoebillMoveHelper.intentYaw(37, 0, 0), 0);
        float yaw = 0;
        for (int i = 0; i < 30; i++) {
            float next = ShoebillMoveHelper.intentYaw(yaw, 1, 0);
            assertTrue(Math.abs(next - yaw) <= 10);
            yaw = next;
        }
        assertEquals(-90, yaw, 1E-4);
    }
}
