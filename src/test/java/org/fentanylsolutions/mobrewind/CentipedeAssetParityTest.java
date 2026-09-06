package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fentanylsolutions.mobrewind.client.model.ModelCaveCentipede;
import org.junit.Test;

public class CentipedeAssetParityTest {

    @Test
    public void pinnedAssets() throws Exception {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(
            "textures/entity/cave_centipede.png",
            "7dd5e39f588d5831906cb40cb2c55f51c4136f2d1740d2afad207322d519e0b7");
        expected.put(
            "textures/entity/cave_centipede_eyes.png",
            "2fdc700d6bd693be048ec6e98fba8a27f85ff293607738e659679d87e632bca6");
        expected.put(
            "textures/items/centipede_leg.png",
            "2286299f4f4811891ccdb98fcabc20588119673f716cb79d7232e7b83937a806");
        expected.put(
            "textures/items/centipede_leggings.png",
            "5aa8face2a03885d5451628019cfb6504fa372e94e1ed4f79e81d85b64aa6e4e");
        expected.put(
            "textures/armor/centipede_leggings.png",
            "87f8ee27eb16f0e4328a58b1111b9f17deac0750ccd985fa93a802fd5262e735");
        expected.put(
            "textures/mob_effect/poison_resistance.png",
            "162304b0a18b7eaf862dce9fbab401a8f26cd7425e7e188ab19c5438aa28418f");
        expected
            .put("sounds/centipede_attack_0.ogg", "569a1a7c6591ad4927bb066a45214aff47f2369addf7251fc6737f0ea02b77ad");
        expected
            .put("sounds/centipede_attack_1.ogg", "9bd852db1a49ca2cf4ed2c67b5919d29238bac68b37713947c83a3b04b72eea1");
        expected.put("sounds/centipede_hurt_0.ogg", "bd4cc1bf87d44a71f2dbc8ad178d666ec3424ddc2420d4d0c0573fce7592f19e");
        expected.put("sounds/centipede_hurt_1.ogg", "82bfcd60bffe1a3253c66d569689c594b6990c3e298c284749939e3bdc48e10d");
        expected.put("sounds/centipede_hurt_2.ogg", "40920fd7a4f6f2781a533491e2e582a09da6aa2a30246aa91e5b342c386bc409");
        expected.put("sounds/centipede_walk_0.ogg", "72ebef0e42fa1affb9be067dcff52cb1b234fe01fcbbce17ec9f801c7598a8a3");
        expected.put("sounds/centipede_walk_1.ogg", "cf8b48c84d56b33eecfb70ffeb513ffe910bb3f437842aec49e3b867b027f9fa");
        expected.put("sounds/centipede_walk_2.ogg", "09ed49d6821c4afc82dc04ecd35ce1c0c4a8a780f46d9a5885682cf1bdcdf597");
        expected.put("sounds/centipede_walk_3.ogg", "3efe2fd2aebdfbfc7e0f204daeb8f4fc21c1e02c055c4592dfb16656870709d0");
        expected.put("sounds/centipede_walk_4.ogg", "50a3ab90e039134a3a3d3777e3a90299e85d14eaed443ad4af497a75af5744fc");
        for (Map.Entry<String, String> e : expected.entrySet()) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", e.getKey())));
            StringBuilder actual = new StringBuilder();
            for (byte b : hash) actual.append(String.format("%02x", b & 255));
            assertEquals(e.getKey(), e.getValue(), actual.toString());
        }
    }

    @Test
    public void exactModelHierarchy() {
        int[] counts = { 8, 10, 14 };
        for (int type = 0; type < 3; type++) {
            ModelCaveCentipede model = new ModelCaveCentipede(type);
            assertEquals(128, model.texWidth);
            assertEquals(128, model.texHeight);
            int count = 0;
            for (Object part : model.getAllParts()) count++;
            assertEquals(counts[type], count);
        }
    }
}
