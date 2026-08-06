package org.fentanylsolutions.mobrewind.api.crocodile;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.Test;

public class CrocodileRegistryTest {

    @Test
    public void addonsCanRegisterBreedingFood() {
        Item addonFood = new Item();
        CrocodileFoodRegistry.registerBreedingFood(CrocodileFoodRegistry.item(addonFood, 3));

        assertTrue(CrocodileFoodRegistry.isBreedingFood(new ItemStack(addonFood, 1, 3)));
        assertFalse(CrocodileFoodRegistry.isBreedingFood(new ItemStack(addonFood, 1, 2)));
        assertFalse(CrocodileFoodRegistry.isBreedingFood(null));
    }

    @Test
    public void preyDefaultsAreExplicitAndExtensible() {
        CrocodilePreyRegistry.registerDefaults();
        assertTrue(
            CrocodilePreyRegistry.getPreyClasses()
                .contains(EntityChicken.class));
        assertFalse(
            CrocodilePreyRegistry.getPreyClasses()
                .contains(net.minecraft.entity.passive.EntityAnimal.class));
    }
}
