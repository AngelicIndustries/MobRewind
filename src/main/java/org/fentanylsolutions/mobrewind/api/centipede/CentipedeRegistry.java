package org.fentanylsolutions.mobrewind.api.centipede;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

/** Exact future Cockroach and modded cave habitat hooks; no arbitrary substitute prey. */
public final class CentipedeRegistry {

    private static final List<Predicate<EntityLivingBase>> PREY = new ArrayList<>();
    private static final List<Predicate<BiomeGenBase>> HABITATS = new ArrayList<>();

    public static void addPrey(Predicate<EntityLivingBase> test) {
        PREY.add(java.util.Objects.requireNonNull(test));
    }

    public static void addHabitat(Predicate<BiomeGenBase> test) {
        HABITATS.add(java.util.Objects.requireNonNull(test));
    }

    public static boolean isPrey(EntityLivingBase mob) {
        for (Predicate<EntityLivingBase> p : PREY) if (p.test(mob)) return true;
        return false;
    }

    public static boolean isHabitat(BiomeGenBase biome) {
        if (biome == null) return false;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(biome)) return true;
        String name = biome.biomeName.toLowerCase(Locale.ROOT);
        return !BiomeDictionary.isBiomeOfType(biome, Type.NETHER) && !BiomeDictionary.isBiomeOfType(biome, Type.END)
            && !BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
            && !BiomeDictionary.isBiomeOfType(biome, Type.MUSHROOM)
            && !name.contains("deep dark")
            && !biome.getSpawnableList(net.minecraft.entity.EnumCreatureType.monster)
                .isEmpty();
    }

    private CentipedeRegistry() {}
}
