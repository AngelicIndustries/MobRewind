package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Reuse the tested Toad shoreline solver, but never classify lava as a traversable seal habitat. */
public final class SealPathNavigator extends AmphibiousPathNavigator {

    private static final int[][] DIRECTIONS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

    private final World world;

    public SealPathNavigator(EntityLiving owner, World world) {
        super(owner, world);
        this.world = world;
    }

    @Override
    public boolean isFluid(int x, int y, int z) {
        return world.getBlock(x, y, z)
            .getMaterial() == Material.water;
    }

    @Override
    public boolean clearWater(int x, int y, int z) {
        if (y < 1 || y > 254 || !world.blockExists(x, y, z)) return false;
        if (world.isAirBlock(x, y, z) && isFluid(x, y - 1, z)) {
            // Toads can leap across surface-air nodes. Seals need actual shore beside an exit node;
            // otherwise A* routes them over the ocean, repeatedly switching to falling land physics.
            boolean bank = false;
            for (int[] d : DIRECTIONS)
                if (World.doesBlockHaveSolidTopSurface(world, x + d[0], y - 1, z + d[1])) bank = true;
            if (!bank) return false;
        }
        return world.getBlock(x, y, z)
            .getMaterial() != Material.lava
            && world.getBlock(x, y - 1, z)
                .getMaterial() != Material.lava
            && super.clearWater(x, y, z);
    }

    @Override
    public boolean tryMoveToEntityLiving(Entity target, double speed) {
        return setPath(getPathToEntityLiving(target), speed);
    }

    @Override
    public boolean setPath(PathEntity path, double speed) {
        if (path == null || path.isFinished()) {
            clearPathEntity();
            return false;
        }
        return super.setPath(path, speed);
    }

    @Override
    public PathEntity getPathToEntityLiving(Entity target) {
        PathEntity exact = super.getPathToEntityLiving(target);
        if (exact != null) return exact;
        int x = MathHelper.floor_double(target.posX), y = MathHelper.floor_double(target.posY),
            z = MathHelper.floor_double(target.posZ);
        // An owner can stand in a gap narrower than the seal. Adjacent clear endpoints still permit delivery.
        int attempts = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (dx == 0 && dz == 0 || !clearWater(x + dx, y, z + dz)
                || target.getDistanceSq(x + dx + .5, y, z + dz + .5) >= 3.6) continue;
            if (++attempts > 4) return null;
            PathEntity path = getPathToXYZ(x + dx + .5, y, z + dz + .5);
            if (path != null) return path;
        }
        return null;
    }
}
