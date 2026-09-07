package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.api.kangaroo.KangarooRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelKangaroo;
import org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo;
import org.junit.Test;

public final class KangarooParityTest {

    @Test
    public void sourceModelAndClips() {
        ModelKangaroo m = new ModelKangaroo();
        int count = 0;
        for (Object p : m.getAllParts()) count++;
        assertEquals(19, count);
        assertEquals(128, m.texWidth);
        assertEquals(128, m.texHeight);
        assertEquals(30, EntityKangaroo.ANIMATION_EAT_GRASS.getDuration());
        assertEquals(15, EntityKangaroo.ANIMATION_KICK.getDuration());
        assertEquals(13, EntityKangaroo.ANIMATION_PUNCH_L.getDuration());
        assertEquals(13, EntityKangaroo.ANIMATION_PUNCH_R.getDuration());
    }

    @Test
    public void nullProviderInputs() {
        assertFalse(KangarooRegistry.habitat(null));
        assertFalse(KangarooRegistry.tameFood(null));
        assertFalse(KangarooRegistry.breedFood(null));
        assertEquals(0, KangarooRegistry.nutrition(null));
        assertEquals(0, KangarooRegistry.weaponBonus(null), 0);
        assertEquals(0, KangarooRegistry.legacyWeaponBonus(null), 0);
    }

    @Test
    public void exactSourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/kangaroo.png", "40273675b07e4820f168a880ab00e2d1d61025119b82e3312f22a369107fde35" },
            { "textures/items/kangaroo_meat.png", "228eae128ad37752c311fadf63ef389e75b6e61e600597b2b5ef2c9c3ce52973" },
            { "textures/items/cooked_kangaroo_meat.png",
                "53c2cf891128561ce9718103e51671e5c91eff625b88bd94241f7428226b2ea9" },
            { "textures/items/kangaroo_burger.png",
                "c2f373a5cbcaad283f3876856d04919fecc0abe40d7f772fcb5889591c37ed91" },
            { "sounds/kangaroo_hurt_0.ogg", "0e9cef0bed1d29588613878b47b6baafed9c8d2c0ca9c201a0f16588fff5c6ef" },
            { "sounds/kangaroo_hurt_1.ogg", "3fd36d58dbc0bdee2d1e4ba0e2747ce6856efd98ebbecc7332f107fffc3f5ecf" },
            { "sounds/kangaroo_idle_0.ogg", "adbe12aa14ea35d3ef3285807db4c3abde751223e6d7c72f9b3451a65bc15d1c" },
            { "sounds/kangaroo_idle_1.ogg", "d75deca0b6cefd543f6dd4a2bf9e0ba565340be88308b4e13a229d083c95b7f5" },
            { "sounds/kangaroo_idle_2.ogg", "2f90532eca4fe2bbe14d7b3b93ca935bf90367cb06cda847c991865024c90a6e" } };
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
