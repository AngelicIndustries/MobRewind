package org.fentanylsolutions.mobrewind.api.baldeagle;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Exact prey/food identities, with explicit providers for absent modern fish and biomes. */
public final class BaldEagleRegistry {

    private static final List<Predicate<EntityLivingBase>> PREY = new CopyOnWriteArrayList<>(),
        FISH = new CopyOnWriteArrayList<>();
    private static final List<Predicate<ItemStack>> FOOD = new CopyOnWriteArrayList<>(),
        TAME = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();

    public static void registerPrey(Predicate<EntityLivingBase> p) {
        PREY.add(Objects.requireNonNull(p));
    }

    public static void registerFish(Predicate<EntityLivingBase> p) {
        FISH.add(Objects.requireNonNull(p));
    }

    public static void registerFood(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void registerTameable(Predicate<ItemStack> p) {
        TAME.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    private static <T> boolean matches(List<Predicate<T>> ps, T v) {
        for (Predicate<T> p : ps) if (p.test(v)) return true;
        return false;
    }

    public static boolean prey(EntityLivingBase e) {
        return e != null && (e instanceof EntityRaccoon || matches(PREY, e));
    }

    public static boolean fish(EntityLivingBase e) {
        return e != null && matches(FISH, e);
    }

    public static boolean food(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() == Items.fish || s.getItem() == Items.cooked_fished
                || s.getItem() == ModItems.BLOBFISH
                || matches(FOOD, s));
    }

    public static boolean tameable(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == ModItems.FISH_OIL || matches(TAME, s));
    }

    public static boolean habitat(BiomeGenBase b) {
        return b != null && (matches(HABITATS, b) || b == BiomeGenBase.extremeHillsPlus
            || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.HILLS)
                && BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.CONIFEROUS)
                && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
                && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END));
    }

    private BaldEagleRegistry() {}
}
