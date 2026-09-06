/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityEndergrade;

public final class EndergradeMoveHelper extends EntityMoveHelper {

    private final EntityEndergrade mob;
    private double x, y, z, speed;
    private boolean moving;

    public EndergradeMoveHelper(EntityEndergrade mob) {
        super(mob);
        this.mob = mob;
    }

    @Override
    public boolean isUpdating() {
        return moving;
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.speed = speed;
        moving = speed > 0;
    }

    @Override
    public void onUpdateMoveHelper() {
        if (!moving || mob.getControllingPlayer() != null) return;
        double dx = x - mob.posX, dy = y - mob.posY, dz = z - mob.posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < (mob.width * 2 + mob.height) / 3D) {
            moving = false;
            mob.motionX *= .5;
            mob.motionY *= .5;
            mob.motionZ *= .5;
            return;
        }
        double acceleration = speed * .005 * (mob.riddenByEntity == null ? 1 : 1.5);
        mob.motionX += dx / distance * acceleration;
        mob.motionY += dy / distance * acceleration;
        mob.motionZ += dz / distance * acceleration;
        if (dx * dx + dz * dz > 1E-8) {
            float desired = (float) -Math.toDegrees(Math.atan2(dx, dz));
            // Intent owns yaw: damage recoil must not cause direction reversals.
            mob.rotationYaw += MathHelper.wrapAngleTo180_float(desired - mob.rotationYaw);
            mob.renderYawOffset = mob.rotationYaw;
            mob.rotationYawHead = mob.rotationYaw;
        }
        if (mob.isCollidedHorizontally || mob.isCollidedVertically) moving = false;
    }
}
