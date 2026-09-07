package org.fentanylsolutions.mobrewind.api.cachalot;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.oredict.OreDictionary;

import org.fentanylsolutions.mobrewind.api.orca.OrcaBreakableRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale;

/** Exact prey/habitat/block tags. Future giant squid capture integrates through its real entity contract. */
public final class CachalotRegistry {

    public interface Capturable {

        boolean accepts(EntityLivingBase squid);

        /** Return true when the real squid releases itself; called only after the whale permission checks. */
        boolean tickCaptured(EntityLivingBase squid, EntityCachalotWhale whale);
    }

    public interface Breakable {

        boolean matches(World world, int x, int y, int z);
    }

    private static final List<Predicate<EntityLivingBase>> PREY = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>(),
        BEACHES = new CopyOnWriteArrayList<>();
    private static final List<Predicate<ItemStack>> FOOD = new CopyOnWriteArrayList<>();
    private static final List<Capturable> CAPTURES = new CopyOnWriteArrayList<>();
    private static final List<Breakable> BLOCKS = new CopyOnWriteArrayList<>();

    public static void registerPrey(Predicate<EntityLivingBase> p) {
        PREY.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerBeach(Predicate<BiomeGenBase> p) {
        BEACHES.add(Objects.requireNonNull(p));
    }

    public static void registerBreedingFood(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void registerCapturable(Capturable p) {
        CAPTURES.add(Objects.requireNonNull(p));
    }

    public static void registerBreakable(Breakable p) {
        BLOCKS.add(Objects.requireNonNull(p));
    }

    private static <T> boolean any(List<Predicate<T>> list, T v) {
        for (Predicate<T> p : list) if (p.test(v)) return true;
        return false;
    }

    public static boolean prey(EntityLivingBase v) {
        return v != null && v.isEntityAlive() && (v instanceof EntitySquid || any(PREY, v));
    }

    public static Capturable capture(EntityLivingBase v) {
        for (Capturable c : CAPTURES) if (c.accepts(v)) return c;
        return null;
    }

    public static boolean food(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == Items.wheat || any(FOOD, s));
    }

    public static boolean habitat(BiomeGenBase b) {
        return b != null && (b == BiomeGenBase.deepOcean || b == BiomeGenBase.frozenOcean
            || any(HABITATS, b)
            || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.OCEAN)
                && BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.COLD));
    }

    public static boolean beach(BiomeGenBase b) {
        return b != null && (b == BiomeGenBase.beach || b == BiomeGenBase.coldBeach
            || b == BiomeGenBase.stoneBeach
            || any(BEACHES, b));
    }

    private static boolean ore(ItemStack s, String name) {
        for (int id : OreDictionary.getOreIDs(s)) if (name.equals(OreDictionary.getOreName(id))) return true;
        return false;
    }

    public static boolean breakable(World w, int x, int y, int z, boolean charging) {
        if (OrcaBreakableRegistry.isBreakable(w, x, y, z)) return true;
        if (!charging) return false;
        Block b = w.getBlock(x, y, z);
        if (b == Blocks.planks || b == Blocks.log
            || b == Blocks.log2
            || b == Blocks.wool
            || b == Blocks.wooden_slab
            || b == Blocks.double_wooden_slab
            || b == Blocks.oak_stairs
            || b == Blocks.spruce_stairs
            || b == Blocks.birch_stairs
            || b == Blocks.jungle_stairs
            || b == Blocks.acacia_stairs
            || b == Blocks.dark_oak_stairs) return true;
        ItemStack s = new ItemStack(b, 1, w.getBlockMetadata(x, y, z));
        if (s.getItem() != null
            && (ore(s, "plankWood") || ore(s, "logWood") || ore(s, "slabWood") || ore(s, "stairWood"))) return true;
        for (Breakable p : BLOCKS) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    private CachalotRegistry() {}
}
