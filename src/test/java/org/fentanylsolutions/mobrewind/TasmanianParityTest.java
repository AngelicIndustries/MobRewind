package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.api.tasmanian.TasmanianRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelTasmanianDevil;
import org.fentanylsolutions.mobrewind.common.entity.EntityTasmanianDevil;
import org.junit.Test;

public final class TasmanianParityTest {

    @Test
    public void sourceModelAndClips() {
        ModelTasmanianDevil model = new ModelTasmanianDevil();
        int count = 0;
        for (Object part : model.getAllParts()) count++;
        assertEquals(10, count);
        assertEquals(64, model.texWidth);
        assertEquals(64, model.texHeight);
        assertEquals(8, EntityTasmanianDevil.ANIMATION_ATTACK.getDuration());
        assertEquals(40, EntityTasmanianDevil.ANIMATION_HOWL.getDuration());
    }

    @Test
    public void nullProvidersStayNarrow() {
        assertFalse(TasmanianRegistry.habitat(null));
        assertFalse(TasmanianRegistry.prey(null));
        assertFalse(TasmanianRegistry.meat(null));
        assertFalse(TasmanianRegistry.howl(null));
        assertFalse(TasmanianRegistry.dropped(null));
        assertFalse(TasmanianRegistry.breeding(null));
    }

    @Test
    public void exactSourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/tasmanian_devil.png",
                "8de9139fd18a05c408bb2e355d69398654a407082eed39fd261e4222b9c74eea" },
            { "textures/entity/tasmanian_devil_angry.png",
                "26ad4b2e2b2ffcae48e487c92e1ec56ccded88bd9410227b1845a77ab1f5b2df" },
            { "sounds/tasmanian_devil_hurt_0.ogg", "42e929300ccab60f13fea3559c56afe8b27a2a5f93261cfe8e265bb176df374f" },
            { "sounds/tasmanian_devil_hurt_1.ogg", "d4f933d95359be05950f2bf1d863b0adef0ce72e77479e6a6c7de14aadee6889" },
            { "sounds/tasmanian_devil_idle_0.ogg", "57163b7eabca96229c48afae4f699815298bf1a1c771d26c898529f088ba1ff2" },
            { "sounds/tasmanian_devil_idle_1.ogg", "c7a7f807797e259dd6ca2be907cf732bd7a4a1e90b202aedf238067ccd847f69" },
            { "sounds/tasmanian_devil_idle_2.ogg", "1b1c3267b3bc5d0d6d2cbe89d0c535198d81b62f254a45e90af5482b8d553626" },
            { "sounds/tasmanian_devil_roar_0.ogg", "b294e94a53a0c599249c5bc7b2259bfa207d2a27924728be6f6fc4f127bd7ce0" },
            { "sounds/tasmanian_devil_roar_1.ogg",
                "64abc0b0dfc3e914664235157e5a0f1e73f729c52fe4d0a0397424e11454c759" } };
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
