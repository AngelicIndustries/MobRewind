package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import org.fentanylsolutions.mobrewind.client.model.ModelSeal;
import org.fentanylsolutions.mobrewind.common.item.SealRewards;
import org.junit.Test;

public class SealAssetParityTest {

    @Test
    public void nearWaypointThrottleConverges() {
        assertEquals(0, org.fentanylsolutions.mobrewind.common.entity.ai.SealMoveHelper.waterAlignment(180, 3, 3), 0);
        assertEquals(0, org.fentanylsolutions.mobrewind.common.entity.ai.SealMoveHelper.waterAlignment(0, 3, 0), 0);
        assertEquals(
            .25,
            org.fentanylsolutions.mobrewind.common.entity.ai.SealMoveHelper.waterAlignment(0, .5, .5),
            1E-6);
        assertEquals(1, org.fentanylsolutions.mobrewind.common.entity.ai.SealMoveHelper.waterAlignment(0, 8, 8), 0);
    }

    @Test
    public void tearsNamesAreDedicatedSafe() {
        assertTrue(org.fentanylsolutions.mobrewind.common.entity.EntitySeal.isTearsName("He Was a seal"));
        assertTrue(org.fentanylsolutions.mobrewind.common.entity.EntitySeal.isTearsName("§aHe §lWas a seal"));
        assertFalse(org.fentanylsolutions.mobrewind.common.entity.EntitySeal.isTearsName(null));
        assertFalse(org.fentanylsolutions.mobrewind.common.entity.EntitySeal.isTearsName("seal"));
    }

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/seal_brown_0.png", "8c6637e3fb065ae2ee170cad880ee1081ade6e2b3b74c489550acdc711c114ae" },
            { "textures/entity/seal_brown_1.png", "a912a294ed7b2bf166bc5e9fe7988c40a6f96f96b4fd740c4cd19c4905fe1e25" },
            { "textures/entity/seal_arctic_0.png", "43a59c0c4b64044611b461897d719b96e4e0dbe7cf30f6f871a28123a6768e45" },
            { "textures/entity/seal_arctic_1.png", "e15ec8dace4e0ed9f21efb12298ea5a0f8aea004f5330c3a7b2e61469ea55895" },
            { "textures/entity/seal_arctic_baby.png",
                "32b528e32ee414c97365dd358882e12a84b299e2fb1b2b1bc3ff64e973dc3fd4" },
            { "textures/entity/seal_crying.png", "bcd673f0c92eb181f66586964dbe8ecde8f05cefa614ed35260c809b87f4e0e4" },
            { "textures/items/fish_bones.png", "49dd6ae7204db207d0f127db4e913172915de3821a3d8fdc62292ebc1d6662c3" },
            { "textures/items/serrated_shark_tooth.png",
                "d5352d9a8cf788f74b23829b0f26f4f4518ba1f16238ec43fa5d3265e05f3434" },
            { "sounds/seal_idle_0.ogg", "30c7088ec303047aaf50ae79b33d195cc8acdd56cb890fd4b615c16690d9c072" },
            { "sounds/seal_idle_1.ogg", "8c221bff239cb42f018a4099774719e79fb91774b0b3ad0230d57984e2da80a7" },
            { "sounds/seal_idle_2.ogg", "5eec988d4d253408136a384a4b58eb886be1ffc3c890fd08a5ad16edd5908b1e" },
            { "sounds/seal_idle_3.ogg", "54027eb96bece649636dcc39bb6266244300575bcbbc2c1fa0fe76f929d84f61" },
            { "sounds/seal_hurt_0.ogg", "307c6e9dda39aa272d1c0164e7b06b257da8df8abd7af12749542a758551e819" },
            { "sounds/seal_hurt_1.ogg", "364ca16dbfada433fa35028a5af4da5cf3dc1ea6dc4ed29222cc9e6a684335f5" },
            { "sounds/seal_hurt_2.ogg", "69388921d9002a8396cbf4133a2dfbe27acf8eff78673a83f37965267e43a686" } };
        for (String[] asset : assets) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", asset[0])));
            StringBuilder actual = new StringBuilder();
            for (byte b : hash) actual.append(String.format("%02x", b & 255));
            assertEquals(asset[0], asset[1], actual.toString());
        }
    }

    @Test
    public void modelHierarchy() {
        ModelSeal model = new ModelSeal();
        assertEquals(128, model.texWidth);
        assertEquals(128, model.texHeight);
        int parts = 0;
        for (Object part : model.getAllParts()) parts++;
        assertEquals(10, parts);
        assertEquals(24, model.root.rotationPointY, 0);
        assertEquals(-3, model.body.rotationPointY, 0);
        assertEquals(9, model.tail.rotationPointZ, 0);
        assertEquals(-5, model.head.rotationPointZ, 0);
        assertEquals(7.5F, model.leftArm.rotationPointX, 0);
        assertEquals(-7.5F, model.rightArm.rotationPointX, 0);
    }

    @Test
    public void exactRewardWeightsAndBounds() {
        Map<String, Integer> actual = new HashMap<>();
        int tickets = 0;
        for (SealRewards.Entry e : SealRewards.entries()) {
            assertTrue(e.min > 0 && e.min <= e.max && e.max <= 64);
            for (int i = 0; i < e.weight; i++) {
                assertSame(e, SealRewards.at(tickets++));
            }
            actual.put(e.key, actual.getOrDefault(e.key, 0) + e.weight);
        }
        assertEquals(SealRewards.totalWeight(), tickets);
        assertEquals(Integer.valueOf(2), actual.get("minecraft:turtle_egg"));
        assertEquals(Integer.valueOf(60), actual.get("minecraft:kelp"));
        assertEquals(Integer.valueOf(2), actual.get("alexsmobs:music_disc_thime"));
        assertEquals(29, SealRewards.entries().length);
    }

    @Test
    public void allSelectionsStayInSourceRanges() {
        Random random = new Random(42);
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 100000; i++) {
            SealRewards.Selection selected = SealRewards.select(random);
            seen.add(selected.key);
            assertTrue(selected.count >= 1 && selected.count <= 32);
            assertTrue(selected.damageFraction == -1 || selected.damageFraction >= .1F && selected.damageFraction <= 1);
            assertNotEquals("minecraft:bamboo", selected.key);
            if (selected.key.equals("minecraft:kelp")) assertTrue(selected.count >= 2 && selected.count <= 4);
        }
        assertTrue(seen.contains("minecraft:leather_boots"));
        assertTrue(seen.contains("minecraft:fishing_rod"));
        assertTrue(seen.contains("alexsmobs:music_disc_thime"));
    }
}
