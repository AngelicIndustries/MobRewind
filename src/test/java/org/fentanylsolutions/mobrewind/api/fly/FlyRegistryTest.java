package org.fentanylsolutions.mobrewind.api.fly;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.Test;

public class FlyRegistryTest {

    @Test
    public void breedingAndHealingFoodsRemainSeparatedByPurpose() {
        Item breeding = new Item();
        Item healing = new Item();
        FlyFoodRegistry.registerBreedingFood(FlyFoodRegistry.item(breeding));
        FlyFoodRegistry.registerHealingFood(FlyFoodRegistry.item(healing));
        assertTrue(FlyFoodRegistry.isBreedingFood(new ItemStack(breeding)));
        assertFalse(FlyFoodRegistry.isHealingFood(new ItemStack(breeding)));
        assertTrue(FlyFoodRegistry.isHealingFood(new ItemStack(healing)));
        assertFalse(FlyFoodRegistry.isBreedingFood(new ItemStack(healing)));
        assertTrue(FlyFoodRegistry.isTemptingFood(new ItemStack(breeding)));
        assertTrue(FlyFoodRegistry.isTemptingFood(new ItemStack(healing)));
    }

    @Test
    public void addonFoodsAndMetadataHabitatsAreExtensible() {
        Item addonFood = new Item();
        FlyFoodRegistry.registerBreedingFood(FlyFoodRegistry.item(addonFood, 3));
        assertTrue(FlyFoodRegistry.isBreedingFood(new ItemStack(addonFood, 1, 3)));
        assertFalse(FlyFoodRegistry.isBreedingFood(new ItemStack(addonFood, 1, 2)));

        Block substrate = new Block(Material.sand) {};
        FlyHabitatRegistry.Matcher substrateOne = FlyHabitatRegistry.block(substrate, 1);
        assertTrue(substrateOne.matches(null, 0, 0, 0, substrate, 1));
        assertFalse(substrateOne.matches(null, 0, 0, 0, substrate, 0));
    }
}
