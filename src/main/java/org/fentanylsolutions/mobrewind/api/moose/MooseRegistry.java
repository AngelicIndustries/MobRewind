package org.fentanylsolutions.mobrewind.api.moose;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

public final class MooseRegistry {

    private static final List<Predicate<ItemStack>> FOOD = new CopyOnWriteArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final Set<String> SOURCE_NAMES = new HashSet<>(
        Arrays.asList(
            "snowy coniferous forest",
            "snowy fir clearing",
            "snowy maple woods",
            "alpine grove",
            "snowy badlands",
            "snowy maple forest",
            "snowy shield",
            "wintry forest",
            "wintry lowlands",
            "gravel desert",
            "skylands winter",
            "snowblossom grove"));

    public static void registerBreedingFood(Predicate<ItemStack> p) {
        FOOD.add(Objects.requireNonNull(p));
    }

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static boolean isFood(ItemStack s) {
        if (s == null || s.stackSize <= 0) return false;
        if (s.getItem() == Item.getItemFromBlock(Blocks.yellow_flower)) return true;
        for (Predicate<ItemStack> p : FOOD) if (p.test(s)) return true;
        return false;
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        if (SOURCE_NAMES.contains(
            b.biomeName.toLowerCase(Locale.ROOT)
                .replace('_', ' ')))
            return true;
        boolean snow = BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.SNOWY),
            taiga = BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.CONIFEROUS),
            waste = BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.WASTELAND);
        if (snow && (taiga || waste)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
            && !BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END)) return true;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        return false;
    }

    private MooseRegistry() {}
}
