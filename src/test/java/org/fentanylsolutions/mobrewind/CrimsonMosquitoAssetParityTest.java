package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fentanylsolutions.mobrewind.client.model.ModelCrimsonMosquito;
import org.junit.Test;

public class CrimsonMosquitoAssetParityTest {

    @Test
    public void exactUpstreamBinaryAssetsArePresent() throws IOException, NoSuchAlgorithmException {
        Map<String, String> expected = new LinkedHashMap<>();
        expected
            .put("models/item/blood_sprayer.json", "3b56e41448d92879286e9ac0ec45a102fe880b6dcc10049b38ba82574e9d3c8f");
        expected.put(
            "models/item/blood_sprayer_empty.json",
            "443994a2c6648a5b0fb7f248fd9aef5e2e3c47025e34ec5181f236e6d1a669ba");
        expected.put(
            "textures/entity/crimson_mosquito.png",
            "a8323886d7f15d8602f6b5c5ee0e8b9beeb2dda8bc7e8f44c7bc639dd549ac53");
        expected.put(
            "textures/entity/crimson_mosquito_blood.png",
            "475741954c5d7a14a267c258750c7b31f5edb16f9ee12d7b9e5142eaa673bd4c");
        expected.put(
            "textures/entity/crimson_mosquito_blood_blue.png",
            "610f50a8d897cee776575c5a623a014c8aba99816e8cc407adc8736bd95a0d28");
        expected.put(
            "textures/entity/crimson_mosquito_blue.png",
            "6859778259bd6fb7ce5c33a7ab19590249313710754b126b9e29ffb33c544da5");
        expected.put(
            "textures/entity/crimson_mosquito_fly.png",
            "0c91a4af7c1013ea97a639dce5392a599462ce74c7d1263418f37ab33d10aa17");
        expected.put(
            "textures/entity/crimson_mosquito_fly_blue.png",
            "1df96ee5f646d22b8d554ea95ddfe3eb6e800d74e49868cf43fe6aa63721c425");
        expected.put(
            "textures/entity/mosquito_spit.png",
            "463a69948135a9dd2909b373e07800a8c5ad7cdc34093100fc92dfed3e7d8f94");
        expected
            .put("textures/items/blood_sac.png", "041920980f5eac17e3337d9227914abe78e1982b9d852ba74789a390d2ffee3e");
        expected.put(
            "textures/items/blood_sprayer.png",
            "02bba2120cd1fb07a2d3f3e64664663c1c87c8f1667239b0821e22492c42ad50");
        expected.put(
            "textures/items/blood_sprayer_empty.png",
            "72e7cd5147fa21ce266678445113a86ed46d7fc955f2a1bb358619f341d260cb");
        expected.put(
            "textures/items/mosquito_larva.png",
            "84af39eaf0cd2148f13daa77d841e74b0438ca7bfba316844cba92551d711fe8");
        expected.put(
            "textures/items/mosquito_proboscis.png",
            "b0273d593170fd1ef6a0d742a26c8540015a78acd88ab04b2ac5b2d232b93880");
        expected.put("sounds/mosquito_loop.ogg", "04b52509e37cc8dd41c413f839a3d4dac3fa30e7f660dc7463218550ad7b4142");
        expected.put("sounds/mosquito_hurt_0.ogg", "3ef49b354be3a9fd8906e09b496821319b55644a975eea6b32680f916adc47b0");
        expected.put("sounds/mosquito_hurt_1.ogg", "5088da98c109d325d354e714a739e81d6008f33e86b4dc382b997147a2d3f0af");
        expected.put("sounds/mosquito_die_0.ogg", "9fe90ff311323988a9b9f5f863f26165b22a961ccbb21cf78f255055ed7d080e");
        expected.put("sounds/mosquito_die_1.ogg", "4c52a6b517752551909a799dbb9e7257823df6cf3999a5f141cc90cc44c46758");
        for (Map.Entry<String, String> asset : expected.entrySet()) {
            Path path = Paths.get("src/main/resources/assets/mobrewind")
                .resolve(asset.getKey());
            assertEquals(asset.getKey(), asset.getValue(), sha256(path));
        }
    }

    @Test
    public void soundEventsAndModelAtlasAreRegistered() throws IOException {
        String json = new String(
            Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/sounds.json")),
            StandardCharsets.UTF_8);
        assertTrue(json.contains("\"entity.crimson_mosquito.loop\""));
        assertTrue(json.contains("\"entity.crimson_mosquito.hurt\""));
        assertTrue(json.contains("\"entity.crimson_mosquito.death\""));
        ModelCrimsonMosquito model = new ModelCrimsonMosquito();
        assertEquals(128, model.texWidth);
        assertEquals(128, model.texHeight);
    }

    private static String sha256(Path path) throws IOException, NoSuchAlgorithmException {
        byte[] hash = MessageDigest.getInstance("SHA-256")
            .digest(Files.readAllBytes(path));
        StringBuilder result = new StringBuilder(hash.length * 2);
        for (byte value : hash) result.append(String.format("%02x", value & 0xFF));
        return result.toString();
    }
}
