package org.fentanylsolutions.mobrewind.api.tasmanian;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenForest;
import net.minecraft.world.biome.BiomeGenMutated;

/** Exact temperate forests, meat/howl food and rabbit providers; never generic edible/prey substitutes. */
public final class TasmanianRegistry {

    public interface SpawnBase {

        boolean matches(World world, int x, int y, int z);
    }

    private static final List<Predicate<ItemStack>> MEAT = new CopyOnWriteArrayList<>(),
        HOWL = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> RABBITS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<SpawnBase> BASES = new CopyOnWriteArrayList<>();

    public static void registerMeat(Predicate<ItemStack> p) {
        MEAT.add(Objects.requireNonNull(p));
    }

    public static void registerHowlingFood(Predicate<ItemStack> p) {
        HOWL.add(Objects.requireNonNull(p));
    }

    public static void registerRabbit(Predicate<EntityLivingBase> p) {
        RABBITS.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerSpawnBase(SpawnBase p) {
        BASES.add(Objects.requireNonNull(p));
    }

    private static <T> boolean any(List<Predicate<T>> list, T value) {
        for (Predicate<T> p : list) if (p.test(value)) return true;
        return false;
    }

    public static boolean meat(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() instanceof ItemFood && ((ItemFood) s.getItem()).isWolfsFavoriteMeat() || any(MEAT, s));
    }

    public static boolean howl(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == Items.rotten_flesh || any(HOWL, s));
    }

    public static boolean breeding(ItemStack s) {
        return meat(s) && !howl(s);
    }

    public static boolean dropped(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == Items.bone || meat(s));
    }

    public static boolean prey(EntityLivingBase e) {
        return e != null && e.isEntityAlive()
            && (e instanceof EntityChicken || any(RABBITS, e)
                || cpw.mods.fml.common.Loader.isModLoaded("etfuturum") && RabbitProvider.matches(e));
    }

    public static boolean habitat(BiomeGenBase b) {
        if (b == null) return false;
        return any(HABITATS, b) || b == BiomeGenBase.forest
            || b == BiomeGenBase.forestHills
            || b == BiomeGenBase.birchForest
            || b == BiomeGenBase.birchForestHills
            || b == BiomeGenBase.roofedForest
            || b.getClass() == BiomeGenForest.class
            || b instanceof BiomeGenMutated && b.getBiomeClass() == BiomeGenForest.class;
    }

    public static boolean spawnBase(World w, int x, int y, int z) {
        if (w.getBlock(x, y, z) == Blocks.grass) return true;
        for (SpawnBase p : BASES) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    private static final class RabbitProvider {

        private static boolean matches(EntityLivingBase e) {
            return e instanceof ganymedes01.etfuturum.entities.EntityRabbit;
        }
    }

    private TasmanianRegistry() {}
}
