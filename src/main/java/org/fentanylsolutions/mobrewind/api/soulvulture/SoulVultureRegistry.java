package org.fentanylsolutions.mobrewind.api.soulvulture;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

/** Exact tag/modern identity adapters. Pig zombies and generic Nether biomes are not substitutes. */
public final class SoulVultureRegistry {

    public interface Location {

        boolean matches(World world, int x, int y, int z);
    }

    private static final List<Location> PERCHES = new CopyOnWriteArrayList<>(), BASES = new CopyOnWriteArrayList<>(),
        FOSSILS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Entity>> PIGLINS = new CopyOnWriteArrayList<>(),
        VILLAGERS = new CopyOnWriteArrayList<>();

    public static void registerPerch(Location p) {
        PERCHES.add(Objects.requireNonNull(p));
    }

    public static void registerSpawnBase(Location p) {
        BASES.add(Objects.requireNonNull(p));
    }

    public static void registerFossil(Location p) {
        FOSSILS.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerPiglin(Predicate<Entity> p) {
        PIGLINS.add(Objects.requireNonNull(p));
    }

    public static void registerVillager(Predicate<Entity> p) {
        VILLAGERS.add(Objects.requireNonNull(p));
    }

    private static boolean matches(List<Location> ps, World w, int x, int y, int z) {
        for (Location p : ps) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    public static boolean isPerch(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        return b == Blocks.log || b == Blocks.log2 || b.isWood(w, x, y, z) || matches(PERCHES, w, x, y, z);
    }

    public static boolean isSpawnBase(World w, int x, int y, int z) {
        return isPerch(w, x, y, z) || w.getBlock(x, y, z) == Blocks.soul_sand || matches(BASES, w, x, y, z);
    }

    public static boolean isFossil(World w, int x, int y, int z) {
        return matches(FOSSILS, w, x, y, z);
    }

    public static boolean isHabitat(BiomeGenBase b) {
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        return false;
    }

    public static boolean isPiglin(Entity e) {
        for (Predicate<Entity> p : PIGLINS) if (p.test(e)) return true;
        return false;
    }

    public static boolean isVillager(Entity e) {
        if (e instanceof EntityVillager) return true;
        for (Predicate<Entity> p : VILLAGERS) if (p.test(e)) return true;
        return false;
    }

    private SoulVultureRegistry() {}
}
