package industries.angelic.mobrewind.common.entity;

import net.minecraft.init.Blocks;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Jukeboxes playing a record, for mobs that dance to one. Alex's Mobs hears the record on the client and tells the
 * server; here the server looks at the jukeboxes themselves, which mark a record in their metadata.
 */
public final class Jukeboxes {

    private Jukeboxes() {}

    /** Whether the block is a jukebox holding a record. */
    public static boolean playing(World world, int x, int y, int z) {
        return world.blockExists(x, y, z) && world.getBlock(x, y, z) == Blocks.jukebox
            && world.getBlockMetadata(x, y, z) != 0;
    }

    /** A jukebox holding a record within {@code reach} blocks of the point, or null. */
    public static ChunkCoordinates playingNear(World world, double px, double py, double pz, int reach) {
        int x = MathHelper.floor_double(px), y = MathHelper.floor_double(py), z = MathHelper.floor_double(pz);
        for (int dx = -reach; dx <= reach; dx++)
            for (int dy = -reach; dy <= reach; dy++) for (int dz = -reach; dz <= reach; dz++)
                if (playing(world, x + dx, y + dy, z + dz)) return new ChunkCoordinates(x + dx, y + dy, z + dz);
        return null;
    }
}
