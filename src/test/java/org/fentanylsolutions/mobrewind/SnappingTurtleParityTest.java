package org.fentanylsolutions.mobrewind;

import static org.junit.Assert.*;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.mobrewind.api.snappingturtle.SnappingTurtleRegistry;
import org.fentanylsolutions.mobrewind.client.model.ModelAlligatorSnappingTurtle;
import org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle;
import org.junit.Test;

public class SnappingTurtleParityTest {

    @Test
    public void modernArmorCurve() {
        assertEquals(3.04F, EntityAlligatorSnappingTurtle.armoredDamage(4, 8, 0), 1E-6);
        assertEquals(3.804444F, EntityAlligatorSnappingTurtle.armoredDamage(4, 3, 1), 1E-6);
        for (float damage : new float[] { 0, 1, 4, 20, 100 })
            for (float armor : new float[] { 0, 3, 8, 20 }) assertTrue(
                EntityAlligatorSnappingTurtle.armoredDamage(damage, armor, 1) >= 0
                    && EntityAlligatorSnappingTurtle.armoredDamage(damage, armor, 1) <= damage);
    }

    @Test
    public void exactProviderCopies() {
        Item item = new Item();
        ItemStack source = new ItemStack(item, 8);
        SnappingTurtleRegistry.registerSeagrass(() -> source);
        ItemStack copy = SnappingTurtleRegistry.seagrass();
        assertNotSame(source, copy);
        assertEquals(1, copy.stackSize);
        assertEquals(8, source.stackSize);
    }

    @Test
    public void sourceModel() {
        ModelAlligatorSnappingTurtle model = new ModelAlligatorSnappingTurtle();
        assertEquals(128, model.texWidth);
        assertEquals(128, model.texHeight);
        int parts = 0;
        for (Object p : model.getAllParts()) parts++;
        assertEquals(14, parts);
    }

    @Test
    public void sourceAssets() throws Exception {
        String[][] assets = {
            { "textures/entity/alligator_snapping_turtle.png",
                "6b35977c8452384b06ae98f41a1db689b4fdba9f560c108d2195b991f0d11389" },
            { "textures/entity/alligator_snapping_turtle_moss.png",
                "c9520cdd6795b3b0641c92fe2303ef947a722c1032dc6db235cb11ba1e64231a" },
            { "textures/items/spiked_scute.png", "fb22e64f689aa47c1982d6ca9b1989dbca71aa05325e2949086f355e8cc7e054" },
            { "textures/items/spiked_turtle_shell.png",
                "ddbffc4d1f1ca6f24205ae9f22459996d10a8acc26f665aa3a105206226c861d" },
            { "textures/armor/spiked_turtle_shell.png",
                "7fd15ea59a1fc0992e1920839cbf8e98d5d66310df286732d20db3b7a8629081" },
            { "sounds/alligator_snapping_turtle_hurt_0.ogg",
                "d2a5e7b8eb4aa6d3ae910a7c228c6191f7c8062711c959879ca8b2f2e2d85f4e" },
            { "sounds/alligator_snapping_turtle_hurt_1.ogg",
                "84580b0a72c7e3e7809f226c5b82f1e74317e43e8fd22ee95f896210ec17d221" },
            { "sounds/alligator_snapping_turtle_idle_0.ogg",
                "de798a5e7592619836ee801e4d1252cc5616a6a4bc907334e66e6816b218d40f" },
            { "sounds/alligator_snapping_turtle_idle_1.ogg",
                "18cd70eb273e450f99afd577e6f5245845789172b3cd4cd61c43ad42712f9ac4" },
            { "sounds/alligator_snapping_turtle_idle_2.ogg",
                "e6f0abf2b1f06953cc02372c1f272363779c7fb3a00a7fc7dd5bff159e88b108" } };
        for (String[] asset : assets) {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                .digest(Files.readAllBytes(Paths.get("src/main/resources/assets/mobrewind", asset[0])));
            StringBuilder hash = new StringBuilder();
            for (byte b : bytes) hash.append(String.format("%02x", b & 255));
            assertEquals(asset[0], asset[1], hash.toString());
        }
    }
}
