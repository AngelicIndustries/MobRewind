package org.fentanylsolutions.mobrewind.api.tiger;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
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
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.common.entity.EntityCapuchinMonkey;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrow;
import org.fentanylsolutions.mobrewind.common.entity.EntityEmu;
import org.fentanylsolutions.mobrewind.common.entity.EntityGazelle;
import org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo;
import org.fentanylsolutions.mobrewind.common.entity.EntityMoose;
import org.fentanylsolutions.mobrewind.common.entity.EntityMungus;
import org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus;
import org.fentanylsolutions.mobrewind.common.entity.EntityRoadrunner;
import org.fentanylsolutions.mobrewind.common.entity.EntitySeal;
import org.fentanylsolutions.mobrewind.common.entity.EntityShoebill;
import org.fentanylsolutions.mobrewind.common.entity.EntityTasmanianDevil;
import org.fentanylsolutions.mobrewind.common.entity.EntityTiger;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Exact source tags and opt-in absent-version identities, never all animals or all jungles. */
public final class TigerRegistry {

    private static final List<Predicate<ItemStack>> MEAT = new CopyOnWriteArrayList<>(),
        BREED = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> PREY = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Block>> BAMBOO = new CopyOnWriteArrayList<>();

    public static void registerMeat(Predicate<ItemStack> p) {
        MEAT.add(Objects.requireNonNull(p));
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

    public static void registerBamboo(Predicate<Block> p) {
        BAMBOO.add(Objects.requireNonNull(p));
    }

    private static <T> boolean any(List<Predicate<T>> ps, T value) {
        for (Predicate<T> p : ps) if (p.test(value)) return true;
        return false;
    }

    public static boolean meat(ItemStack s) {
        return s != null && s.stackSize > 0
            && s.getItem() != Items.rotten_flesh
            && (s.getItem() instanceof ItemFood && ((ItemFood) s.getItem()).isWolfsFavoriteMeat() || any(MEAT, s));
    }

    public static boolean breeding(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == ModItems.ACACIA_BLOSSOM || any(BREED, s));
    }

    public static float blessingChance(ItemStack s) {
        return s.getItem() == Items.porkchop || s.getItem() == Items.cooked_porkchop ? .4F
            : s.getItem() == Items.chicken || s.getItem() == Items.cooked_chicken ? .3F : .1F;
    }

    public static double whiteChance(boolean a, boolean b) {
        return a && b ? .8 : a != b ? .4 : .1;
    }

    public static boolean bamboo(Block b) {
        return any(BAMBOO, b);
    }

    public static boolean habitat(BiomeGenBase b) {
        return b != null && any(HABITATS, b);
    }

    public static boolean prey(EntityLivingBase e) {
        return e != null && e.isEntityAlive()
            && (e instanceof EntityChicken || e instanceof EntityCow
                || e instanceof EntityHorse
                || e instanceof EntityOcelot
                || e instanceof EntityPig
                || e instanceof EntitySheep
                || e instanceof EntityWolf
                || e instanceof EntityVillager
                || e instanceof EntityCapuchinMonkey
                || e instanceof EntityCrow
                || e instanceof EntityEmu
                || e instanceof EntityGazelle
                || e instanceof EntityMungus
                || e instanceof EntityPlatypus
                || e instanceof EntityRoadrunner
                || e instanceof EntitySeal
                || e instanceof EntityShoebill
                || e instanceof EntityTasmanianDevil
                || e instanceof EntityKangaroo
                || e instanceof EntityMoose
                || any(PREY, e));
    }

    public static boolean permit(TigerActionEvent.Kind k, EntityTiger a, Entity subject, ItemStack s) {
        return !MinecraftForge.EVENT_BUS.post(new TigerActionEvent(k, a, subject, s));
    }

    private TigerRegistry() {}
}
