/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

/** Source swimming integration; dry movement keeps one intent-yaw writer and turns before advancing. */
public final class AquaticMoveHelper extends EntityMoveHelper {

    private final EntityLiving mob;
    private double x, y, z, speed;
    private boolean moving;

    public AquaticMoveHelper(EntityLiving mob) {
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

    public String debugState() {
        return "moving=" + moving + " destination=" + x + "," + y + "," + z + " speed=" + speed;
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
        mob.setMoveForward(0);
        mob.setAIMoveSpeed(0);
        if (mob.isInWater()) mob.motionY += .005;
        if (!moving) return;
        double dx = x - mob.posX, dy = y - mob.posY, dz = z - mob.posZ,
            distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < .4) {
            moving = false;
            return;
        }
        float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        mob.rotationYaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(desired - mob.rotationYaw), -3, 3);
        mob.renderYawOffset = mob.rotationYaw;
        float movement = (float) (speed * mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue() * .4);
        mob.setAIMoveSpeed(movement);
        if (mob.isInWater()) {
            mob.setMoveForward(movement);
            mob.motionY += movement * dy / distance * .6;
        } else {
            // No recoil-derived yaw and no alternating water/land controllers, even when facing away.
            mob.setMoveForward(
                Math.abs(MathHelper.wrapAngleTo180_float(desired - mob.rotationYaw)) < 45 ? movement : 0);
            mob.rotationYawHead = mob.rotationYaw;
        }
    }
}
