package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.api.dropbear.DropbearRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelDropBear;
import org.fentanylsolutions.mobrewind.common.entity.EntityDropBear;
import org.junit.Test;

public final class DropbearParityTest {

    @Test
    public void sourceMeshAndClips() {
        ModelDropBear model = new ModelDropBear();
        int parts = 0;
        for (Object p : model.getAllParts()) parts++;
        assertEquals(14, parts);
        assertEquals(128, model.texWidth);
        assertEquals(128, model.texHeight);
        assertEquals(9, EntityDropBear.ANIMATION_BITE.getDuration());
        assertEquals(15, EntityDropBear.ANIMATION_SWIPE_L.getDuration());
        assertEquals(15, EntityDropBear.ANIMATION_SWIPE_R.getDuration());
        assertEquals(20, EntityDropBear.ANIMATION_JUMPUP.getDuration());
    }

    @Test
    public void exactProviders() {
        assertFalse(DropbearRegistry.habitat(null));
        assertFalse(DropbearRegistry.prey(null));
    }

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/dropbear.png", "ffea9e1e887c2045d1162d906d815f0c9c7171431de4f46dc03fdf92293c7bcb" },
            { "textures/entity/dropbear_eyes.png", "97f7e495902c406af43b416a1c195a88d20bfd1a8bc2323e13a70bd5f3db0c03" },
            { "textures/items/dropbear_claw.png", "321c5f77ba32b62db46474aa70a5e73df2daf2a405fac650ea6872c24828749e" },
            { "textures/mob_effect/clinging.png", "6675820f872bb4739a3a95dd633636f796cb270f564009d280fc439a499b8436" },
            { "sounds/dropbear_idle_0.ogg", "d515faa0eebffe7303dd62055ad980c837dfb40de4d701574eb3a8d479ccd4f7" },
            { "sounds/dropbear_idle_1.ogg", "d3b325fb58a6c7d215f2492a57811239ff14e28acd111872ca3a614e7c370baf" },
            { "sounds/dropbear_idle_2.ogg", "67f21bd490ccebc986c7a9c6e09c70c511d68c2c8985b0a0215d3ca038c8de14" },
            { "sounds/dropbear_hurt_0.ogg", "93fd9c98ea1fe96b1048337346df81c53280131226b9f72f9f8fd9258310a6b9" },
            { "sounds/dropbear_hurt_1.ogg", "f99248f47e92c7493e919638a3e98b8f00fe20d65d5360b20a6183807348298a" } };
        assertEquals(9, assets.length);
        for (String[] a : assets) {
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/" + a[0]))))
                hash.append(String.format("%02x", b & 255));
            assertEquals(a[0], a[1], hash.toString());
        }
    }
}
