package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.HashSet;

import org.fentanylsolutions.mobrewind.client.model.ModelElephant;
import org.fentanylsolutions.mobrewind.common.entity.ai.ElephantMoveHelper;
import org.fentanylsolutions.mobrewind.common.event.ElephantInteractionHandler;
import org.junit.Test;

public class ElephantParityTest {

    @Test
    public void traderWeightsAndRolls() {
        int[] counts = new int[14];
        assertEquals(86, org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot.totalWeight());
        for (int i = 0; i < 86; i++) counts[org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot.index(i)]++;
        assertArrayEquals(new int[] { 1, 5, 5, 3, 5, 5, 11, 3, 4, 2, 5, 14, 20, 3 }, counts);
        java.util.Random r = new java.util.Random(19);
        int emerald = 0, dictionary = 0, missing = 0;
        for (int n = 0; n < 4096; n++) {
            java.util.List<org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot.Selection> loot = org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot
                .select(r);
            assertTrue(loot.size() >= 2 && loot.size() <= 15);
            for (org.fentanylsolutions.mobrewind.common.item.ElephantTraderLoot.Selection s : loot) {
                assertTrue(s.count >= 1 && s.count <= 2);
                if (s.key.equals("minecraft:emerald")) emerald++;
                if (s.key.equals("alexsmobs:animal_dictionary")) dictionary++;
                if (s.key.contains("emu_") || s.key.contains("tarantula_hawk")) missing++;
            }
        }
        assertTrue(emerald > 900 && emerald < 1150);
        assertTrue(dictionary > 900 && dictionary < 1150);
        assertTrue(missing > 3000); // Missing providers keep their original eleven of eighty-six tickets.
    }

