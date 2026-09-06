package org.fentanylsolutions.mobrewind.api.boat;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

/** Shared boat-follow integration. Seats and arbitrary ridden vehicles are not boats. */
public final class BoatRegistry {

    private static final List<Adapter<?>> ADAPTERS = new CopyOnWriteArrayList<>();

    static {
        register(EntityBoat.class, boat -> boat.riddenByEntity);
    }

    /** Register only real boat classes; return the controlling passenger, not a secondary-seat passenger. */
    public static <T extends Entity> void register(Class<T> type, Function<T, Entity> controller) {
        ADAPTERS.add(new Adapter<>(Objects.requireNonNull(type), Objects.requireNonNull(controller)));
    }

    public static EntityPlayer getPlayerDriver(Entity boat) {
        if (boat == null || boat.isDead) return null;
        for (Adapter<?> adapter : ADAPTERS) {
            if (!adapter.type.isInstance(boat)) continue;
            Entity driver = adapter.controller(boat);
            return driver instanceof EntityPlayer && driver.isEntityAlive() && driver.ridingEntity == boat
                ? (EntityPlayer) driver
                : null;
        }
        return null;
    }

    public static boolean hasMovementInput(EntityPlayer player) {
        return player != null && (Math.abs(player.moveStrafing) > 0 || Math.abs(player.moveForward) > 0);
    }

    public static Entity findMovingBoat(World world, AxisAlignedBB area) {
        for (Adapter<?> adapter : ADAPTERS) {
            for (Object object : world.getEntitiesWithinAABB(adapter.type, area)) {
                Entity boat = (Entity) object;
                if (hasMovementInput(getPlayerDriver(boat))) return boat;
            }
        }
        return null;
    }

    private static final class Adapter<T extends Entity> {

        final Class<T> type;
        final Function<T, Entity> driver;

        Adapter(Class<T> type, Function<T, Entity> driver) {
            this.type = type;
            this.driver = driver;
        }

        Entity controller(Entity boat) {
            return driver.apply(type.cast(boat));
        }
    }

    private BoatRegistry() {}
}
