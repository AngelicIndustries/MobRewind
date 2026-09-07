package org.fentanylsolutions.mobrewind.common.event;

import static org.junit.Assert.*;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.ChunkCoordIntPair;

import org.junit.Test;

public class SpawnChunkAccessTest {

    private static final class OptimizedSpawner {

        private final Map<Long, Boolean> hodgepodge$eligibleChunks = new HashMap<>();
    }

    @Test
    public void vanillaMapIsUsedWithoutOptimization() {
        Map<ChunkCoordIntPair, Boolean> map = new HashMap<>();
        assertSame(map, SpawnChunkAccess.eligible(new Object(), map));
    }

    @Test
    public void optimizedMapSurvivesNullVanillaField() {
        OptimizedSpawner spawner = new OptimizedSpawner();
        spawner.hodgepodge$eligibleChunks.put(0L, false);
        spawner.hodgepodge$eligibleChunks.put(8L, true);
        Map<?, Boolean> map = SpawnChunkAccess.eligible(spawner, null);
        assertSame(spawner.hodgepodge$eligibleChunks, map);
        assertEquals(2, map.size());
        assertEquals(Boolean.FALSE, map.get(0L));
        assertEquals(Boolean.TRUE, map.get(8L));
    }

    @Test
    public void optimizedMapWinsOverStaleVanillaContents() {
        OptimizedSpawner spawner = new OptimizedSpawner();
        Map<ChunkCoordIntPair, Boolean> stale = new HashMap<>();
        stale.put(new ChunkCoordIntPair(42, -10), false);
        assertSame(spawner.hodgepodge$eligibleChunks, SpawnChunkAccess.eligible(spawner, stale));
    }

    @Test
    public void cachedFieldStillReadsCurrentSpawnerInstance() {
        OptimizedSpawner first = new OptimizedSpawner(), second = new OptimizedSpawner();
        first.hodgepodge$eligibleChunks.put(1L, false);
        assertSame(first.hodgepodge$eligibleChunks, SpawnChunkAccess.eligible(first, null));
        assertSame(second.hodgepodge$eligibleChunks, SpawnChunkAccess.eligible(second, null));
        assertTrue(
            SpawnChunkAccess.eligible(second, null)
                .isEmpty());
    }

    @Test
    public void mapRemainsLiveAndIsNotMutatedByAccess() {
        OptimizedSpawner spawner = new OptimizedSpawner();
        Map<?, Boolean> live = SpawnChunkAccess.eligible(spawner, null);
        spawner.hodgepodge$eligibleChunks.put(-1L, false);
        assertEquals(Boolean.FALSE, live.get(-1L));
        spawner.hodgepodge$eligibleChunks.clear();
        assertTrue(live.isEmpty());
    }

    @Test
    public void packedAndVanillaCoordinatesAgreeIncludingNegativeExtremes() {
        int[] coordinates = { 0, 1, -1, 8, -8, 1875000, -1875000, Integer.MIN_VALUE, Integer.MAX_VALUE };
        for (int x : coordinates) for (int z : coordinates) {
            long packed = (x & 0xffffffffL) | ((z & 0xffffffffL) << 32);
            ChunkCoordIntPair pair = new ChunkCoordIntPair(x, z);
            assertEquals(x, SpawnChunkAccess.chunkX(packed));
            assertEquals(z, SpawnChunkAccess.chunkZ(packed));
            assertEquals(x, SpawnChunkAccess.chunkX(pair));
            assertEquals(z, SpawnChunkAccess.chunkZ(pair));
        }
    }

    @Test
    public void missingMapCannotCrashWorldStartup() {
        assertTrue(
            SpawnChunkAccess.eligible(new Object(), null)
                .isEmpty());
        assertEquals(0, StradpoleSpawnHandler.spawn(null, true, null));
        assertEquals(0, StradpoleSpawnHandler.spawn(null, true, new HashMap<>()));
    }
}
