package org.fentanylsolutions.mobrewind.mixins.early.minecraft.client;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.Chunk;

import org.fentanylsolutions.mobrewind.client.ClientBiomeFallbacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Chunk.class)
public abstract class MixinChunkBiomeFallback {

    /**
     * The client chunk provider can return its all-255 placeholder chunk for a render query before the first real
     * chunk packet arrives. A modded client-side biome manager may return null for that synthetic seed lookup, while
     * vanilla immediately dereferences the result to cache its ID. Use plains only for that missing lookup; the full
     * chunk packet still replaces the placeholder biome array normally.
     */
    @Redirect(
        method = "getBiomeGenForWorldCoords",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/biome/WorldChunkManager;getBiomeGenAt(II)Lnet/minecraft/world/biome/BiomeGenBase;"),
        require = 1)
    private BiomeGenBase mobrewind$usePlainsForMissingClientBiome(WorldChunkManager manager, int x, int z) {
        return ClientBiomeFallbacks.nonNullBiome(manager == null ? null : manager.getBiomeGenAt(x, z));
    }
}
