package org.fentanylsolutions.mobrewind.api.grizzly;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import org.fentanylsolutions.mobrewind.common.entity.EntityGrizzlyBear;

/** Optional bridge for mods that provide harvestable beehives or nests. */
public final class GrizzlyBearHiveRegistry {

    public interface Adapter {

        Position findTarget(EntityGrizzlyBear bear, int horizontalRadius, int verticalRadius);

        boolean isValid(EntityGrizzlyBear bear, Position position);

        /** Performs the raid and returns whether the target was consumed or changed. */
        boolean raid(EntityGrizzlyBear bear, Position position);
    }

    public static final class Position {

        public final int x;
        public final int y;
        public final int z;

        public Position(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public static final class Target {

        private final Adapter adapter;
        private final Position position;

        private Target(Adapter adapter, Position position) {
            this.adapter = adapter;
            this.position = position;
        }

        public Position getPosition() {
            return position;
        }

        public boolean isValid(EntityGrizzlyBear bear) {
            return adapter.isValid(bear, position);
        }

        public boolean raid(EntityGrizzlyBear bear) {
            return adapter.raid(bear, position);
        }
    }

    private static final List<Adapter> ADAPTERS = new CopyOnWriteArrayList<>();

    public static void register(Adapter adapter) {
        ADAPTERS.add(Objects.requireNonNull(adapter, "adapter"));
    }

    public static boolean hasAdapters() {
        return !ADAPTERS.isEmpty();
    }

    public static Target findTarget(EntityGrizzlyBear bear, int horizontalRadius, int verticalRadius) {
        for (Adapter adapter : ADAPTERS) {
            Position position = adapter.findTarget(bear, horizontalRadius, verticalRadius);
            if (position != null && adapter.isValid(bear, position)) return new Target(adapter, position);
        }
        return null;
    }

    private GrizzlyBearHiveRegistry() {}
}
