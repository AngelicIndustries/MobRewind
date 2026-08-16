package org.fentanylsolutions.mobrewind.api.hummingbird;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.Test;

public class HummingbirdRegistryTest {

    @Test
    public void breedingFlowersAndFeederSweetenersRemainSeparated() {
        Item flower = new Item();
        Item sweetener = new Item();
        HummingbirdFoodRegistry.registerBreedingFood(HummingbirdFoodRegistry.item(flower, 2));
        HummingbirdFoodRegistry.registerFeederSweetener(HummingbirdFoodRegistry.item(sweetener));
        assertTrue(HummingbirdFoodRegistry.isBreedingFood(new ItemStack(flower, 1, 2)));
        assertFalse(HummingbirdFoodRegistry.isBreedingFood(new ItemStack(flower, 1, 1)));
        assertFalse(HummingbirdFoodRegistry.isFeederSweetener(new ItemStack(flower, 1, 2)));
        assertTrue(HummingbirdFoodRegistry.isFeederSweetener(new ItemStack(sweetener)));
    }

    @Test
    public void pollinationAndSpawnHabitatsAreIndependentlyExtensible() {
        Block flower = new Block(Material.plants) {};
        Block substrate = new Block(Material.ground) {};
        HummingbirdPollinationRegistry.Matcher pollination = HummingbirdPollinationRegistry.block(flower);
        HummingbirdSpawnHabitatRegistry.Matcher habitat = HummingbirdSpawnHabitatRegistry.block(substrate);
        assertTrue(pollination.matches(null, 0, 0, 0, flower, 0));
        assertFalse(pollination.matches(null, 0, 0, 0, substrate, 0));
        assertTrue(habitat.matches(null, 0, 0, 0, substrate, 0));
        assertFalse(habitat.matches(null, 0, 0, 0, flower, 0));
    }
}
