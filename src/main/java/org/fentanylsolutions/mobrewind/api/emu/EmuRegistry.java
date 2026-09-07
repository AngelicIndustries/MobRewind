package org.fentanylsolutions.mobrewind.api.emu;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenMesa;
import net.minecraft.world.biome.BiomeGenSavanna;

/** Exact source tags/provider identities. No generic hot/dry or ranged-mob substitutions. */
public final class EmuRegistry {

    public interface SpawnBase {

        boolean matches(World w, int x, int y, int z);
    }

    private static final List<SpawnBase> BASES = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<EntityLivingBase>> PILLAGERS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<ItemStack>> FOODS = new CopyOnWriteArrayList<>();

    public static void registerSpawnBase(SpawnBase p) {
        BASES.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerPillager(Predicate<EntityLivingBase> p) {
        PILLAGERS.add(Objects.requireNonNull(p));
    }

    public static void registerFood(Predicate<ItemStack> p) {
        FOODS.add(Objects.requireNonNull(p));
    }

    private static <T> boolean any(List<Predicate<T>> ps, T value) {
        for (Predicate<T> p : ps) if (p.test(value)) return true;
        return false;
    }

    public static boolean isFood(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == Items.wheat || any(FOODS, s));
    }

    public static boolean isSkeleton(EntityLivingBase e) {
        return e instanceof EntitySkeleton;
    }

    public static boolean isPillager(EntityLivingBase e) {
        return any(PILLAGERS, e);
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        if (b instanceof BiomeGenMesa || b instanceof BiomeGenSavanna || any(HABITATS, b)) return true;
        // BOP replaces these canonical objects with unrelated subclasses. Their registered identities stay exact.
        if (b == BiomeGenBase.savanna || b == BiomeGenBase.savannaPlateau
            || b == BiomeGenBase.mesa
            || b == BiomeGenBase.mesaPlateau
            || b == BiomeGenBase.mesaPlateau_F) return true;
        // Native mutations expose their base class. Never infer a parent from numeric IDs in an extended registry.
        if (!(b instanceof net.minecraft.world.biome.BiomeGenMutated)) return false;
        return BiomeGenMesa.class.isAssignableFrom(b.getBiomeClass())
            || BiomeGenSavanna.class.isAssignableFrom(b.getBiomeClass())
            || BiomeGenBase.savanna != null && BiomeGenBase.savanna.getBiomeClass()
                .isAssignableFrom(b.getBiomeClass())
            || BiomeGenBase.mesa != null && BiomeGenBase.mesa.getBiomeClass()
                .isAssignableFrom(b.getBiomeClass());
    }

    public static boolean isSpawnBase(World w, int x, int y, int z) {
        net.minecraft.block.Block b = w.getBlock(x, y, z);
        if (b == Blocks.stone || b == Blocks.dirt
            || b == Blocks.grass
            || b == Blocks.mycelium
            || b == Blocks.sand
            || b == Blocks.gravel
            || b == Blocks.hardened_clay
            || b == Blocks.stained_hardened_clay) return true;
        for (SpawnBase p : BASES) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    private EmuRegistry() {}
}
