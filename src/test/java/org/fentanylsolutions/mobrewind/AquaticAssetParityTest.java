package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.Map;

import org.fentanylsolutions.mobrewind.client.model.ModelHammerheadShark;
import org.junit.Test;

public class AquaticAssetParityTest {

    @Test
    public void exactPinnedAssets() throws Exception {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put(
            "textures/entity/hammerhead_shark.png",
            "f8355f32ecae94b88bccb687045c375123f387dbdd77dcef3630721028a35acd");
        expected.put(
            "textures/entity/shark_tooth_arrow.png",
            "1e42d07b9485f27bd97e0a8b516dec988c16dde5269d5256158d2fae95d93b73");
        expected
            .put("textures/items/shark_tooth.png", "42470a9dd824172e736f973ba28c99ec975fc823e88a03f7d9622b8590eeca67");
        expected.put(
            "textures/items/shark_tooth_arrow.png",
            "7bd495902b92850b57623e274be1d19012322c325fbba4e572f07d2ccec50312");
        expected
            .put("textures/entity/lobster_red.png", "ec23053f6b63b3b0451d0b2c96db0949f3d6341fd92589457db8c97d640070a1");
        expected.put(
            "textures/entity/lobster_blue.png",
            "f7173332d8ed0835fe66ab92670c88c4ca7e98e6289d2c9b5824ea786396aca6");
        expected.put(
            "textures/entity/lobster_yellow.png",
            "d48d6b6ac3adea8ec56d0079b389542f37d43f31acb8e07facc876f2695d9999");
        expected.put(
            "textures/entity/lobster_redblue.png",
            "bd5d93162fd625884a823b7d799b558769faddaca20aa7e3d3f260b890f8858b");
        expected.put(
            "textures/entity/lobster_black.png",
            "ce5ee1a9e99af6c173f9c3a2f97a5fa0d6f3f527ab77b4f4fb58df40527f1506");
        expected.put(
            "textures/entity/lobster_white.png",
            "5335c7c4fb44c9b1116c8c0e5aa5bb9a45383854160a3433f9ae2d38ca080f24");
        expected
            .put("textures/items/lobster_tail.png", "1eed89fdaf52d77ae9fdca24a7d34954b265f35595c386734caaac9ca47b0566");
        expected.put(
            "textures/items/cooked_lobster_tail.png",
            "672bdaad76ed10391a803a8071ebc31153b8b112227fe8842a52b2e5c08583f2");
        expected.put(
            "textures/items/lobster_bucket.png",
            "5809be997c10a5e8e8399875a70b5e5796b3fdd071f0a6e84cd84babf1df933b");
        expected.put("sounds/lobster_hurt_0.ogg", "0fb40d4f63153a0bdac97b9ce04b3e67427a4b330f0aecdd343e9e946b798d84");
        expected.put("sounds/lobster_hurt_1.ogg", "cf4237f40845e54bf00b19aeb754fc66cb15293aedf6ccabd0faa9bee142a277");
        expected.put("sounds/lobster_attack.ogg", "9adcb8933357959d32f571a0b7146e681341144554a3e05937f9b9cdb1c5f0a2");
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
        ModelHammerheadShark model = new ModelHammerheadShark();
        assertEquals(128, model.texWidth);
        assertEquals(128, model.texHeight);
        int count = 0;
        for (Object part : model.getAllParts()) count++;
        assertEquals(15, count);
        int roots = 0;
        for (Object part : model.parts()) roots++;
        assertEquals(1, roots);
    }

    @Test
    public void lobsterVariantEdges() {
        assertEquals(5, org.fentanylsolutions.mobrewind.common.entity.EntityLobster.variantForRoll(0));
        assertEquals(5, org.fentanylsolutions.mobrewind.common.entity.EntityLobster.variantForRoll(.00001F));
        assertEquals(4, org.fentanylsolutions.mobrewind.common.entity.EntityLobster.variantForRoll(.00002F));
        assertEquals(3, org.fentanylsolutions.mobrewind.common.entity.EntityLobster.variantForRoll(.05F));
        assertEquals(2, org.fentanylsolutions.mobrewind.common.entity.EntityLobster.variantForRoll(.1F));
        assertEquals(1, org.fentanylsolutions.mobrewind.common.entity.EntityLobster.variantForRoll(.25F));
        assertEquals(0, org.fentanylsolutions.mobrewind.common.entity.EntityLobster.variantForRoll(.25001F));
    }

    @Test
    public void lobsterModel() {
        org.fentanylsolutions.mobrewind.client.model.ModelLobster model = new org.fentanylsolutions.mobrewind.client.model.ModelLobster();
        assertEquals(64, model.texWidth);
        assertEquals(64, model.texHeight);
        int parts = 0;
        for (Object p : model.getAllParts()) parts++;
        assertEquals(12, parts);
    }
}
