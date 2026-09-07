package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.function.Predicate;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.api.mantisshrimp.MantisShrimpRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelMantisShrimp;
import org.fentanylsolutions.mobrewind.common.entity.EntityMantisShrimp;
import org.junit.Test;

public class MantisShrimpParityTest {

    @Test
    public void sourceModel() {
        ModelMantisShrimp model = new ModelMantisShrimp();
        assertEquals(128, model.texWidth);
        assertEquals(128, model.texHeight);
        int parts = 0;
        for (Object p : model.getAllParts()) parts++;
        assertEquals(16, parts);
        assertEquals(-14, model.body.rotationPointY, 0);
        assertEquals(-5, model.body.rotationPointZ, 0);
        assertEquals(.3491F, model.head.rotateAngleX, 0);
        assertEquals(-.2182F, model.tail.rotateAngleX, 0);
        assertEquals(4, model.arm_left.rotationPointX, 0);
        assertEquals(-4, model.arm_right.rotationPointX, 0);
        assertEquals(-7, model.fist_left.rotationPointY, 0);
    }

    @Test
    public void eyeServo() {
        assertEquals(1, EntityMantisShrimp.eyeStep(0, 1), 0);
        assertEquals(-2, EntityMantisShrimp.eyeStep(-1, -2), 0);
        assertEquals(6, EntityMantisShrimp.eyeStep(10, -30), 0);
        assertEquals(4, EntityMantisShrimp.eyeStep(Float.NaN, 30), 0);
        assertEquals(30, EntityMantisShrimp.eyeStep(30, 100), 0);
    }

    @Test
    public void exactRiceProvider() {
        Item item = new Item();
        Predicate<ItemStack> rice = s -> s.getItem() == item && s.getItemDamage() == 2;
        MantisShrimpRegistry.registerRice(rice);
        try {
            assertTrue(MantisShrimpRegistry.rice(new ItemStack(item, 1, 2)));
            assertFalse(MantisShrimpRegistry.rice(new ItemStack(item, 1, 1)));
            assertFalse(MantisShrimpRegistry.rice(new ItemStack(item, 0, 2)));
            assertFalse(MantisShrimpRegistry.rice(null));
        } finally {
            MantisShrimpRegistry.unregisterRice(rice);
        }
        assertFalse(MantisShrimpRegistry.rice(new ItemStack(item, 1, 2)));
    }

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/mantis_shrimp_0.png",
                "e68578556c75ed83410ee628124d78df3a181a65675e69b67707a12a6bc6fb8a" },
            { "textures/entity/mantis_shrimp_1.png",
                "c3b32373c5727772a9a68da2ba8e2887e223bec865711a135093564bfe514478" },
            { "textures/entity/mantis_shrimp_2.png",
                "f47ccf4db10fa4b1ca586fdd9df6c107e0548698bb556e1aba57d42cfa93afb9" },
            { "textures/entity/mantis_shrimp_3.png",
                "a5ac4c6ff23e6b126893e33243b002591f02d35d0a72db6e816ab3812055a926" },
            { "textures/items/shrimp_fried_rice.png",
                "273eaea1a29435f7b1de193495c69e862694224db434d029227689abcb529937" },
            { "sounds/mantis_shrimp_hurt_0.ogg", "c7d8e63719869694af0ec89b5af8f5ca40388ea5d30fa29c21f47ccf90af78fa" },
            { "sounds/mantis_shrimp_hurt_1.ogg", "48b89b515b5e89681c0e993046326c31986795029f486e2a45a06d4416f5eed3" },
            { "sounds/mantis_shrimp_snap_0.ogg", "389a7212b86d777e21ca27f2d460df9737123b17982b3e445a45eafb7b2e4965" },
            { "sounds/mantis_shrimp_snap_1.ogg", "d0e8f08acfa2185e44f031bd0a564064e8c18002fc3d813714994e167de87d6f" },
            { "sounds/mantis_shrimp_snap_2.ogg", "ef80ceba0b0edcf61e87f3322c54a69be2df5630e28bd71129fccd9e9aa2f770" } };
        for (String[] a : assets) {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", a[0])));
            StringBuilder hash = new StringBuilder();
            for (byte b : digest) hash.append(String.format("%02x", b & 255));
            assertEquals(a[0], a[1], hash.toString());
        }
    }
}
