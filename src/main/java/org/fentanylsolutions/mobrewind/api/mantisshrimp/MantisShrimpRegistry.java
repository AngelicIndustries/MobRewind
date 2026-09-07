package org.fentanylsolutions.mobrewind.api.mantisshrimp;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.oredict.OreDictionary;

import org.fentanylsolutions.mobrewind.common.entity.EntityLobster;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Exact identity hooks for content absent from vanilla 1.7; no surrogate rice, coral or mangrove. */
public final class MantisShrimpRegistry {

    public interface SpawnBase {

        boolean matches(World world, int x, int y, int z);
    }

    private static final List<Predicate<ItemStack>> RICE = new CopyOnWriteArrayList<>(),
        FISH = new CopyOnWriteArrayList<>(), TAME = new CopyOnWriteArrayList<>(), BREED = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> PREY = new CopyOnWriteArrayList<>(),
        FISH_ENTITIES = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> MANGROVE = new CopyOnWriteArrayList<>(),
        HABITATS = new CopyOnWriteArrayList<>();
    private static final List<SpawnBase> BASES = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Block>> CAMPFIRES = new CopyOnWriteArrayList<>();

    public static void registerCampfire(Predicate<Block> p) {
        CAMPFIRES.add(Objects.requireNonNull(p));
    }

    public static void unregisterCampfire(Predicate<Block> p) {
        CAMPFIRES.remove(p);
    }

    public static boolean campfire(Block b) {
        return b != null && matches(CAMPFIRES, b);
    }

    public static void registerRice(Predicate<ItemStack> p) {
        RICE.add(Objects.requireNonNull(p));
    }

    public static void unregisterRice(Predicate<ItemStack> p) {
        RICE.remove(p);
    }

    public static void registerFish(Predicate<ItemStack> p) {
        FISH.add(Objects.requireNonNull(p));
    }

    public static void registerTamingFood(Predicate<ItemStack> p) {
        TAME.add(Objects.requireNonNull(p));
    }

    public static void registerBreedingFood(Predicate<ItemStack> p) {
        BREED.add(Objects.requireNonNull(p));
    }

    public static void registerPrey(Predicate<EntityLivingBase> p) {
        PREY.add(Objects.requireNonNull(p));
    }

    public static void registerFishEntity(Predicate<EntityLivingBase> p) {
        FISH_ENTITIES.add(Objects.requireNonNull(p));
    }

    public static void registerMangrove(Predicate<BiomeGenBase> p) {
        MANGROVE.add(Objects.requireNonNull(p));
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

    public static boolean rice(ItemStack s) {
        if (s == null || s.stackSize <= 0) return false;
        if (matches(RICE, s)) return true;
        // Unregistered provider objects cannot have a production ore identity.
        if (net.minecraft.item.Item.getIdFromItem(s.getItem()) < 0) return false;
        for (int id : OreDictionary.getOreIDs(s)) if ("cropRice".equals(OreDictionary.getOreName(id))) return true;
        return false;
    }

    public static boolean fish(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() == Items.fish || s.getItem() == Items.cooked_fished || matches(FISH, s));
    }

    public static boolean tame(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() == Items.fish && s.getItemDamage() == 2 || matches(TAME, s));
    }

    public static boolean breed(ItemStack s) {
        return s != null && s.stackSize > 0
            && (s.getItem() == ModItems.LOBSTER_TAIL || s.getItem() == ModItems.COOKED_LOBSTER_TAIL
                || matches(BREED, s));
    }

    public static boolean prey(EntityLivingBase e) {
        return e instanceof EntitySquid || e instanceof EntityLobster
            || e instanceof ganymedes01.etfuturum.entities.EntityShulker
            || matches(PREY, e);
    }

    public static boolean fishEntity(EntityLivingBase e) {
        return matches(FISH_ENTITIES, e);
    }

    public static boolean mangrove(BiomeGenBase b) {
        return b != null && matches(MANGROVE, b);
    }

    public static boolean habitat(BiomeGenBase b) {
        return b != null && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END)
            && (mangrove(b) || matches(HABITATS, b)
                || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.OCEAN)
                    && BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.HOT));
    }

    public static boolean spawnBase(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (ganymedes01.etfuturum.configuration.configs.ConfigBlocksItems.enableMud
            && b == ganymedes01.etfuturum.ModBlocks.MUD.get()
            || ganymedes01.etfuturum.configuration.configs.ConfigExperiments.enableMangroveBlocks
                && b == ganymedes01.etfuturum.ModBlocks.MUDDY_MANGROVE_ROOTS.get())
            return true;
        for (SpawnBase p : BASES) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    private MantisShrimpRegistry() {}
}
