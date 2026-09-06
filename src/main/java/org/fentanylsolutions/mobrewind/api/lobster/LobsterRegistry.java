package org.fentanylsolutions.mobrewind.api.lobster;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

public final class LobsterRegistry {

    private static final List<Predicate<BiomeGenBase>> HABITATS = new CopyOnWriteArrayList<>();
    private static final List<Predicate<Block>> SUBSTRATES = new CopyOnWriteArrayList<>();

    public static void registerHabitat(Predicate<BiomeGenBase> p) {
        HABITATS.add(Objects.requireNonNull(p));
    }

    public static void registerSpawnSubstrate(Predicate<Block> p) {
        SUBSTRATES.add(Objects.requireNonNull(p));
    }

    public static boolean isHabitat(BiomeGenBase b) {
        if (b == null) return false;
        if (BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.BEACH) || b == BiomeGenBase.stoneBeach) return true;
        for (Predicate<BiomeGenBase> p : HABITATS) if (p.test(b)) return true;
        return false;
    }

    public static boolean isSpawnSubstrate(Block b) {
        if (b == Blocks.stone || b == Blocks.grass
            || b == Blocks.dirt
            || b == Blocks.sand
            || b == Blocks.gravel
            || b == Blocks.hardened_clay
            || b == Blocks.stained_hardened_clay) return true;
        for (Predicate<Block> p : SUBSTRATES) if (p.test(b)) return true;
        return false;
    }

    private LobsterRegistry() {}
}
