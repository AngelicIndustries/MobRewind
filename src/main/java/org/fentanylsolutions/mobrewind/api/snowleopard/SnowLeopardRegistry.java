package org.fentanylsolutions.mobrewind.api.snowleopard;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import org.fentanylsolutions.mobrewind.common.entity.EntityCapuchinMonkey;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Exact source food/prey/base identities with opt-in modern providers. */
public final class SnowLeopardRegistry {

    public interface SpawnBase {

        boolean matches(World w, int x, int y, int z);
    }

    private static final List<Predicate<ItemStack>> MEATS = new CopyOnWriteArrayList<>(),
        BREEDING = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> PREY = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<SpawnBase> BASES = new CopyOnWriteArrayList<>();

    public static void registerMeat(Predicate<ItemStack> p) {
        MEATS.add(Objects.requireNonNull(p));
    }

    public static void registerBreedingFood(Predicate<ItemStack> p) {
        BREEDING.add(Objects.requireNonNull(p));
    }

    public static void registerPrey(Predicate<EntityLivingBase> p) {
        PREY.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerSpawnBase(SpawnBase p) {
        BASES.add(Objects.requireNonNull(p));
    }

    private static <T> boolean matches(List<Predicate<T>> ps, T value) {
        for (Predicate<T> p : ps) if (p.test(value)) return true;
        return false;
    }

    public static boolean isMeat(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() instanceof ItemFood && ((ItemFood) s.getItem()).isWolfsFavoriteMeat() || matches(MEATS, s));
    }

    public static boolean isBreeding(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() == ModItems.MOOSE_RIBS || s.getItem() == ModItems.COOKED_MOOSE_RIBS
                || matches(BREEDING, s));
    }

    public static boolean isPrey(EntityLivingBase e) {
        return e.getClass() == EntityCow.class || e instanceof EntityChicken
            || e instanceof EntityPig
            || e instanceof EntitySheep
            || e instanceof EntityHorse && ((EntityHorse) e).getHorseType() <= 2
            || e instanceof EntityCapuchinMonkey
            || matches(PREY, e);
    }

    public static boolean isHabitat(BiomeGenBase b) {
        return b != null && (matches(HABITATS, b) || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.SNOWY)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END));
    }

    public static boolean isSpawnBase(World w, int x, int y, int z) {
        net.minecraft.block.Block b = w.getBlock(x, y, z);
        if (b == Blocks.stone || b == Blocks.dirt || b == Blocks.grass) return true;
        for (SpawnBase p : BASES) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    private SnowLeopardRegistry() {}
}
