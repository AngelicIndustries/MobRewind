package industries.angelic.mobrewind.common.entity.ai;

import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

/** Looks for the nearest block of a kind around a mob, without loading chunks or testing air. */
public final class BlockScan {

    public interface Match {

        boolean test(World world, int x, int y, int z);
    }

    private BlockScan() {}

    /** The nearest match in a square column {@code radius} out from the mob, {@code down} to {@code up} from it. */
    public static ChunkCoordinates nearest(Entity mob, int radius, int down, int up, Match match) {
        World world = mob.worldObj;
        int cx = MathHelper.floor_double(mob.posX), cy = MathHelper.floor_double(mob.posY),
            cz = MathHelper.floor_double(mob.posZ);
        int bottom = Math.max(1, cy - down), top = Math.min(world.getHeight() - 1, cy + up);
        ChunkCoordinates nearest = null;
        int best = Integer.MAX_VALUE;
        for (int r = 0; r <= radius && r * r < best; r++)
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz += r == 0 || Math.abs(dx) == r ? 1 : 2 * r) {
                int x = cx + dx, z = cz + dz;
                if (!world.blockExists(x, 0, z)) continue;
                Chunk chunk = world.getChunkFromBlockCoords(x, z);
                if (chunk.getAreLevelsEmpty(bottom, top)) continue;
                for (int y = bottom; y <= top; y++) {
                    int d = dx * dx + (y - cy) * (y - cy) + dz * dz;
                    if (d >= best || chunk.getBlock(x & 15, y, z & 15) == Blocks.air || !match.test(world, x, y, z))
                        continue;
                    best = d;
                    nearest = new ChunkCoordinates(x, y, z);
                }
            }
        return nearest;
    }
}
