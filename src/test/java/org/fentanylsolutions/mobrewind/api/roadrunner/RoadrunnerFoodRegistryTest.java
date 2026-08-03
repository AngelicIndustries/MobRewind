package org.fentanylsolutions.mobrewind.api.roadrunner;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.Test;

public class RoadrunnerFoodRegistryTest {

    @Test
    public void unregisteredItemsDoNotMatch() {
        assertFalse(RoadrunnerFoodRegistry.isBreedingFood(new ItemStack(new Item())));
        assertFalse(RoadrunnerFoodRegistry.isBreedingFood(null));
    }

    @Test
    public void addonsCanRegisterFoodAndPrey() {
        Item addonFood = new Item();
        RoadrunnerFoodRegistry.registerBreedingFood(RoadrunnerFoodRegistry.item(addonFood));
        RoadrunnerPreyRegistry.register(EntityWolf.class);

        assertTrue(RoadrunnerFoodRegistry.isBreedingFood(new ItemStack(addonFood)));
        assertTrue(
            RoadrunnerPreyRegistry.getPreyClasses()
                .contains(EntityWolf.class));
    }
}
