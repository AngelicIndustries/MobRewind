package industries.angelic.mobrewind.api.multipart;

import java.util.List;
import java.util.function.Function;

import net.minecraft.entity.Entity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

/** Compatibility entry points for mods built against the original Mob Rewind API. */
public final class MultipartRegistry {

    private MultipartRegistry() {}

    public static <T extends Entity> void register(Class<T> parent, double reach,
        Function<T, Iterable<? extends Entity>> parts) {
        industries.angelic.behavioral.entity.body.MultipartRegistry.register(parent, reach, parts);
    }

    public static void addParts(World world, AxisAlignedBB bounds, List<Entity> into,
        java.util.function.Predicate<Entity> accept) {
        industries.angelic.behavioral.entity.body.MultipartRegistry.addParts(world, bounds, into, accept);
    }

}
