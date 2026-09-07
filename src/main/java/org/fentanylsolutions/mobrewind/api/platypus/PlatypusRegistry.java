package org.fentanylsolutions.mobrewind.api.platypus;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import org.fentanylsolutions.mobrewind.api.emu.EmuRegistry;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

/** Exact source tags, with explicit extension points for absent biome/item/block providers. */
public final class PlatypusRegistry {

    public interface BlockMatcher {

        boolean matches(World world, int x, int y, int z);
    }

    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<ItemStack>> FOODS = new CopyOnWriteArrayList<>(),
        BREED = new CopyOnWriteArrayList<>(), CHARGE = new CopyOnWriteArrayList<>(),
        SUPER = new CopyOnWriteArrayList<>();
    private static final List<BlockMatcher> DIG = new CopyOnWriteArrayList<>(), BASES = new CopyOnWriteArrayList<>();

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerFood(Predicate<ItemStack> p) {
        FOODS.add(Objects.requireNonNull(p));
    }

    public static void registerBreedable(Predicate<ItemStack> p) {
        BREED.add(Objects.requireNonNull(p));
    }

    public static void registerChargeable(Predicate<ItemStack> p) {
        CHARGE.add(Objects.requireNonNull(p));
    }

    public static void registerSuperChargeable(Predicate<ItemStack> p) {
        SUPER.add(Objects.requireNonNull(p));
    }

    public static void registerDiggable(BlockMatcher p) {
        DIG.add(Objects.requireNonNull(p));
    }

    public static void registerSpawnBase(BlockMatcher p) {
        BASES.add(Objects.requireNonNull(p));
    }

    private static <T> boolean any(List<Predicate<T>> ps, T value) {
        for (Predicate<T> p : ps) if (p.test(value)) return true;
        return false;
    }

    private static boolean valid(ItemStack s) {
        return s != null && s.stackSize > 0;
    }

    public static boolean isBreedable(ItemStack s) {
        return valid(s) && (s.getItem() == ModItems.LOBSTER_TAIL || any(BREED, s));
    }

    public static boolean isSuperChargeable(ItemStack s) {
        return valid(s) && (s.getItem() == Item.getItemFromBlock(Blocks.redstone_block) || any(SUPER, s));
    }

    public static boolean isChargeable(ItemStack s) {
        return valid(s) && (s.getItem() == Items.redstone || s.getItem() == Item.getItemFromBlock(Blocks.redstone_block)
            || any(CHARGE, s));
    }

    public static boolean isFood(ItemStack s) {
        return valid(s) && (isBreedable(s) || isChargeable(s)
            || isSuperChargeable(s)
            || s.getItem() == Items.fish
            || s.getItem() == Items.cooked_fished
            || s.getItem() == ModItems.MAGGOT
            || s.getItem() == ModItems.MOSQUITO_LARVA
            || any(FOODS, s));
    }

    public static boolean isDiggable(World w, int x, int y, int z) {
        if (!w.blockExists(x, y, z)) return false;
        if (w.getBlock(x, y, z) == Blocks.clay) return true;
        for (BlockMatcher p : DIG) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    public static boolean isSpawnBase(World w, int x, int y, int z) {
        if (!w.blockExists(x, y, z)) return false;
        if (EmuRegistry.isSpawnBase(w, x, y, z)) return true;
        for (BlockMatcher p : BASES) if (p.matches(w, x, y, z)) return true;
        return false;
    }

    public static boolean isEggHabitat(World w, int x, int y, int z) {
        return isSpawnBase(w, x, y, z);
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        if (any(HABITATS, b)) return true;
        return (b == BiomeGenBase.river || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.RIVER))
            && b != BiomeGenBase.frozenRiver
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.COLD)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END);
    }

    private PlatypusRegistry() {}
}
