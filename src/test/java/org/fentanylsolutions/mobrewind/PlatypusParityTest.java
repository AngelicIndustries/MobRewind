package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import org.fentanylsolutions.mobrewind.api.platypus.PlatypusRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelFedora;
import org.fentanylsolutions.mobrewind.client.model.ModelPlatypus;
import org.fentanylsolutions.mobrewind.common.block.BlockPlatypusEgg;
import org.fentanylsolutions.mobrewind.common.item.ItemSombrero;
import org.fentanylsolutions.mobrewind.common.item.PlatypusRewards;
import org.junit.Test;

public final class PlatypusParityTest {

    @Test
    public void sourceMeshes() {
        ModelPlatypus model = new ModelPlatypus();
        int parts = 0;
        for (Object p : model.getAllParts()) parts++;
        assertEquals(10, parts);
        assertEquals(64, model.texWidth);
        assertEquals(64, model.texHeight);
        ModelFedora hat = new ModelFedora();
        assertEquals(-8, hat.crown.rotationPointY, 0);
        assertEquals(-8.05F, hat.brim.rotationPointY, 0);
    }

    @Test
    public void measuredModernHelmetOrdinals() {
        // Fedora's Forge enum extension needs the transformed FML runtime; its actual stats are checked there.
        assertEquals(182, new ItemSombrero(net.minecraft.item.ItemArmor.ArmorMaterial.CLOTH).getMaxDamage());
    }

    @Test
    public void eggMetadata() {
        for (int hatch = 0; hatch <= 2; hatch++) for (int eggs = 1; eggs <= 4; eggs++) {
            int meta = BlockPlatypusEgg.metadata(hatch, eggs);
            assertEquals(hatch, BlockPlatypusEgg.hatch(meta));
            assertEquals(eggs, BlockPlatypusEgg.eggs(meta));
        }
        assertEquals(2, BlockPlatypusEgg.hatch(15));
        assertEquals(4, BlockPlatypusEgg.eggs(15));
    }

    @Test
    public void sourceDigDivisors() {
        int[] values = { 50, 33, 25, 20, 16 };
        for (int i = 0; i < values.length; i++) assertEquals(values[i], PlatypusRewards.divisor(i + 2));
    }

    @Test
    public void noMissingProviderBroadening() {
        assertFalse(PlatypusRegistry.isFood(null));
        assertFalse(PlatypusRegistry.isBreedable(null));
        assertFalse(PlatypusRegistry.isChargeable(null));
        assertFalse(PlatypusRegistry.isSuperChargeable(null));
        assertFalse(PlatypusRegistry.isHabitat(null));
    }

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/platypus.png", "6abe01e95330a2afb3bbe1a747dcbe889275688ecdf50b1d6e0baf3fdb7afc3c" },
            { "textures/entity/platypus_fedora.png",
                "30828057a0f37ef4f59bcc82e78989339e8cdfff6875b416c1c5b49f2c28cead" },
            { "textures/entity/platypus_perry.png",
                "db9c5ec6af6e28dd513331443e999c50f861fe0b8a5aec8f2ac2b7e6d9159f2c" },
            { "textures/armor/fedora.png", "558fef71b22f073b060922112d2f63c6f309a37510fa9197ab4e9d130a1c33e0" },
            { "textures/items/fedora.png", "7cf41a528b4c79464f870406cab82828fb66ea60d3d46889a99ae17d34cd0055" },
            { "textures/items/platypus_bucket.png",
                "66016045ab8d4fac0bed78a9b98318664a372a4fc58c259cb28a70db9bf76cf6" },
            { "textures/items/platypus_egg.png", "374fdf6cb2b36f596efcbd0d85fd774f48194b66c12288c3376a1191cff36f0c" },
            { "textures/blocks/platypus_eggs.png", "c4a0da9f8843d9d30f79cc7947fa9cf690b90c7b79d7f2907fa4f897240e84bc" },
            { "textures/blocks/platypus_eggs_slightly_cracked.png",
                "0ae3b0c0447c6ff3196c9604c5bbb6dd7e5e0885355aaf24b7bd8f7ab6ec2b86" },
            { "textures/blocks/platypus_eggs_very_cracked.png",
                "a02cd5bb2f7162a0800d52ada8100f754f648de8cbd1432875b7ac8c5ffb9a17" },
            { "textures/particle/platypus_sense_0.png",
                "dd0979a8ef204c00acdc74d85627d493723f092104a2db5e0c5382318eedbe43" },
            { "textures/particle/platypus_sense_1.png",
                "02db9c507602c6eef5233b7dd01507df97639a069de4f5163f45fd1b572d556d" },
            { "textures/particle/platypus_sense_2.png",
                "492fa92fea1d8fdc4cc72f2f600523dbbbfb4b7dfbdf6aa893f63c52b471bb93" },
            { "sounds/platypus_hurt_0.ogg", "ff2d6f6a94aac8dd33beb64c48c964d29256f9b230cbe6a78c0a7b7075c338af" },
            { "sounds/platypus_hurt_1.ogg", "1726ca17556bf37185f8af198a4f673777f388f416913929ef782df5fb6e1af4" },
            { "sounds/platypus_idle_0.ogg", "bd37ce4c13c7fc3856da5b018c34bccd261e562cc4227fec234541454fb61fc1" },
            { "sounds/platypus_idle_1.ogg", "a9fe94a287719d5a39857f59d58cef01965112d957b6b73e004a5c3356f27014" },
            { "sounds/platypus_idle_2.ogg", "4559fcc06fd5199d59b1ab5ce73cf1c58899ec19c2ae75f87347ef6c1e80687f" } };
        assertEquals(18, assets.length);
        for (String[] a : assets) {
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind/" + a[0]))))
                hash.append(String.format("%02x", b & 255));
            assertEquals(a[0], a[1], hash.toString());
        }
    }
}
