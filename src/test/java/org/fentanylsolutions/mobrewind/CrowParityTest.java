package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.mobrewind.client.model.ModelCrow;
import org.fentanylsolutions.mobrewind.common.entity.ai.CrowMoveHelper;
import org.fentanylsolutions.mobrewind.common.entity.ai.CrowTransactions;
import org.junit.Test;

public class CrowParityTest {

    @Test
    public void altitudeApproachIsBounded() {
        for (double start : new double[] { 14, 184, 220 }) for (double target : new double[] { 14, 180, 200 }) {
            double y = start, v = 0, min = y, max = y;
            for (int tick = 0; tick < 1400; tick++) {
                double a = CrowMoveHelper.verticalAcceleration(target - y, v, 1);
                assertTrue(Math.abs(a) <= .035001);
                v += a;
                y += v;
                v *= .98;
                assertTrue(Math.abs(v) <= .450001);
                min = Math.min(min, y);
                max = Math.max(max, y);
            }
            assertEquals(target, y, .001);
            assertTrue(min >= Math.min(start, target) - .5);
            assertTrue(max <= Math.max(start, target) + .5);
        }
    }

    @Test
    public void itemFrameSides() {
        assertArrayEquals(
            new int[] { 3, 4, 2, 5 },
            new int[] { CrowTransactions.frameSide(0), CrowTransactions.frameSide(1), CrowTransactions.frameSide(2),
                CrowTransactions.frameSide(3) });
    }

    @Test
    public void frameFilterRetainsLegacyVariantIdentity() {
        Item dye = new Item().setHasSubtypes(true);
        ItemStack a = new ItemStack(dye, 1, 3), b = new ItemStack(dye, 4, 3);
        assertTrue(CrowTransactions.filter(a, b));
        assertFalse(CrowTransactions.filter(a, new ItemStack(dye, 1, 4)));
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Custom", "value");
        b.setTagCompound(tag);
        assertTrue(CrowTransactions.filter(a, b));
        assertFalse(ItemStack.areItemStackTagsEqual(a, b));
        assertFalse(CrowTransactions.filter(null, b));
        assertFalse(CrowTransactions.filter(a, null));
    }

    @Test
    public void sourceModel() {
        ModelCrow m = new ModelCrow();
        assertEquals(32, m.texWidth);
        assertEquals(32, m.texHeight);
        int parts = 0;
        for (Object p : m.getAllParts()) parts++;
        assertEquals(9, parts);
    }

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/crow.png", "ffe9e3a6eb2d17505fbdb9e418544abadb9edaf06763ce8d196fa00d7539c07b" },
            { "sounds/crow_hurt_0.ogg", "50a6c9af14889fbd3a2f2cc815c8c51c4839a0b4e704b707f80822eb207bd66e" },
            { "sounds/crow_hurt_1.ogg", "8f615ea869936264f622d7a2f74b5e3adec6affa1739a63a57b946a195807640" },
            { "sounds/crow_idle_0.ogg", "a8f45c2d838bde499b609c0db946dfe9e71afb1e59d04b3e68f32db47b939194" },
            { "sounds/crow_idle_1.ogg", "ddcec3a2ad5c8e311cf8180b4c1d3a74e444cc07ba8a3055652e8148f819ddb0" },
            { "sounds/crow_idle_2.ogg", "05f24cee672374f77fffe7868ef64655850e144798726095f1eb1fa8c148666f" },
            { "sounds/crow_idle_3.ogg", "7fba828e0a9a6bdb9d97e4ebd2e00febc8490f82af7b03b44cf119cc1f49869e" } };
        for (String[] asset : assets) {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", asset[0])));
            StringBuilder h = new StringBuilder();
            for (byte b : bytes) h.append(String.format("%02x", b & 255));
            assertEquals(asset[0], asset[1], h.toString());
        }
    }
}
