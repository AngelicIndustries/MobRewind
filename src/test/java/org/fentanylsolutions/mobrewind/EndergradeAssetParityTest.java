package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fentanylsolutions.mobrewind.client.model.ModelEndergrade;
import org.junit.Test;

public class EndergradeAssetParityTest {

    @Test
    public void exactPinnedAssets() throws Exception {
        Map<String, String> expected = new LinkedHashMap<>();
        expected
            .put("textures/entity/endergrade.png", "f68ea54c854be3f297f7bcfe53d938627b87401d94cb11bbc677c07d596c8d68");
        expected.put(
            "textures/entity/endergrade_saddle.png",
            "4ad54892da6b13f64ad77ff613a802c36679bcbc1c62c4ce4b66b354735cbf2f");
        expected.put(
            "textures/items/chorus_on_a_stick.png",
            "e753c947e13066b6778e52cd888e13dd3205eed998151604750cb6e34c68e070");
        expected
            .put("sounds/endergrade_hurt_0.ogg", "16f69746d4a1f53d4b78f6174e867e5fc9c3316c70ac3c65ba76a209b1d626dc");
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", entry.getKey())));
            StringBuilder actual = new StringBuilder();
            for (byte b : hash) actual.append(String.format("%02x", b & 255));
            assertEquals(entry.getKey(), entry.getValue(), actual.toString());
        }
    }

    @Test
    public void modelHierarchyAndAtlasMatchReference() {
        ModelEndergrade model = new ModelEndergrade();
        assertEquals(64, model.texWidth);
        assertEquals(64, model.texHeight);
        int count = 0;
        for (Object part : model.getAllParts()) count++;
        assertEquals(12, count);
        int roots = 0;
        for (Object part : model.parts()) roots++;
        assertEquals(1, roots);
    }
}
