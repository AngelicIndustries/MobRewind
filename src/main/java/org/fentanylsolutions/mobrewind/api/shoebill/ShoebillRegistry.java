package org.fentanylsolutions.mobrewind.api.shoebill;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;

/** Exact identity/tag hooks. Missing Terrapin and turtle providers are not substituted with other reptiles. */
public final class ShoebillRegistry {

    private static final List<Predicate<ItemStack>> FOOD = new ArrayList<>(), LUCK = new ArrayList<>(),
        LURE = new ArrayList<>();
    private static final List<Predicate<EntityLivingBase>> FISH = new ArrayList<>(), BABY_REPTILE = new ArrayList<>(),
        TERRAPIN = new ArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITAT = new ArrayList<>();
    private static String eatingSound;

    public static void registerFood(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void registerLuckFood(Predicate<ItemStack> p) {
        LUCK.add(Objects.requireNonNull(p));
    }

    public static void registerLureFood(Predicate<ItemStack> p) {
        LURE.add(Objects.requireNonNull(p));
    }

    public static void registerFish(Predicate<EntityLivingBase> p) {
        FISH.add(Objects.requireNonNull(p));
    }

    public static void registerBabyReptile(Predicate<EntityLivingBase> p) {
        BABY_REPTILE.add(Objects.requireNonNull(p));
    }

    public static void registerTerrapin(Predicate<EntityLivingBase> p) {
        TERRAPIN.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITAT.add(Objects.requireNonNull(p));
    }

    public static void registerEatingSound(String key) {
        eatingSound = Objects.requireNonNull(key);
    }

    public static String eatingSound() {
        return eatingSound;
    }

    public static boolean isFood(ItemStack s) {
        return valid(s) && (s.getItem() == Items.fish && s.getItemDamage() >= 0 && s.getItemDamage() <= 3
            || s.getItem() == Items.cooked_fished && s.getItemDamage() >= 0 && s.getItemDamage() <= 1
            || matches(FOOD, s));
    }

    public static boolean isLuck(ItemStack s) {
        return valid(s) && matches(LUCK, s);
    }

    public static boolean isLure(ItemStack s) {
        return valid(s) && (s.getItem() == Item.getItemFromBlock(ModBlocks.CROCODILE_EGG) || matches(LURE, s));
    }

    public static boolean isFish(EntityLivingBase e) {
        return e instanceof EntityBlobfish || matches(FISH, e);
    }

    public static int preyRank(EntityLivingBase e) {
        if (isFish(e)) return 1;
        if (e.isChild() && (e instanceof EntityCrocodile || matches(BABY_REPTILE, e))) return 2;
        return matches(TERRAPIN, e) ? 3 : 0;
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        return matches(HABITAT, b) || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.SWAMP)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END)
            && !b.biomeName.toLowerCase(Locale.ROOT)
                .contains("mangrove");
    }

    private static boolean valid(ItemStack s) {
        return s != null && s.stackSize > 0;
    }

    private static <T> boolean matches(List<Predicate<T>> list, T value) {
        for (Predicate<T> p : list) if (p.test(value)) return true;
        return false;
    }

    private ShoebillRegistry() {}
}
