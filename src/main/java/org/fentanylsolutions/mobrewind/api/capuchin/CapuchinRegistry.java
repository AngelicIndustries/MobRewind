package org.fentanylsolutions.mobrewind.api.capuchin;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.oredict.OreDictionary;

import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Exact source tag counterparts plus late-bound addon entries. No dependency on client classes. */
public final class CapuchinRegistry {

    private static final List<Predicate<ItemStack>> TAME = new CopyOnWriteArrayList<>(),
        BREED = new CopyOnWriteArrayList<>(), FOOD = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITAT = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Block>> SUBSTRATE = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Entity>> DART_TARGET = new CopyOnWriteArrayList<>();

    public static void registerTamingFood(Predicate<ItemStack> p) {
        TAME.add(Objects.requireNonNull(p));
    }

    public static void registerBreedingFood(Predicate<ItemStack> p) {
        BREED.add(Objects.requireNonNull(p));
    }

    public static void registerDroppedFood(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITAT.add(Objects.requireNonNull(p));
    }

    public static void registerSpawnSubstrate(Predicate<Block> p) {
        SUBSTRATE.add(Objects.requireNonNull(p));
    }

    public static void registerDartTarget(Predicate<Entity> p) {
        DART_TARGET.add(Objects.requireNonNull(p));
    }

    private static boolean ore(ItemStack s, String wanted) {
        for (int id : OreDictionary.getOreIDs(s)) if (OreDictionary.getOreName(id)
            .equals(wanted)) return true;
        return false;
    }

    public static boolean isBanana(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() == ModItems.BANANA || ore(s, "cropBanana") || ore(s, "fruitBanana"));
    }

    public static boolean isTamingFood(ItemStack s) {
        if (s == null || s.stackSize <= 0) return false;
        if (isBanana(s)) return true;
        for (Predicate<ItemStack> p : TAME) if (p.test(s)) return true;
        return false;
    }

    public static boolean isBreedingFood(ItemStack s) {
        if (s == null || s.stackSize <= 0) return false;
        if (s.getItem() == ModItems.MAGGOT || s.getItem() == ModItems.MOSQUITO_LARVA) return true;
        for (Predicate<ItemStack> p : BREED) if (p.test(s)) return true;
        return false;
    }

    public static boolean isDroppedFood(ItemStack s) {
        if (s == null || s.stackSize <= 0) return false;
        if (isTamingFood(s) || isBreedingFood(s)
            || s.getItem() == Items.egg
            || ore(s, "listAllegg")
            || ore(s, "foodEgg")) return true;
        for (Predicate<ItemStack> p : FOOD) if (p.test(s)) return true;
        return false;
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        String name = b.biomeName.toLowerCase(java.util.Locale.ROOT);
        if (BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.JUNGLE) && !name.contains("bamboo")
            || name.contains("mangrove")) return true;
        for (Predicate<BiomeGenBase> p : HABITAT) if (p.test(b)) return true;
        return false;
    }

    public static boolean isSpawnSubstrate(Block b) {
        if (b == Blocks.air || b == Blocks.grass
            || b == Blocks.log
            || b == Blocks.log2
            || b == Blocks.leaves
            || b == Blocks.leaves2) return true;
        for (Predicate<Block> p : SUBSTRATE) if (p.test(b)) return true;
        return false;
    }

    public static boolean isDartTarget(Entity e) {
        String name = EntityList.getEntityString(e);
        if (name != null && name.contains("balloom")) return true;
        for (Predicate<Entity> p : DART_TARGET) if (p.test(e)) return true;
        return false;
    }

    private CapuchinRegistry() {}
}
