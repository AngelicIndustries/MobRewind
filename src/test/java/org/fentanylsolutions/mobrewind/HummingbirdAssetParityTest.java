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

import org.junit.Test;

public class HummingbirdAssetParityTest {

    @Test
    public void exactUpstreamBinaryAssetsArePresent() throws IOException, NoSuchAlgorithmException {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(
            "textures/entity/hummingbird_0.png",
            "b4da43db858eb65925501d9257e90df0b2ebd3722d0f4143013875dfeac800e4");
        expected.put(
            "textures/entity/hummingbird_1.png",
            "4b4422dcc0f75b3cf3987281865ef27538006f795b1a3bb5595b8a67873f9c2d");
        expected.put(
            "textures/entity/hummingbird_2.png",
            "436bdf485f30807130ab5c5a28fdadda8736bb63d1462539c6d00b6e3e210e27");
        expected.put(
            "textures/blocks/bird_feeder_empty.png",
            "6806502499e63d04e77a0730a76d50a656792dc74791f9e63bbcbff1396106d8");
        expected.put(
            "textures/blocks/bird_feeder_filled.png",
            "91184399a53d6180cfc6841f6e8bc25b1e99356a578cd034c9a10a1305e90071");
        expected.put(
            "textures/blocks/bird_feeder_sugar.png",
            "5d1cfb1977a2b5a6a81bfaf35ac8ce8ac65fa8fbcc80c431df2e46b803b542e6");
        expected.put(
            "textures/blocks/bird_feeder_water.png",
            "f33f200305f33df543204117a12fa33cbab925e5f07909bd7d10c4548f3d136c");
        expected
            .put("sounds/hummingbird_hurt_0.ogg", "ced26175ba3f8af681762566eeac85a5472ec2ba2dbb9c816815cbe349a2df51");
        expected
            .put("sounds/hummingbird_hurt_1.ogg", "79b33b0a7de64902fc9157f51389cd2620b4ebaf2cc7fa3fc82829117e5330db");
        expected
            .put("sounds/hummingbird_idle_0.ogg", "314d8e396cefbc9f4e66590e46c8d5a92388a2e957894d0afd4670b3579c0f5f");
        expected
            .put("sounds/hummingbird_idle_1.ogg", "b28f3b58c0d76679d8a38057fdc214cdf529b3b0a9d447ab254ddd1f372c14fd");
        expected
            .put("sounds/hummingbird_idle_2.ogg", "6ccb76e6430097e1099adf776ba13c3b31d4ac7a5d61d6b9ec4d01fe6153690f");
        expected
            .put("sounds/hummingbird_loop_0.ogg", "6410ea808ab972826b7c2402205432ba9a0ab83c3676eaf48394b8703d765dae");
        for (Map.Entry<String, String> asset : expected.entrySet()) {
            Path path = Paths.get("src/main/resources/assets/mobrewind")
                .resolve(asset.getKey());
            assertEquals(asset.getKey(), asset.getValue(), sha256(path));
        }
    }

    @Test
    public void allThreeSoundEventsAreRegistered() throws IOException {
        String json = new String(
            Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/sounds.json")),
            StandardCharsets.UTF_8);
        assertTrue(json.contains("\"entity.hummingbird.ambient\""));
        assertTrue(json.contains("\"entity.hummingbird.hurt\""));
        assertTrue(json.contains("\"entity.hummingbird.loop\""));
    }

    private static String sha256(Path path) throws IOException, NoSuchAlgorithmException {
        byte[] hash = MessageDigest.getInstance("SHA-256")
            .digest(Files.readAllBytes(path));
        StringBuilder result = new StringBuilder(hash.length * 2);
        for (byte value : hash) result.append(String.format("%02x", value & 0xFF));
        return result.toString();
    }
}
