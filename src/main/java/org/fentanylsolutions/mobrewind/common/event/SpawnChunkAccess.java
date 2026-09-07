package org.fentanylsolutions.mobrewind.common.event;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.world.ChunkCoordIntPair;

import org.fentanylsolutions.mobrewind.MobRewind;

/** Reads the active spawner map without depending on Hodgepodge or its fastutil version. */
public final class SpawnChunkAccess {

    private static final AtomicBoolean WARNED = new AtomicBoolean();
    private static final ClassValue<Optional<Field>> OPTIMIZED_MAP = new ClassValue<Optional<Field>>() {

        @Override
        protected Optional<Field> computeValue(Class<?> type) {
            try {
                Field field = type.getDeclaredField("hodgepodge$eligibleChunks");
                if (!Map.class.isAssignableFrom(field.getType())) return Optional.empty();
                field.setAccessible(true);
                return Optional.of(field);
            } catch (NoSuchFieldException absent) {
                return Optional.empty();
            }
        }
    };

    @SuppressWarnings("unchecked")
    public static Map<?, Boolean> eligible(Object spawner, Map<ChunkCoordIntPair, Boolean> vanilla) {
        Optional<Field> optimized = OPTIMIZED_MAP.get(spawner.getClass());
        if (optimized.isPresent()) {
            try {
                Map<?, Boolean> chunks = (Map<?, Boolean>) optimized.get()
                    .get(spawner);
                if (chunks != null) return chunks;
            } catch (IllegalAccessException inaccessible) {
                throw new IllegalStateException("Cannot read Hodgepodge's spawning chunks", inaccessible);
            }
        }
        if (vanilla != null) return vanilla;
        if (WARNED.compareAndSet(false, true)) MobRewind.LOG.warn(
            "No active spawning chunk map found; skipping supplemental Stradpole spawns. Spawner: {}",
            spawner.getClass()
                .getName());
        return Collections.emptyMap();
    }

    public static int chunkX(Object key) {
        return key instanceof ChunkCoordIntPair ? ((ChunkCoordIntPair) key).chunkXPos : (int) ((Long) key).longValue();
    }

    public static int chunkZ(Object key) {
        return key instanceof ChunkCoordIntPair ? ((ChunkCoordIntPair) key).chunkZPos : (int) (((Long) key) >>> 32);
    }

    private SpawnChunkAccess() {}
}
