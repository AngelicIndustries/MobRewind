package org.fentanylsolutions.mobrewind.api.mosquito;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.world.biome.BiomeGenBase;

import org.junit.Test;

public class CrimsonMosquitoSpawnHabitatRegistryTest {

    @Test
    public void normalizesLegacyBiomeNames() {
        BiomeGenBase biome = new TestBiome(239, "Crimson_Forest");
        assertEquals("crimson forest", CrimsonMosquitoSpawnHabitatRegistry.normalizedName(biome));
    }

    @Test
    public void pinnedDefaultBiomeNamesRemainExact() {
        assertTrue(CrimsonMosquitoSpawnHabitatRegistry.isDefaultBiomeName("crimson forest"));
        assertTrue(CrimsonMosquitoSpawnHabitatRegistry.isDefaultBiomeName("crimson gardens"));
        assertTrue(CrimsonMosquitoSpawnHabitatRegistry.isDefaultBiomeName("visceral heap"));
        assertTrue(CrimsonMosquitoSpawnHabitatRegistry.isDefaultBiomeName("ash barrens"));
        assertTrue(CrimsonMosquitoSpawnHabitatRegistry.isDefaultBiomeName("infernal dunes"));
        assertFalse(CrimsonMosquitoSpawnHabitatRegistry.isDefaultBiomeName("nether wastes"));
    }

    private static final class TestBiome extends BiomeGenBase {

        TestBiome(int id, String name) {
            super(id);
            setBiomeName(name);
        }
    }
}
