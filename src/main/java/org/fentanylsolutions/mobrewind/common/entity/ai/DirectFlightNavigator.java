package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.world.World;

/** Source-style direct navigator: goals submit 3D destinations; no ground-only path is required. */
public final class DirectFlightNavigator extends PathNavigate {

    private final EntityLiving owner;

    public DirectFlightNavigator(EntityLiving owner, World world) {
        super(owner, world);
        this.owner = owner;
    }

    @Override
    public boolean tryMoveToXYZ(double x, double y, double z, double speed) {
        owner.getMoveHelper()
            .setMoveTo(x, y, z, speed);
        return true;
    }

    @Override
    public boolean tryMoveToEntityLiving(Entity target, double speed) {
        return tryMoveToXYZ(target.posX, target.posY, target.posZ, speed);
    }

    @Override
    public boolean noPath() {
        return !owner.getMoveHelper()
            .isUpdating();
    }

    @Override
    public void onUpdateNavigation() {}

    @Override
    public void clearPathEntity() {
        super.clearPathEntity();
        if (owner != null) owner.getMoveHelper()
            .setMoveTo(owner.posX, owner.posY, owner.posZ, 0);
    }
}
