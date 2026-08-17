package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fentanylsolutions.mobrewind.client.model.ModelSunbird;
import org.fentanylsolutions.mobrewind.client.particle.SunbirdFeatherFX;
import org.junit.Test;

public class SunbirdAssetParityTest {

    @Test
    public void exactUpstreamBinaryAssetsArePresent() throws IOException, NoSuchAlgorithmException {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("textures/entity/sunbird.png", "07c1c74563bee432517b2572b94870d2d5342b84888b124554da7b123445e859");
        expected.put(
            "textures/entity/sunbird_glow.png",
            "9551156f0b8f43676db2efac4b133e85bc5c767467502fd36b8b25ca7b0aad72");
        expected.put(
            "textures/entity/sunbird_shine.png",
            "5470c93026155b42c5c91b52750cdbd85d0c8fdfb6df00f3390493bc87bc7d30");
        expected.put(
            "textures/items/sunbird_feather_0.png",
            "a217f5802a56e25fb5732fd76245d895b341e16a21e0f549492926d238573ff8");
        expected.put(
            "textures/items/sunbird_feather_1.png",
            "7f4066e80100a4d5cad83bd53262255687fd061c61ea5e015628c5d0c8caab5a");
        expected.put(
            "textures/mob_effect/sunbird_blessing.png",
            "02cc491deb2d3f8ed7ac4ec100348f1b21bbbf3db1f8ae6d92cdd03cd36eae9d");
        expected.put(
            "textures/mob_effect/sunbird_curse.png",
            "8319f437762cd16d802f65f8f13f7dfc09b122dd46dfd010c9084f6c3283185d");
        expected.put("sounds/sunbird_idle_0.ogg", "29df1190cc85920a793b9bb810e93a4091a3b61d33396f60ec2ace149f588b24");
        expected.put("sounds/sunbird_idle_1.ogg", "bbf1875fca6d561e778b8ce7369c3aeae69745a58a991678959a41d2e26aa547");
        expected.put("sounds/sunbird_hurt_0.ogg", "838db89b93faf7574d9e4153df059f39a02d790a80edd333ea6224f8a0f863f2");
        expected.put("sounds/sunbird_hurt_1.ogg", "f213e7933cd7be0b9ae382d217572a75b9709d626f18c892f4548e9150f6ff34");
        for (Map.Entry<String, String> asset : expected.entrySet()) {
            Path path = Paths.get("src/main/resources/assets/mobrewind")
                .resolve(asset.getKey());
            assertEquals(asset.getKey(), asset.getValue(), sha256(path));
        }
    }

    @Test
    public void bothSourceSoundEventsAreRegistered() throws IOException {
        String json = new String(
            Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/sounds.json")),
            StandardCharsets.UTF_8);
        assertTrue(json.contains("\"entity.sunbird.ambient\""));
        assertTrue(json.contains("\"entity.sunbird.hurt\""));
    }

    @Test
    public void modelUsesCitadelTextureAtlasDimensions() {
        ModelSunbird model = new ModelSunbird();
        assertEquals(256, model.texWidth);
        assertEquals(256, model.texHeight);
    }

    @Test
    public void textureStitchHandlerIsAccessibleToForgeGeneratedInvoker() {
        assertTrue(Modifier.isPublic(SunbirdFeatherFX.TextureHandler.class.getModifiers()));
    }

    private static String sha256(Path path) throws IOException, NoSuchAlgorithmException {
        byte[] hash = MessageDigest.getInstance("SHA-256")
            .digest(Files.readAllBytes(path));
        StringBuilder result = new StringBuilder(hash.length * 2);
        for (byte value : hash) result.append(String.format("%02x", value & 0xFF));
        return result.toString();
    }
}
