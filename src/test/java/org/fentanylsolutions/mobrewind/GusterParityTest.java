package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.client.model.ModelGuster;
import org.fentanylsolutions.mobrewind.common.block.BlockGustmaker;
import org.fentanylsolutions.mobrewind.common.entity.EntityGuster;
import org.fentanylsolutions.mobrewind.common.item.ItemPocketSand;
import org.junit.Test;

public class GusterParityTest {

    @Test
    public void modelGeometry() {
        ModelGuster m = new ModelGuster();
        int parts = 0;
        for (Object p : m.getAllParts()) parts++;
        assertEquals(9, parts);
        assertEquals(128, m.texWidth);
        assertEquals(128, m.texHeight);
        assertEquals(24, m.root.rotationPointY, 0);
        assertEquals(-4, m.tornado.rotationPointY, 0);
        assertEquals(-18, m.eyes.rotationPointY, 0);
        assertEquals(-15, m.eyes.rotationPointZ, 0);
        assertEquals(4, m.eye_left.rotationPointX, 0);
        assertEquals(-4, m.eye_right.rotationPointX, 0);
        m.hideEyes();
        assertFalse(m.eyes.showModel);
        m.showEyes();
        assertTrue(m.eyes.showModel);
    }

    @Test
    public void sourceAnimationNotAccumulated() {
        ModelGuster m = new ModelGuster();
        for (int i = 0; i < 100; i++) m.animateGust(null, 0, 0, 20);
        assertEquals(Math.cos(20 * .3F) * 2, m.tornado.rotationPointX, .00001);
        assertEquals(Math.sin(20 * .3F) * 2, m.tornado.rotationPointZ, .00001);
        assertEquals(-20, m.tornado.rotateAngleY, .00001);
        assertEquals(14, m.tornado2.rotateAngleY, .00001);
    }

    @Test
    public void paletteItemAndFacing() {
        assertEquals(0xF3C389, EntityGuster.getColorForVariant(0));
        assertEquals(0xC66127, EntityGuster.getColorForVariant(1));
        assertEquals(0x4E3D33, EntityGuster.getColorForVariant(2));
        assertEquals(220, new ItemPocketSand().getMaxDamage());
        for (int face = 0; face < 6; face++) {
            assertEquals(face, BlockGustmaker.facing(BlockGustmaker.metadataForFacing(face)));
            assertEquals(face, BlockGustmaker.facing(BlockGustmaker.metadataForFacing(face) | 8));
        }
        assertEquals(2, BlockGustmaker.facing(0));
        assertEquals(2, BlockGustmaker.facing(7));
    }

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/guster.png", "514d44dd11c471316dced1ec9ef7c5350b94f39002e824b8f152a49506a20212" },
            { "textures/entity/guster_red.png", "314571a1a4d019496748b17e1d3953d77c40b9ba463f5a5f0617739ef1243343" },
            { "textures/entity/guster_soul.png", "d51b476f64ddca8b4cfd24985a921416603e755de4c2ff37a496aa8663f28004" },
            { "textures/entity/guster_silly.png", "42aaf777fd437d17b449ec97e9c8ad782da6c41543198f923f7fda75e2c34eb0" },
            { "textures/entity/guster_eye.png", "3bd6fd08afa6cda3b7ab9e0528149a213e5f5871655f9ab5408d422998e785d2" },
            { "textures/entity/guster_eye_soul.png",
                "82a5c252aca365b82993e8b7c3b3428afc27d8295d8c1cf3e863d4516df8d2cd" },
            { "textures/entity/sand_shot.png", "781bcf5f49b4312dff659cf721704126b8e79e676f554b49e60948bf5b14237c" },
            { "textures/items/guster_eye.png", "82342e241b676d177dd6044bc42f34a5c2285ba7286518e606a6647eb3cae02a" },
            { "textures/items/pocket_sand.png", "283a6b8ba6b8028b2e73387aabe25a91c9f2466adaef8a331564b58ff3485a1c" },
            { "textures/blocks/gustmaker_top.png", "4188352e9e5240e43b6bd52a96b8f00be3e500f5f969a9a261b84cd66e261494" },
            { "textures/blocks/gustmaker_side.png",
                "e9665d440f49b448cefedd370f745c5abd1d036804b6ccb106116109708b96ce" },
            { "textures/blocks/gustmaker_front_off.png",
                "904506ad35506c2d319b569015787a16797127b78120cdf23edc28823d96e8cf" },
            { "textures/blocks/gustmaker_front_on.png",
                "09e0a389c79cd57f72a1bbb771234f387328bb696928f687715f9ea428495869" },
            { "sounds/guster_idle_0.ogg", "9041faae5ec65bcc400c6745aa795a485ba64e1b585c858a02b0ba39ba56d3f5" },
            { "sounds/guster_idle_1.ogg", "65e3f2039fcf2806468f5b6d4730941305662a90129598bf36febf3128d5cf84" },
            { "sounds/guster_idle_2.ogg", "56be4389e3361a7da4803954c514cc49c9be320e3c2fa882e46c492b6084556e" },
            { "sounds/guster_idle_3.ogg", "6f2bac471de26b2c88bad0bdafaa7775b53365358b8634036da99791f40716f8" },
            { "sounds/guster_hurt_0.ogg", "b480f91b9564804836b7df4b2e1e56f89b75e82a9d65948a7808550a4c4989bc" },
            { "sounds/guster_hurt_1.ogg", "e02c76b7989237ae45eddcd58a9726c8f27f7033b81fabc038841a4a4eea3616" } };
        for (String[] a : assets) {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", a[0])));
            StringBuilder hash = new StringBuilder();
            for (byte b : digest) hash.append(String.format("%02x", b & 255));
            assertEquals(a[0], a[1], hash.toString());
        }
    }
}
