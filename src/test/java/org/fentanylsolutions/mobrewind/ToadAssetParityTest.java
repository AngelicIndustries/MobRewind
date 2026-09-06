package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fentanylsolutions.mobrewind.client.model.ModelWarpedToad;
import org.junit.Test;

public class ToadAssetParityTest {

    @Test
    public void exactAssets() throws Exception {
        Map<String, String> expected = new LinkedHashMap<>();
        expected
            .put("textures/entity/warped_toad.png", "8b1a2d9d56380bcbcc32bbee63f89c2ecb6a8ecbc0887003b9bb4bebd763e607");
        expected.put(
            "textures/entity/warped_toad_blink.png",
            "d83337c948aafd4981137ee3865e77853661483572eb5418de99fbbccc24abc4");
        expected.put(
            "textures/entity/warped_toad_glow.png",
            "943129f19819f5f5e65096eacbac2417f0798c421d6c5a0e01fc787d0eb6a871");
        expected.put(
            "textures/entity/warped_toad_glow_blink.png",
            "103fb3926adff26372e4e8787b2149b76b82d133fb88cce797e495d47727525a");
        expected.put(
            "textures/entity/warped_toad_pepe.png",
            "05e8b275c66e883d776fa62db44c7c82b260fafd3aac5b826bf9276ecd63476f");
        expected.put(
            "textures/entity/warped_toad_pepe_blink.png",
            "c458ee74e9688c978eed7ee82ed1efecc76f5ce68f2f33d6481b64d78e996cf8");
        expected
            .put("sounds/warped_toad_hurt_0.ogg", "d2789acd01b735475e7db5522a2fa3cc909a186bfc55871421ef1d93b8dd0930");
        expected
            .put("sounds/warped_toad_hurt_1.ogg", "79d8dd54a8a2d658e8965d5c27ebb3ef18217b9c0315b37bb4a52deb77bef149");
        expected
            .put("sounds/warped_toad_hurt_2.ogg", "9946bd277235a487c74f6167d1fba50d2d1be20790ad00584fc6e5f5340cb16a");
        expected
            .put("sounds/warped_toad_idle_0.ogg", "3b8fe43db5af7b5726a164b326801de1fb75779a9584e39e5ce37974b0c8019d");
        expected
            .put("sounds/warped_toad_idle_1.ogg", "7c6d38c717eaedb688be543315fe0b1c76ce5c48a2d3fc20e22c3ba4ee04020c");
        expected
            .put("sounds/warped_toad_idle_2.ogg", "edcbe3a50d67a695f0c48ad8eab62629092b1a0167dd90a82906e12dad09a4a9");
        for (Map.Entry<String, String> e : expected.entrySet()) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", e.getKey())));
            StringBuilder actual = new StringBuilder();
            for (byte b : hash) actual.append(String.format("%02x", b & 255));
            assertEquals(e.getKey(), e.getValue(), actual.toString());
        }
    }

    @Test
    public void exactModel() {
        ModelWarpedToad m = new ModelWarpedToad();
        assertEquals(128, m.texWidth);
        assertEquals(128, m.texHeight);
        int parts = 0;
        for (Object p : m.getAllParts()) parts++;
        assertEquals(17, parts);
    }
}
