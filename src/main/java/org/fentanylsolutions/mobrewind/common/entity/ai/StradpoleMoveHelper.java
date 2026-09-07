/* Derived from Alex's Mobs AquaticMoveController. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityStradpole;

/** Source speed1.4/.4, turn3 and vertical.6, with finite arrival and no competing dry yaw writer. */
public final class StradpoleMoveHelper extends EntityMoveHelper {

    private final EntityStradpole mob;
    private double x, y, z, speed;
    private boolean moving;

    public StradpoleMoveHelper(EntityStradpole mob) {
        super(mob);
        this.mob = mob;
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
    public boolean isUpdating() {
        return moving;
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    public void stop() {
        moving = false;
        mob.setAIMoveSpeed(0);
        mob.moveStrafing = 0;
    }

    @Override
    public void onUpdateMoveHelper() {
        mob.setAIMoveSpeed(0);
        if (mob.isLaunched() || mob.isNoAI()) return;
        if (mob.isInWater()) mob.motionY += .005;
        if (!moving || mob.getNavigator()
            .noPath()) return;
        double dx = x - mob.posX, dy = y - mob.posY, dz = z - mob.posZ, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d < .25) {
            stop();
            return;
        }
        if (dx * dx + dz * dz > 1E-6) {
            float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            mob.rotationYaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(yaw - mob.rotationYaw), -3, 3);
        }
        float movement = (float) (speed * mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue() * 1.4F * .4F);
        mob.setAIMoveSpeed(movement);
        mob.motionY += movement * dy / d * .6;
    }
}
