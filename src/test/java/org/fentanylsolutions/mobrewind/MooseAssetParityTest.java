package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fentanylsolutions.mobrewind.client.model.ModelMoose;
import org.junit.Test;

public class MooseAssetParityTest {

    @Test
    public void exactAssets() throws Exception {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("textures/entity/moose.png", "266a67e619327a3a2a3a2bd5cb14a13afcde2efcee843285b8f738ac5ddb914f");
        expected.put(
            "textures/entity/moose_antlered.png",
            "f5c7969127cfa5d2f2aeb405269cd6be0df955cd9052ddf0078874690fb0a265");
        expected
            .put("textures/entity/moose_snowy.png", "b6a33e8f12817df2b6d68b2599d012317d2eb05c3850ea2e8c3e58f1fe7d86fe");
        expected.put(
            "textures/entity/moose_snowy_antlered.png",
            "0d12cd03378e1e0403e1b99b0e99bac0ec9cb57a13c0f5cac09c7859b48b9583");
        expected.put(
            "textures/items/cooked_moose_ribs.png",
            "04886024ea57853225cc39597a79071a61640db2ee891a120b8aa719d803c44a");
        expected
            .put("textures/items/moose_antler.png", "2aed452c82e8a4ea499d4be9eb9495b50a25196aaa1d649b94e61b2cc8d25a68");
        expected.put(
            "textures/items/moose_headgear.png",
            "e244bf1d16c199008edeca2482d4fcd43c993138de9f4196800dc39c7f4cb146");
        expected
            .put("textures/items/moose_ribs.png", "4575b639dc62b90426b160bb831f54c613cab9863b15a31efc80c3fe1e02420b");
        expected.put(
            "textures/armor/moose_headgear.png",
            "9d2de037ea23ae72974f4708712aac60a10e1900bf34f3637b7d45f241a16910");
        expected.put("sounds/moose_hurt_0.ogg", "712b7c1e9bc94e0854d5819e827f84301d6a12ba2f55d719f599a01b8d5e70c5");
        expected.put("sounds/moose_hurt_1.ogg", "f62fe4ea9af006968cad0a5453b404c2a88fce7af271a8195ee0d8aa0ddb8c9b");
        expected.put("sounds/moose_idle_0.ogg", "d87599f9e193f04b3db35f071d1ebbd78419d999fa667f541ebe82a91d01cc97");
        expected.put("sounds/moose_idle_1.ogg", "bda632a4811a07b114f39fff72b44d5698243feb30817573172f118f5e1f48a7");
        expected.put("sounds/moose_idle_2.ogg", "64169ec7adde635d8f18713007a93aac1d6187c720884e6b8c17314134c1ca04");
        expected.put("sounds/moose_jostle_0.ogg", "30ef5c8ab0ac73c9c61e875721db437223d354e44c561b95dade6b17ad60fe46");
        expected.put("sounds/moose_jostle_1.ogg", "5fbf26960d31988f556cc43a9f8a654967b7bc203c8368b80fde71f2c6c357c3");
        expected.put("sounds/moose_jostle_2.ogg", "930d6fad9443d6bb7fca1c6e5b93581dfdda83ee6a0291e5ec2b9b010fd0320d");
        for (Map.Entry<String, String> e : expected.entrySet()) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", e.getKey())));
            StringBuilder actual = new StringBuilder();
            for (byte b : hash) actual.append(String.format("%02x", b & 255));
            assertEquals(e.getKey(), e.getValue(), actual.toString());
        }
    }

    @Test
    public void modelHierarchy() {
        ModelMoose m = new ModelMoose();
        assertEquals(128, m.texWidth);
        assertEquals(128, m.texHeight);
        int n = 0;
        for (Object p : m.getAllParts()) n++;
        assertEquals(12, n);
    }
}
