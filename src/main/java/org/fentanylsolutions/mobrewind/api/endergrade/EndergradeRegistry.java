package org.fentanylsolutions.mobrewind.api.endergrade;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import cpw.mods.fml.common.registry.GameRegistry;

/** Exact chorus dependencies and addon extensions; never substitutes unrelated fruit/flowers. */
public final class EndergradeRegistry {

    private static final List<Predicate<ItemStack>> BREEDING = new CopyOnWriteArrayList<>();
    private static final List<Predicate<ItemStack>> FOOD = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Block>> FLOWERS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static Item fruit;
    private static Block flower;

    /** Called after provider item/block registration; avoid registry lookups in the block search. */
    public static void resolveDependencies() {
        fruit = GameRegistry.findItem("etfuturum", "chorus_fruit");
        flower = GameRegistry.findBlock("etfuturum", "chorus_flower");
    }

    public static Item chorusFruit() {
        return fruit;
    }

    public static Block chorusFlower() {
        return flower;
    }

    public static void registerBreedingFood(Predicate<ItemStack> matcher) {
        BREEDING.add(Objects.requireNonNull(matcher));
    }

    public static void registerFood(Predicate<ItemStack> matcher) {
        FOOD.add(Objects.requireNonNull(matcher));
    }

    public static void registerFlower(Predicate<Block> matcher) {
        FLOWERS.add(Objects.requireNonNull(matcher));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> matcher) {
        HABITATS.add(Objects.requireNonNull(matcher));
    }

    public static boolean isBreedingFood(ItemStack stack) {
        return stack != null && (stack.getItem() == chorusFruit() || BREEDING.stream()
            .anyMatch(p -> p.test(stack)));
    }

    public static boolean isFood(ItemStack stack) {
        return stack != null && (isBreedingFood(stack)
            || chorusFlower() != null && Block.getBlockFromItem(stack.getItem()) == chorusFlower()
            || FOOD.stream()
                .anyMatch(p -> p.test(stack)));
    }

    public static boolean isFlower(Block block) {
        if (block == null) return false;
        if (block == flower) return true;
        for (Predicate<Block> matcher : FLOWERS) if (matcher.test(block)) return true;
        return false;
    }

    public static boolean isHabitat(BiomeGenBase biome) {
        return biome != null
            && (biome != BiomeGenBase.sky && BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.END)
                || HABITATS.stream()
                    .anyMatch(p -> p.test(biome)));
    }

    private EndergradeRegistry() {}
}
