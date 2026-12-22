package industries.angelic.mobrewind.api.boat;

import java.util.List;
import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

/** Compatibility entry points for mods built against the original Mob Rewind API. */
public final class BoatRegistry {

    private BoatRegistry() {}

    public static <T extends Entity> void register(Class<T> type, Function<T, Entity> controller) {
        industries.angelic.behavioral.entity.BoatRegistry.register(type, controller);
    }

    public static <T extends Entity> void registerSeat(Class<T> type, Function<T, Entity> parent) {
        industries.angelic.behavioral.entity.BoatRegistry.registerSeat(type, parent);
    }

    public static boolean isBoat(Entity entity) {
        return industries.angelic.behavioral.entity.BoatRegistry.isBoat(entity);
    }

    public static Entity getPassengerBoat(Entity passenger) {
        return industries.angelic.behavioral.entity.BoatRegistry.getPassengerBoat(passenger);
    }

    public static List<EntityPlayer> getPlayerPassengers(Entity boat) {
        return industries.angelic.behavioral.entity.BoatRegistry.getPlayerPassengers(boat);
    }

    public static EntityPlayer getPlayerDriver(Entity boat) {
        return industries.angelic.behavioral.entity.BoatRegistry.getPlayerDriver(boat);
    }

    public static boolean hasMovementInput(EntityPlayer player) {
        return industries.angelic.behavioral.entity.BoatRegistry.hasMovementInput(player);
    }

    public static Entity findMovingBoat(World world, AxisAlignedBB area) {
        return industries.angelic.behavioral.entity.BoatRegistry.findMovingBoat(world, area);
    }

}
