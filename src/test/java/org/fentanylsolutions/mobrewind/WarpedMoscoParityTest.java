package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.client.BloodSprayerStackSync;
import org.fentanylsolutions.mobrewind.client.model.HemolymphBlasterGeometry;
import org.fentanylsolutions.mobrewind.client.model.ModelWarpedMosco;
import org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle;
import org.fentanylsolutions.mobrewind.common.entity.EntityWarpedMosco;
import org.fentanylsolutions.mobrewind.common.item.ItemHemolymphBlaster;
import org.junit.Test;

public class WarpedMoscoParityTest {

    @Test
    public void modelGeometry() {
        ModelWarpedMosco model = new ModelWarpedMosco();
        int parts = 0;
        for (Object p : model.getAllParts()) parts++;
        assertEquals(31, parts);
        assertEquals(128, model.texWidth);
        assertEquals(128, model.texHeight);
        assertEquals(25, EntityWarpedMosco.ANIMATION_PUNCH_L.getDuration());
        assertEquals(35, EntityWarpedMosco.ANIMATION_SLAM.getDuration());
        assertEquals(60, EntityWarpedMosco.ANIMATION_SUCK.getDuration());
    }

    @Test
    public void blasterGeometry() {
        assertEquals(42, HemolymphBlasterGeometry.FULL.faces.size());
        assertEquals(42, HemolymphBlasterGeometry.EMPTY.faces.size());
        boolean rotated = false;
        for (HemolymphBlasterGeometry.Face face : HemolymphBlasterGeometry.FULL.faces) {
            double norm = 0;
            for (float n : face.normal) norm += n * n;
            assertEquals(1, norm, 1E-5);
            for (float p : face.positions) assertTrue(Float.isFinite(p));
            if (Math.abs(face.normal[0]) > .6 && Math.abs(face.normal[2]) > .6) rotated = true;
        }
        assertTrue("45 degree bow elements actually rotate normals", rotated);
    }

    @Test
    public void observedRangedAndArmor() {
        assertTrue(EntityWarpedMosco.ranged(24, 100));
        assertFalse(EntityWarpedMosco.ranged(25, 100));
        assertFalse(EntityWarpedMosco.ranged(40, 100));
        assertEquals(7.6, EntityAlligatorSnappingTurtle.armoredDamage(10, 10, 2), 1E-5);
    }

    @Test
    public void itemLifecycleSync() {
        ItemHemolymphBlaster item = new ItemHemolymphBlaster();
        ItemStack a = new ItemStack(item), b = new ItemStack(item);
        assertEquals(150, item.getMaxDamage());
        assertEquals(72000, item.getMaxItemUseDuration(a));
        b.setItemDamage(149);
        assertFalse(ItemHemolymphBlaster.isUsable(b));
        assertSame(a, BloodSprayerStackSync.reconcile(a, b));
        assertEquals(149, a.getItemDamage());
        b.stackSize = 2;
        assertSame(b, BloodSprayerStackSync.reconcile(a, b));
    }

    @Test
    public void pinnedAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/warped_mosco.png", "cbc4186fd9df0d013d45cbec4e4ec5e0f7975569fe3a9a0c6860e8a481844218" },
            { "textures/entity/warped_mosco_glow.png",
                "b519ab24709be3d1b30104d6c99908c26d40a81e182330b7b0b8f6a043e416ff" },
            { "textures/entity/hemolymph.png", "7c3562d6bc1b4dc4e239b77141f0cf237c37735c208551d89ccdf9e4df1e1872" },
            { "textures/items/hemolymph_sac.png", "6f21e311dbd3e86107ddf5e96b208c66e53420086923ec1b12bb49e6b045264d" },
            { "textures/items/hemolymph_blaster.png",
                "a409dc534ec2d48f3f1707633dc222648adae3254a358f6cfe0714125007ff47" },
            { "textures/items/hemolymph_blaster_empty.png",
                "f0e5bcd2e293d2b8f5e4b383069575e696152f339f62904314f6907246ff1181" },
            { "textures/items/warped_muscle.png", "d4a4e566c9812028bc9d39b3c06d5988c74d7b76dd938a5b20d33f688d4c7614" },
            { "textures/items/warped_mixture.png", "6ce8b13d6c54e8c8af356d72edb5fbdab6647f74222b212932b2b365f44995bc" },
            { "sounds/warped_mosco_idle_0.ogg", "7308c74fdac1816a05d184f4295e2ab1ca7644dbb6ab9fdb5d762c558f17784e" },
            { "sounds/warped_mosco_idle_1.ogg", "e03cd7b9359e79a9f5b02bd0b758c3c4a648bfe58e2156c01899564548518652" },
            { "sounds/warped_mosco_idle_2.ogg", "9f6db8bb505d2e00cbc6c8446204a4ce4cdfb6544e72883d9838ae345681186c" },
            { "sounds/warped_mosco_hurt_0.ogg", "1ebec3fffd1af42e0946a62159002ed4f9e9c521dd7517bbfeead8de7fd756b9" },
            { "sounds/warped_mosco_hurt_1.ogg", "10f664f51509a453ee21461c1cdb15f2ffd93dffa76c13ae49d68cf673d6a89f" },
            { "sounds/warped_mosco_hurt_2.ogg", "2b30a82daf37f977a86d1054553d43f07bc3a214d8677dbdfe011282ae427076" } };
        for (String[] asset : assets) {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/" + asset[0])));
            StringBuilder hex = new StringBuilder();
            for (byte value : digest) hex.append(String.format("%02x", value & 255));
            assertEquals(asset[0], asset[1], hex.toString());
        }
    }
}
