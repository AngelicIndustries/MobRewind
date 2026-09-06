package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fentanylsolutions.mobrewind.client.model.ModelKomodoDragon;
import org.junit.Test;

public class KomodoAssetParityTest {

    @Test
    public void pinnedAssets() throws Exception {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(
            "textures/entity/komodo_dragon.png",
            "4594a15dbce7027974ae758e41660c3f4d7b546c0fabcad083453b30aa25a5c3");
        expected.put(
            "textures/entity/komodo_dragon_saddle.png",
            "02a7483104e8e3d88179e4617566b13703196adf52c4b1e88feed6616c72adeb");
        expected.put(
            "textures/entity/komodo_dragon_maid.png",
            "1d5343fab765988cf6d555cefb1d4726e06628e91844756e01e060a11e732c46");
        expected
            .put("textures/items/komodo_spit.png", "f429a93a4030a0b4b3f01d4f5f003764c8661f7f73ab44b81a578bd153234cf6");
        expected.put(
            "textures/items/komodo_spit_bottle.png",
            "c88b23880c9d3a8d1b4b07101eff247b2d8b5efd4661e4312c0854cc15a9dd62");
        expected
            .put("sounds/komodo_dragon_idle_0.ogg", "93c8e825064fde95ea4b4aae31b5f475c7bcb3f8a32dc5f122d38b7add20028f");
        expected
            .put("sounds/komodo_dragon_idle_1.ogg", "f9f37e325d4ef8593132ea95c2384e97eb28fcdd6d1f75e481dbeee625105220");
        expected
            .put("sounds/komodo_dragon_hurt_0.ogg", "5a1deea5ca648bf29fe0d4bee6e86acc4f159668dd61891eab0cad4598ec98a3");
        expected
            .put("sounds/komodo_dragon_hurt_1.ogg", "b31136646a1eff4f7d79927e73ff0e43a3d38d8bad06266199664a6db39a360f");
        for (Map.Entry<String, String> e : expected.entrySet()) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", e.getKey())));
            StringBuilder actual = new StringBuilder();
            for (byte b : hash) actual.append(String.format("%02x", b & 255));
            assertEquals(e.getKey(), e.getValue(), actual.toString());
        }
    }

    @Test
    public void normalAndLayerModels() {
        for (float inflation : new float[] { 0, .3F, .5F }) {
            ModelKomodoDragon model = new ModelKomodoDragon(inflation);
            assertEquals(128, model.texWidth);
            assertEquals(128, model.texHeight);
            int parts = 0;
            for (Object p : model.getAllParts()) parts++;
            assertEquals(15, parts);
            int roots = 0;
            for (Object p : model.parts()) roots++;
            assertEquals(1, roots);
        }
    }
}
