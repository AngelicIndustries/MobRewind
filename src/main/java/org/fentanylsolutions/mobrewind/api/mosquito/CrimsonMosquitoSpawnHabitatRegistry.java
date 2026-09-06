package org.fentanylsolutions.mobrewind.api.mosquito;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

/**
 * Addon-facing biome classification for Crimson Mosquito natural spawning.
 *
 * <p>
 * The pinned defaults name Crimson Forest, Crimson Gardens, Visceral Heap, Ash Barrens, and Infernal Dunes. Legacy
 * packs expose backported
 * biomes under different classes, so the built-in matcher deliberately keys on the normalized biome name while
 * addons may register exact matchers.
 * </p>
 */
public final class CrimsonMosquitoSpawnHabitatRegistry {

    @FunctionalInterface
    public interface Matcher {

        boolean matches(BiomeGenBase biome);
    }

    private static final List<Matcher> BIOMES = new CopyOnWriteArrayList<>();
    private static final Set<String> DEFAULT_BIOME_NAMES = new HashSet<>(
        Arrays.asList("crimson forest", "crimson gardens", "visceral heap", "ash barrens", "infernal dunes"));
    private static boolean defaultsRegistered;

    public static synchronized void registerDefaults() {
        if (defaultsRegistered) return;
        defaultsRegistered = true;
        register(
            biome -> BiomeDictionary.isBiomeOfType(biome, BiomeDictionary.Type.NETHER)
                && isDefaultBiomeName(normalizedName(biome)));
    }

    public static void register(Matcher matcher) {
        BIOMES.add(Objects.requireNonNull(matcher, "matcher"));
    }

    public static boolean isHabitat(BiomeGenBase biome) {
        if (biome == null) return false;
        for (Matcher matcher : BIOMES) if (matcher.matches(biome)) return true;
        return false;
    }

    static String normalizedName(BiomeGenBase biome) {
        return biome == null || biome.biomeName == null ? ""
            : biome.biomeName.toLowerCase(Locale.ROOT)
                .replace('_', ' ')
                .trim();
    }

    static boolean isDefaultBiomeName(String normalizedName) {
        return DEFAULT_BIOME_NAMES.contains(normalizedName);
    }

    private CrimsonMosquitoSpawnHabitatRegistry() {}
}
