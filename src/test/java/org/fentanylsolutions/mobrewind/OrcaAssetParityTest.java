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

import org.fentanylsolutions.mobrewind.client.model.ModelOrca;
import org.junit.Test;

public class OrcaAssetParityTest {

    @Test
    public void exactUpstreamBinaryAssetsArePresent() throws IOException, NoSuchAlgorithmException {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("textures/entity/orca_ne.png", "bf740c1241351747f0b477f79e72ad38f2a3cc306620f9d650220de450085833");
        expected.put("textures/entity/orca_nw.png", "3266b04230c613fc17f990943a719348f2232593f21011a63180cf0a55a0cc09");
        expected.put("textures/entity/orca_se.png", "911a4632bed28a757a5b15866955fc87262bb83313789aeadce460c5533a1510");
        expected.put("textures/entity/orca_sw.png", "5d77d09e2280f5e4d6dea849eed645d003a8ac4ee9e240180cc7b8a2049fea32");
        expected.put("sounds/orca_die_0.ogg", "e5bd0b8e4b10c058902be715b253907d4e4f99bf7ca7d11bc0692872877aa53c");
        expected.put("sounds/orca_die_1.ogg", "1a39838754b68afd3f75c94e6701a9ba69c78074c3e5e3d9a32a14f3f3f9e13d");
        expected.put("sounds/orca_hurt_0.ogg", "e9fe3c252f690aa1cf74c75a808787ad6d5f92f90973b7b7e5a54b1448b4bbc3");
        expected.put("sounds/orca_hurt_1.ogg", "ce439df4513f70ba773253beb01a6639467225e74756af2e1dc605a0955a9df9");
        expected.put("sounds/orca_idle_0.ogg", "f4ef96433c339bceaa90da919fe07ec945ce7aa58af8250358e93aa42ec81cd8");
        expected.put("sounds/orca_idle_1.ogg", "70c29a2564f5acc89a6161c5ca399712d8817da7aabd89537c3060bdbc67e293");
        expected.put("sounds/orca_idle_2.ogg", "4e7d23538736711aa8b8c2aa34c4d9868586604ca40389c6c8e2a86d40a83d58");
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
        assertTrue(json.contains("\"entity.orca.ambient\""));
        assertTrue(json.contains("\"entity.orca.hurt\""));
        assertTrue(json.contains("\"entity.orca.death\""));
    }

    @Test
    public void modelUsesCitadelTextureAtlasDimensions() {
        ModelOrca model = new ModelOrca();
        assertEquals(256, model.texWidth);
        assertEquals(256, model.texHeight);
    }

    private static String sha256(Path path) throws IOException, NoSuchAlgorithmException {
        byte[] hash = MessageDigest.getInstance("SHA-256")
            .digest(Files.readAllBytes(path));
        StringBuilder result = new StringBuilder(hash.length * 2);
        for (byte value : hash) result.append(String.format("%02x", value & 0xFF));
        return result.toString();
    }
}
