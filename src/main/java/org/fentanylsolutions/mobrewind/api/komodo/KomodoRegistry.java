package org.fentanylsolutions.mobrewind.api.komodo;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

public final class KomodoRegistry {

    private static final List<Predicate<ItemStack>> TAME = new CopyOnWriteArrayList<>(),
        BREED = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> PREY = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final Set<String> SOURCE_PREY = new HashSet<>(
        Arrays.asList(
            "mobrewind.capuchin_monkey",
            "mobrewind.crow",
            "mobrewind.emu",
            "mobrewind.gazelle",
            "mobrewind.mungus",
            "mobrewind.platypus",
            "mobrewind.roadrunner",
            "mobrewind.seal",
            "mobrewind.shoebill",
            "mobrewind.tasmanian_devil",
            "mobrewind.toucan",
            "mobrewind.maned_wolf",
            "mobrewind.jerboa",
            "mobrewind.blue_jay",
            "mobrewind.kangaroo",
            "mobrewind.gelada_monkey",
            "etfuturum.rabbit",
            "etfuturum.fox"));

    public static void registerTamingFood(Predicate<ItemStack> p) {
        TAME.add(Objects.requireNonNull(p));
    }

    public static void registerBreedingFood(Predicate<ItemStack> p) {
        BREED.add(Objects.requireNonNull(p));
    }

    public static void registerPrey(Predicate<EntityLivingBase> p) {
        PREY.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static boolean isTamingFood(ItemStack s) {
        if (s == null || s.stackSize <= 0) return false;
        if (s.getItem() == Items.rotten_flesh) return true;
        for (Predicate<ItemStack> p : TAME) if (p.test(s)) return true;
        return false;
    }

    public static boolean isBreedingFood(ItemStack s) {
        if (s == null || s.stackSize <= 0) return false;
        if (s.getItem() == Items.rotten_flesh) return true;
        for (Predicate<ItemStack> p : BREED) if (p.test(s)) return true;
        return false;
    }

    public static boolean isDroppedFood(ItemStack s) {
        return s != null
            && (isTamingFood(s) || s.getItem() instanceof ItemFood && ((ItemFood) s.getItem()).isWolfsFavoriteMeat());
    }

    public static boolean isPrey(EntityLivingBase e) {
        if (e instanceof EntityCow || e instanceof EntityPig
            || e instanceof EntitySheep
            || e instanceof EntityChicken
            || e instanceof EntityHorse
            || e instanceof EntityOcelot
            || e instanceof EntityWolf
            || e instanceof EntityVillager
            || SOURCE_PREY.contains(EntityList.getEntityString(e))) return true;
        for (Predicate<EntityLivingBase> p : PREY) if (p.test(e)) return true;
        return false;
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        if (BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.JUNGLE)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.DENSE)) return true;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        return false;
    }

    public static boolean isSpawnSubstrate(Block b) {
        return org.fentanylsolutions.mobrewind.api.rattlesnake.RattlesnakeRegistry.isSubstrate(b);
    }

    private KomodoRegistry() {}
}
