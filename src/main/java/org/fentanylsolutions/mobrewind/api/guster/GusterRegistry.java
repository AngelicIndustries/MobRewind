package org.fentanylsolutions.mobrewind.api.guster;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenMesa;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

import ganymedes01.etfuturum.world.nether.biome.BiomeSoulSandValley;

/** Exact modern tag adapters; a generic Nether/desert name is never a soul/badlands identity. */
public final class GusterRegistry {

    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>(),
        RED = new CopyOnWriteArrayList<>(), SOUL = new CopyOnWriteArrayList<>();
    private static final List<Predicate<ItemStack>> SAND = new CopyOnWriteArrayList<>();

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerRedBiome(Predicate<BiomeGenBase> p) {
        RED.add(Objects.requireNonNull(p));
    }

    public static void registerSoulBiome(Predicate<BiomeGenBase> p) {
        SOUL.add(Objects.requireNonNull(p));
    }

    public static void registerSand(Predicate<ItemStack> p) {
        SAND.add(Objects.requireNonNull(p));
    }

    private static <T> boolean matches(List<Predicate<T>> rules, T value) {
        for (Predicate<T> p : rules) if (p.test(value)) return true;
        return false;
    }

    public static boolean isHabitat(BiomeGenBase b) {
        return b != null && (matches(HABITATS, b)
            || !BiomeDictionary.isBiomeOfType(b, Type.NETHER) && !BiomeDictionary.isBiomeOfType(b, Type.END)
                && BiomeDictionary.isBiomeOfType(b, Type.HOT)
                && BiomeDictionary.isBiomeOfType(b, Type.DRY)
                && BiomeDictionary.isBiomeOfType(b, Type.SANDY));
    }

    public static int variant(BiomeGenBase b) {
        if (b == null) return 0;
        if (b instanceof BiomeSoulSandValley || matches(SOUL, b)) return 2;
        return b instanceof BiomeGenMesa || b == BiomeGenBase.mesa
            || b == BiomeGenBase.mesaPlateau
            || b == BiomeGenBase.mesaPlateau_F
            || matches(RED, b) ? 1 : 0;
    }

    public static boolean isSand(ItemStack stack) {
        return stack != null && stack.stackSize > 0
            && (stack.getItem() == Item.getItemFromBlock(Blocks.sand)
                && (stack.getItemDamage() == 0 || stack.getItemDamage() == 1) || matches(SAND, stack));
    }

    private GusterRegistry() {}
}