    @Test
    public void exactAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/elephant/elephant.png",
                "d1b51c70182b39e1cd83cba8f653d852962716db0c5e9d1215467e72ec858acc" },
            { "textures/entity/elephant/elephant_chest.png",
                "a0d711e77550ffc98bcf1050ce04820a43a09ef8f767dc94c166719335acf138" },
            { "textures/entity/elephant/elephant_tusks.png",
                "a3f93b03e192eeed8bab79863c3b5970dbf604be6d0aff7f261a1ce4bac9df7c" },
            { "textures/entity/elephant/decor/black.png",
                "38bac8276ee3cb1dd61bea8c1f0bdafc35b4a62e31046311b287c0609ee54cd4" },
            { "textures/entity/elephant/decor/blue.png",
                "7fe656f1ee86e6b799e92b3610235ac5e922fc9d96a549f6f00b4fec0654749d" },
            { "textures/entity/elephant/decor/brown.png",
                "e80d3dfa2a3ab7a9de14f7a67ec59c3cf68032fbd53e61065de14ce6b607ac99" },
            { "textures/entity/elephant/decor/cyan.png",
                "ed9b0be720fdcc9a90cda8ec5401ffbabba584431fd38fdc25dbbfeaa80bb40e" },
            { "textures/entity/elephant/decor/gray.png",
                "cacadb4e29779d1a5065efca2bb8cf1f2594047e88c81bafc95c5ecc739470db" },
            { "textures/entity/elephant/decor/green.png",
                "06f4cfbee81721712cb01d8b654f11072686a4466ca6d88ef733e1f73df3a057" },
            { "textures/entity/elephant/decor/light_blue.png",
                "90f58aa8bbb78f306954ddfe1b3a2e4c851769c183f967da55e9c4dab68d093a" },
            { "textures/entity/elephant/decor/light_gray.png",
                "0b2634512d27a5f1efec95805b1b7af07197e9896392ec7efa26e6b8cfa1e180" },
            { "textures/entity/elephant/decor/lime.png",
                "b9b1c3ab4b5dcb8f2891ae87cefa9ac73b97fb075737475d3d630fbc3f333cee" },
            { "textures/entity/elephant/decor/magenta.png",
                "7c0c822ff395d629dd52e8d73c7914e0a089d545d8b803626f1d3205b91f56d1" },
            { "textures/entity/elephant/decor/orange.png",
                "cf8ddcd6456e92dcbfefc17ca83bddb5d1f38ad7625f0143b5015feb2a286f9b" },
            { "textures/entity/elephant/decor/pink.png",
                "f481ad82f8fa2c9daaf22969018f41b75f9d405ea47c967660d4c4765d464b83" },
            { "textures/entity/elephant/decor/purple.png",
                "32bf91f47f3c58ccfcd2721ce1fe6a2d649b588a7d18190d5149c21985427c7a" },
            { "textures/entity/elephant/decor/red.png",
                "6cc9a45ad997d7c679dd226c04d576fe27f24fbf0ab2ee1d73e60ee486c7e65a" },
            { "textures/entity/elephant/decor/trader.png",
                "81f1881d1c75ba6899f98b2572cb444538aa1717f20fe38ad1d33468bf4c9ee6" },
            { "textures/entity/elephant/decor/white.png",
                "8788390957e9302ed38cd6e43cb13c63240e9bb3a191196bdb50d3fc1d96f3d0" },
            { "textures/entity/elephant/decor/yellow.png",
                "89f2e9ac513500c4c28e46979fddc68b5374886498c97daf774885fdb34f0035" },
            { "textures/items/acacia_blossom.png", "af7fc94e8a717d0564a6dea51d237b2b1286c0797e527971fad14a33858b8c42" },
            { "sounds/elephant_die_0.ogg", "39eff2abb3315201713b81c2921719b18a6fff1fbb713eef758d0d4f61a0b4f4" },
            { "sounds/elephant_die_1.ogg", "3089c6f954773717a6656b5f8dd33aa23c479d303ad1c1bdba4afcbe63c505df" },
            { "sounds/elephant_hurt_0.ogg", "309aa70514999abff9a6774d3911e8fa119fd5dcfd344ef55bbb28037cc54347" },
            { "sounds/elephant_hurt_1.ogg", "2974eff73c114dfb00231ba97dd840689429e28bf12f2afb544fef018b7c0412" },
            { "sounds/elephant_hurt_2.ogg", "a41bb290faac937dcb2e14a54dbc1ec36c6a932764ca59ac0102d3294bd098d1" },
            { "sounds/elephant_idle_0.ogg", "b750dd5c4f8000a8ff1d4ee2a8084051b961610826e9e08ee60e40dd43e88d8d" },
            { "sounds/elephant_idle_1.ogg", "0500a0f2fca281ca781936344b717c934992126caca66f6095811216903b99da" },
            { "sounds/elephant_idle_2.ogg", "e393e941afc9e40c0832b64cdcaae202ff50368331eb75084797b5e2cefdeb9b" },
            { "sounds/elephant_idle_4.ogg", "e6d03f0771b6c898e5c5d4d5ce7773b6d427bc6cd1047d1e644875e814d126b4" },
            { "sounds/elephant_trumpet_0.ogg", "a47db256680cebe0e1f7655c7badad75039944b12296253f12c2c22a98c8975c" },
            { "sounds/elephant_trumpet_1.ogg", "792fe264702d6d5eadd6934146cbeedefb23f0fe3fab5bfb7e16332625f01789" },
            { "sounds/elephant_trumpet_2.ogg", "65e28c375c39881e03c6f19815477f991bc27c64dbcc1e6c5bfa823047f40657" },
            { "sounds/elephant_walk_0.ogg", "11b1390d3dcdd81cd90e1dd6f506e92b2cbad31277823d0d8fefaa723157b03f" },
            { "sounds/elephant_walk_1.ogg", "7759e08c1f5e40939a951008aa875af7b3cabfd85f254aa2862aaa85e1cbaf1e" },
            { "sounds/elephant_walk_2.ogg", "7cee9b6cdfc4c42004a439e4f9c427fd89080f5ff3dac28bfa3fce140d5a0da4" },
            { "sounds/elephant_walk_3.ogg", "4bcb44426a15eccdb66c17a6962ec3a8d9856e41754fb4c078bcd018fc7b0de2" } };
        for (String[] a : assets) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", a[0])));
            StringBuilder out = new StringBuilder();
            for (byte b : hash) out.append(String.format("%02x", b & 255));
            assertEquals(a[0], a[1], out.toString());
        }
    }

    @Test
    public void modelHierarchy() {
        ModelElephant m = new ModelElephant(0);
        assertEquals(256, m.texWidth);
        assertEquals(256, m.texHeight);
        HashSet<Object> parts = new HashSet<>();
        int count = 0;
        for (Object p : m.getAllParts()) {
            parts.add(p);
            count++;
        }
        assertEquals(19, count);
        assertEquals(count, parts.size());
        assertEquals(-41, m.body.rotationPointY, 0);
        assertEquals(20, m.trunk2.rotationPointY, 0);
        assertEquals(-.2618F, m.left_megatusk.rotateAngleX, 0);
        m.prepareAge(true);
        assertEquals(-10, m.head.rotationPointY, 0);
        m.restoreAge();
        m.prepareAge(false);
        assertEquals(-2, m.head.rotationPointY, 0);
        assertEquals(19, new HashSet<Object>() {

            {
                for (Object p : new ModelElephant(.5F).getAllParts()) add(p);
            }
        }.size());
    }

    @Test
    public void fortuneRarity() {
        assertEquals(130, ElephantInteractionHandler.blossomRarity(130, 0));
        assertEquals(117, ElephantInteractionHandler.blossomRarity(130, 1));
        assertEquals(91, ElephantInteractionHandler.blossomRarity(130, 3));
        assertEquals(0, ElephantInteractionHandler.blossomRarity(130, 10));
        assertEquals(130, ElephantInteractionHandler.blossomRarity(130, -5));
    }

    @Test
    public void boundedIntent() {
        assertEquals(12, ElephantMoveHelper.intentYaw(0, -1, 0), 0);
        assertEquals(-12, ElephantMoveHelper.intentYaw(0, 1, 0), 0);
        assertEquals(51, ElephantMoveHelper.intentYaw(51, 0, 0), 0);
        float yaw = 0;
        for (int i = 0; i < 30; i++) {
            float next = ElephantMoveHelper.intentYaw(yaw, 1, 0);
            assertTrue(Math.abs(next - yaw) <= 12);
            yaw = next;
        }
        assertEquals(-90, yaw, 1E-5);
    }
}
