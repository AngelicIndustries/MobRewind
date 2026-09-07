package org.fentanylsolutions.mobrewind.api.snappingturtle;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

/** Exact source identities; absent vanilla seagrass/helmet integrations never become surrogate items. */
public final class SnappingTurtleRegistry {

    public interface SpawnBase {

        boolean matches(World world, int x, int y, int z);
    }

    private static final List<Predicate<ItemStack>> COD = new CopyOnWriteArrayList<>(),
        HELMETS = new CopyOnWriteArrayList<>();
    private static final List<Supplier<ItemStack>> SEAGRASS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>(),
        MANGROVE = new CopyOnWriteArrayList<>();
    private static final List<SpawnBase> BASES = new CopyOnWriteArrayList<>();

    public static void registerCod(Predicate<ItemStack> p) {
        COD.add(Objects.requireNonNull(p));
    }

    public static void registerTurtleHelmet(Predicate<ItemStack> p) {
        HELMETS.add(Objects.requireNonNull(p));
    }

    public static void registerSeagrass(Supplier<ItemStack> p) {
        SEAGRASS.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerMangroveSwamp(Predicate<BiomeGenBase> p) {
        MANGROVE.add(Objects.requireNonNull(p));
    }

    public static void registerSpawnBase(SpawnBase p) {
        BASES.add(Objects.requireNonNull(p));
    }

    private static <T> boolean matches(List<Predicate<T>> ps, T value) {
        for (Predicate<T> p : ps) if (p.test(value)) return true;
        return false;
    }

    public static boolean cod(ItemStack s) {
        return s != null && s.stackSize > 0 && (s.getItem() == Items.fish && s.getItemDamage() == 0 || matches(COD, s));
    }

    public static boolean turtleHelmet(ItemStack s) {
        return s != null && s.stackSize > 0 && matches(HELMETS, s);
    }

    public static ItemStack seagrass() {
        for (Supplier<ItemStack> p : SEAGRASS) {
            ItemStack s = p.get();
            if (s != null && s.stackSize > 0) {
                s = s.copy();
                s.stackSize = 1;
                return s;
            }
        }
        return null;
    }

    public static boolean habitat(BiomeGenBase b) {
        return b != null && (matches(HABITATS, b) || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.SWAMP)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END)
            && !matches(MANGROVE, b));
    }

    public static boolean spawnBase(World w, int x, int y, int z) {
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

    private SnappingTurtleRegistry() {}
}
