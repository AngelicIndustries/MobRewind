package org.fentanylsolutions.mobrewind.client;

import net.minecraft.world.biome.BiomeGenBase;

public final class ClientBiomeFallbacks {

    public static BiomeGenBase nonNullBiome(BiomeGenBase biome) {
        return biome == null ? BiomeGenBase.plains : biome;
    }

    private ClientBiomeFallbacks() {}
}
