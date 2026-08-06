package org.fentanylsolutions.mobrewind.api.gazelle;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.Test;

public class GazelleFoodRegistryTest {

    @Test
    public void addonsCanRegisterExactGazelleFoods() {
        Item addonFood = new Item();
        GazelleFoodRegistry.registerBreedingFood(GazelleFoodRegistry.item(addonFood, 3));

        assertTrue(GazelleFoodRegistry.isBreedingFood(new ItemStack(addonFood, 1, 3)));
        assertFalse(GazelleFoodRegistry.isBreedingFood(new ItemStack(addonFood, 1, 2)));
        assertFalse(GazelleFoodRegistry.isBreedingFood(null));
    }
}
