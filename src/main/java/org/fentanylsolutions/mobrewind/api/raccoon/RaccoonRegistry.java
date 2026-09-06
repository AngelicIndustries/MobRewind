package org.fentanylsolutions.mobrewind.api.raccoon;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.Entity;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.oredict.OreDictionary;

import org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon;

/** Source food tags and explicit hooks for future Blue Jays and exact modern-content providers. */
public final class RaccoonRegistry {

    private static final List<Predicate<ItemStack>> FOOD = new CopyOnWriteArrayList<>(),
        BREED = new CopyOnWriteArrayList<>(), TAME = new CopyOnWriteArrayList<>(),
        DISSOLVE = new CopyOnWriteArrayList<>(), TEAM = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITAT = new CopyOnWriteArrayList<>();
    private static final List<BirdPartner> BIRDS = new CopyOnWriteArrayList<>();
    private static final List<TurtleEggProvider> EGGS = new CopyOnWriteArrayList<>();

    public interface TurtleEggProvider {

        boolean matches(net.minecraft.world.World world, int x, int y, int z);

        /** Exact provider sounds, or null when not supplied. */
        String progressSound();

        String breakSound();
    }

    public static void registerTurtleEggs(TurtleEggProvider provider) {
        EGGS.add(Objects.requireNonNull(provider));
    }

    public static boolean hasTurtleEggProvider() {
        return !EGGS.isEmpty();
    }

    public static void unregisterTurtleEggs(TurtleEggProvider provider) {
        EGGS.remove(provider);
    }

    public static TurtleEggProvider turtleEggs(net.minecraft.world.World world, int x, int y, int z) {
        for (TurtleEggProvider provider : EGGS) if (provider.matches(world, x, y, z)) return provider;
        return null;
    }

    public interface BirdPartner {

        boolean isBonded(Entity bird, EntityRaccoon raccoon);

        /** Mutate only matching, recently fed birds belonging to this feeder; return whether anything bonded. */
        boolean bondNearby(EntityRaccoon raccoon, UUID feeder);
    }

    public static void registerFood(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void registerBreedingFood(Predicate<ItemStack> p) {
        BREED.add(Objects.requireNonNull(p));
    }

    public static void registerTamingFood(Predicate<ItemStack> p) {
        TAME.add(Objects.requireNonNull(p));
    }

    public static void registerDissolvingFood(Predicate<ItemStack> p) {
        DISSOLVE.add(Objects.requireNonNull(p));
    }

    public static void registerTeamingFood(Predicate<ItemStack> p) {
        TEAM.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITAT.add(Objects.requireNonNull(p));
    }

    public static void registerBirdPartner(BirdPartner p) {
        BIRDS.add(Objects.requireNonNull(p));
    }

    private static boolean matches(ItemStack s, List<Predicate<ItemStack>> predicates) {
        if (s == null || s.stackSize <= 0) return false;
        for (Predicate<ItemStack> p : predicates) if (p.test(s)) return true;
        return false;
    }

    private static boolean egg(ItemStack s) {
        if (s.getItem() == Items.egg) return true;
        for (int id : OreDictionary.getOreIDs(s)) {
            String name = OreDictionary.getOreName(id);
            if (name.equals("listAllegg") || name.equals("foodEgg")) return true;
        }
        return false;
    }

    public static boolean isFood(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() instanceof ItemFood || egg(s) || s.getItem() == Items.sugar || matches(s, FOOD));
    }

    public static boolean isBreedingFood(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == Items.bread || matches(s, BREED));
    }

    public static boolean isTamingFood(ItemStack s) {
        return s != null && s.stackSize > 0 && (egg(s) || matches(s, TAME));
    }

    public static boolean dissolves(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == Items.sugar || matches(s, DISSOLVE));
    }

    public static boolean isTeamingFood(ItemStack s) {
        return matches(s, TEAM);
    }

    public static boolean bondNearby(EntityRaccoon raccoon, UUID feeder) {
        boolean bonded = false;
        for (BirdPartner p : BIRDS) bonded |= p.bondNearby(raccoon, feeder);
        return bonded;
    }

    public static boolean isBonded(Entity bird, EntityRaccoon raccoon) {
        for (BirdPartner p : BIRDS) if (p.isBonded(bird, raccoon)) return true;
        return false;
    }

    public static boolean isHabitat(BiomeGenBase biome) {
        if (biome == null) return false;
        for (Predicate<BiomeGenBase> p : HABITAT) if (p.test(biome)) return true;
        if (BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.NETHER)
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.END)) return false;
        return BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.FOREST)
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.CONIFEROUS)
            || BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.PLAINS)
                && !BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.SAVANNA);
    }

    private RaccoonRegistry() {}
}
