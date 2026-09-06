package org.fentanylsolutions.mobrewind.api.cockroach;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;

import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

/** Additive exact food and habitat predicates. Register during initialization. */
public final class CockroachRegistry {

    private static final List<Predicate<ItemStack>> BREED = new ArrayList<>(), CALM = new ArrayList<>(),
        FOOD = new ArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITAT = new ArrayList<>();

    public static void addBreedable(Predicate<ItemStack> p) {
        BREED.add(Objects.requireNonNull(p));
    }

    public static void addFoodstuff(Predicate<ItemStack> p) {
        CALM.add(Objects.requireNonNull(p));
    }

    public static void addDroppedFood(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void addHabitat(Predicate<BiomeGenBase> p) {
        HABITAT.add(Objects.requireNonNull(p));
    }

    private static boolean matches(List<Predicate<ItemStack>> predicates, ItemStack s) {
        for (Predicate<ItemStack> p : predicates) if (p.test(s)) return true;
        return false;
    }

    public static boolean isBreedable(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == Items.sugar || matches(BREED, s));
    }

    public static boolean isFoodstuff(ItemStack s) {
        return isBreedable(s) || s != null && s.stackSize > 0 && (s.getItem() == Items.bread || matches(CALM, s));
    }

    public static boolean isDroppedFood(ItemStack s) {
        return isBreedable(s) || s != null && s.stackSize > 0 && (s.getItem() instanceof ItemFood || matches(FOOD, s));
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        for (Predicate<BiomeGenBase> p : HABITAT) if (p.test(b)) return true;
        return !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.OCEAN)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.MUSHROOM)
            && !b.biomeName.toLowerCase(Locale.ROOT)
                .contains("deep dark");
    }

    private CockroachRegistry() {}
}
