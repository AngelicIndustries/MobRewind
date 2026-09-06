/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntitySeal;

/** A single cached path-intent yaw, never inferred from impact or shoreline recoil. */
public final class SealMoveHelper extends EntityMoveHelper {

    private final EntitySeal seal;
    private double x, y, z, speed;
    private boolean moving;

    public SealMoveHelper(EntitySeal seal) {
        super(seal);
        this.seal = seal;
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

    @Override
    public void onUpdateMoveHelper() {
        seal.setMoveForward(0);
        seal.setAIMoveSpeed(0);
        if (seal.isInWater()) seal.motionY += .005;
        if (!moving || seal.isBasking()) return;
        double dx = x - seal.posX, dy = y - seal.posY, dz = z - seal.posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < .35) {
            moving = false;
            return;
        }
        float difference = 0;
        if (dx * dx + dz * dz > .01) {
            float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            difference = MathHelper.wrapAngleTo180_float(desired - seal.rotationYaw);
            float limit = seal.isInWater() ? 3 : 10;
            seal.rotationYaw += MathHelper.clamp_float(difference, -limit, limit);
        }
        seal.renderYawOffset = seal.rotationYaw;
        float movement = (float) (speed * seal.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue() * (seal.isInWater() ? .6 : 1));
        seal.setAIMoveSpeed(movement);
        float forward = seal.isInWater() ? movement * waterAlignment(difference, distance, Math.hypot(dx, dz))
            : Math.abs(difference) < 45 ? movement : 0;
        seal.setMoveForward(forward);
        if (seal.isInWater()) {
            seal.motionY += movement * dy / distance * .6;
            if (dy > .4 && seal.isCollidedHorizontally && seal.motionY < .12) seal.motionY = .12;
        } else if (dy > .6 && seal.onGround && Math.abs(difference) < 45) seal.getJumpHelper()
            .setJumping();
    }

    public static float waterAlignment(float yawError, double distance, double horizontal) {
        if (horizontal < .2) return 0;
        // A fixed forward throttle can orbit a close waypoint forever at 3 degrees/tick.
        return (float) (Math.max(0, Math.cos(Math.toRadians(yawError))) * Math.min(1, distance / 2));
    }

    public String debugState() {
        return "moving=" + moving + " target=" + x + "," + y + "," + z + " speed=" + speed;
    }
}
