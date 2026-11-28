package industries.angelic.mobrewind.mixins.early.minecraft.client;

import static org.junit.Assert.assertSame;

import net.minecraft.world.biome.BiomeGenBase;

import org.junit.Test;

import industries.angelic.mobrewind.client.ClientBiomeFallbacks;

public class MixinChunkBiomeFallbackTest {

    @Test
    public void missingPlaceholderBiomeFallsBackWithoutReplacingValidBiomes() {
        assertSame(BiomeGenBase.plains, ClientBiomeFallbacks.nonNullBiome(null));
        assertSame(BiomeGenBase.jungle, ClientBiomeFallbacks.nonNullBiome(BiomeGenBase.jungle));
    }
}
