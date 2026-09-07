package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelEnderiophage;
import org.junit.Test;

public final class EnderiophageParityTest {

    @Test
    public void sourceMesh() {
        ModelEnderiophage m = new ModelEnderiophage();
        int count = 0;
        for (Object p : m.getAllParts()) count++;
        assertEquals(19, count);
        assertEquals(128, m.texWidth);
        assertEquals(128, m.texHeight);
    }

    @Test
    public void exactProviders() {
        assertFalse(EnderiophageRegistry.habitat(null));
        assertNull(EnderiophageRegistry.recipe(null));
    }

    @Test
    public void sourceLockedAssets() throws Exception {
        String[][] entries = {
            { "textures/entity/enderiophage.png", "bb1f2893fd15998d76757244dd1bd48a6088ccda9e522cc68794c20b88864ef1" },
            { "textures/entity/enderiophage_glow.png",
                "1425484563082656b33f2757de798cd531ff9765ad2de7e1396386c19a07592e" },
            { "textures/entity/enderiophage_nether.png",
                "bee001af3d99919870550fb86bfb6b87de9bbae963cdac59803fb81c129117b7" },
            { "textures/entity/enderiophage_nether_glow.png",
                "d98019ef4e0bd4294a68c2262958e2c92b81f6b8b53eabb15a722ead41f6b3d1" },
            { "textures/entity/enderiophage_overworld.png",
                "ce81db9a86961b2b919dcd16b43141d6d571b67f3c5d10a2539ac527632da310" },
            { "textures/entity/enderiophage_overworld_glow.png",
                "5a26366f563d9626ec358128fb30d8a8c402ac85ca8131064b306c47f86d2b12" },
            { "sounds/enderiophage_hurt_0.ogg", "dd683e113d6b464de262e547446000e7d541a262d91b2efdbe078c4ca1a8255b" },
            { "sounds/enderiophage_hurt_1.ogg", "da95a4f8071eecd45f7546a042c4639000d551ff4c002c385f69dbcc2ba142c3" },
            { "sounds/enderiophage_squish_0.ogg", "418804c8aa670f773fa02c090cbaa9617c762d090ec8d96e664214e0706904ea" },
            { "sounds/enderiophage_squish_1.ogg", "fc9d5534fc07651cba6c07a1c4e26ab287617a59b1dc2bf29f12d7adb228065d" },
            { "sounds/enderiophage_squish_2.ogg", "e7a26df9a1feeabe4f7ad3adbdc08589b206440f83ab2091ab7c8025eb5d7e93" },
            { "sounds/enderiophage_walk_0.ogg", "b117c95d506f579b2d138d9d13221f0b9e79e18e38f3fcb07b9727137c30664b" },
            { "sounds/enderiophage_walk_1.ogg", "3adc328ac4d7586e2246babfac69287a55eb7689ccadbd61d77d30f0b5278ffd" },
            { "sounds/enderiophage_walk_2.ogg", "66b32a6423643cc1f04f58e75a51e718cec4614b2a9a71b314bf35a8cb300d9a" },
            { "sounds/mosquito_capsid_convert.ogg",
                "d4b999abc203e408a7b265f741d056427df3b21b2e4dc9db89f1ce4ce678754c" },
            { "textures/blocks/capsid.png", "765531079e9edf308fdc31c77ee2b40e59fd122a7ee525cc09da88644d2cda7d" },
            { "textures/items/enderiophage_rocket.png",
                "3f74c25a5e3147bb5b05c731c28f94c58e687c680fe8d60abd8ba48ddd6e2e01" },
            { "textures/items/music_disc_daze.png",
                "81d0f5d1a2aad9d794d837e977d821061b4b0a2ad1a418fd2942ee4a64600e6f" },
            { "sounds/daze.ogg", "a04484d535a3469bd6600e1505f5b30820d684e0dd7dff134b28726cd63be7e8" },
            { "textures/mob_effect/ender_flu.png", "ac888ab7a3b61699be8cabba05d4cbb4f20ac1603de4d20da9fbbc09a5bc599f" },
            { "textures/particle/dna_0.png", "df3c6ccd0b64a7b6b8f1b61ae2060e80613d97ffa32f361afe6b87327b8d3403" },
            { "textures/particle/dna_1.png", "5d11edf2126d8d3e71cd6471e03a4c5ebd8bb7d2de74c76fbcea52782275dd58" },
            { "textures/particle/dna_2.png", "5855e95a465bad89bfe9bf12b9d843f4f7f0a4562e162d9f2eb239d381e389c7" },
            { "textures/particle/dna_3.png", "78e1396ce2ba2f76ff2943bdb53ef32030b8d35f26be28b5911adde8af1bf229" },
            { "textures/particle/dna_4.png", "ef91721a24cb4e39f7fae3a4e82bdd6bb4e2cb7d8496244fb8e6beeec23b0699" } };
        assertEquals(25, entries.length);
        for (String[] e : entries) {
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/" + e[0]))))
                hash.append(String.format("%02x", b & 255));
            assertEquals(e[0], e[1], hash.toString());
        }
    }
}
