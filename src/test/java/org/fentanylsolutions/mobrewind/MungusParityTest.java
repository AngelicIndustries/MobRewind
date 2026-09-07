package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.api.mungus.MungusRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelMungus;
import org.junit.Test;

public class MungusParityTest {

    @Test
    public void sourceModel() {
        ModelMungus model = new ModelMungus(0);
        assertEquals(64, model.texWidth);
        assertEquals(64, model.texHeight);
        int count = 0;
        for (Object p : model.getAllParts()) count++;
        assertEquals(8, count);
        assertEquals(24, model.root.rotationPointY, 0);
        assertEquals(-7, model.body.rotationPointY, 0);
        assertEquals(-4.1F, model.eye.rotationPointZ, 0);
        assertEquals(3, model.leg_left.rotationPointX, 0);
        assertEquals(-3, model.leg_right.rotationPointX, 0);
    }

    @Test
    public void exactMetadataProvider() {
        Block fungus = new Block(Material.plants) {};
        Item item = new Item();
        MungusRegistry.Mushroom warped = new MungusRegistry.Mushroom(
            fungus,
            1,
            fungus,
            1,
            () -> null,
            true,
            true,
            s -> s.getItem() == item && s.getItemDamage() == 1);
        MungusRegistry.register(warped);
        assertSame(warped, MungusRegistry.fromItem(new ItemStack(item, 1, 1)));
        assertNull(MungusRegistry.fromItem(new ItemStack(item, 1, 0)));
        assertNull(MungusRegistry.fromItem(new ItemStack(item, 0, 1)));
        assertSame(warped, MungusRegistry.fromBlock(fungus, 1));
        assertNull(MungusRegistry.fromBlock(fungus, 0));
        assertNull(warped.biome());
    }

    @Test
    public void separateBreedProvider() {
        Item spore = new Item();
        MungusRegistry.registerBreedable(s -> s.getItem() == spore);
        assertTrue(MungusRegistry.breedable(new ItemStack(spore)));
        assertFalse(MungusRegistry.breedable(new ItemStack(new Item())));
        assertFalse(MungusRegistry.breedable(null));
    }

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/mungus.png", "99e65f0273f0004bea9eb0a62156565ae2c995ecb6bd7d0d3385855051b7b784" },
            { "textures/entity/mungus_beam.png", "87545a099f5fd8f37cb6d46d0556225f7864f7e8ab0eee64e978558e9cd75f5a" },
            { "textures/entity/mungus_beam_overlay.png",
                "460a1c2c891acaac3d58949f1c9d351a1a974320b4a81a3b6093ad88ca0b5d9d" },
            { "textures/entity/mungus_sack.png", "59d725169676a33e20c8bf31489da5969a55b5027727012d25fd797b70701183" },
            { "textures/entity/mungus_shoes.png", "7fdd60c88adb23ea6fea87245640a702b01398eae88b1924f7c3ea04080d11eb" },
            { "textures/items/mungal_spores.png", "8413d472ba41e12dca988bb6a48bf221fa2562c0ba2322e726d9979ab38b7948" },
            { "sounds/mungus_hurt_0.ogg", "fb20e8a5fd263424544b82161161bf6ff73d9aa5d698171570eca106f1ffdbcd" },
            { "sounds/mungus_hurt_1.ogg", "5ccde4d8bef0097f5bf73ef99d131092cb5b7903be85d8637b7d34adc2a88339" },
            { "sounds/mungus_idle_0.ogg", "005611ed5c44dfda0cc0376b583de598b158f2d20e334c00fc6a989000a3f303" },
            { "sounds/mungus_idle_1.ogg", "9075b1a97f20a19237143b166cc4a2c859ab9d76908bb0b8fd0a420762e13ab0" },
            { "sounds/mungus_idle_2.ogg", "62bbe32651e9fcc1467109207f0f51eacb6acba02b8bc19bab2626e1ffb3d70c" },
            { "sounds/mungus_laser_end.ogg", "67c2b22970e092c586e5b4ef7d4d0e717a43370cd762a932b5bdd88ae4a88f03" },
            { "sounds/mungus_laser_grow.ogg", "d6e51f9bd8fe12d9cf9bd8639865b06e3bf660b105cd08ef7f9268cb6a62eb6c" },
            { "sounds/mungus_laser_loop.ogg", "343ced65aa868a4c94a324e079ce36e1bdfaa946c04c43d354848c0947edc7fe" } };
        for (String[] a : assets) {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", a[0])));
            StringBuilder hash = new StringBuilder();
            for (byte b : digest) hash.append(String.format("%02x", b & 255));
            assertEquals(a[0], a[1], hash.toString());
        }
    }
}
