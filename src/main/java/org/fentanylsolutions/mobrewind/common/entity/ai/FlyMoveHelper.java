/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityFly;

/** Three-dimensional flight controller corresponding to the source's {@code FlyingMoveControl}. */
public final class FlyMoveHelper extends EntityMoveHelper {

    private final EntityFly fly;
    private double targetX;
    private double targetY;
    private double targetZ;
    private double speed;
    private boolean updating;
    private boolean flightEngaged;

    public FlyMoveHelper(EntityFly fly) {
        super(fly);
        this.fly = fly;
    }

    @Override
    public boolean isUpdating() {
        return updating;
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        targetX = x;
        targetY = y;
        targetZ = z;
        this.speed = speed;
        updating = true;
        flightEngaged = true;
    }

    public boolean isTargetNear(double x, double y, double z, double tolerance) {
        double dx = targetX - x;
        double dy = targetY - y;
        double dz = targetZ - z;
        return updating && dx * dx + dy * dy + dz * dz <= tolerance * tolerance;
    }

    public boolean hasEngagedFlight() {
        return flightEngaged;
    }

    public double getTargetX() {
        return targetX;
    }

    public double getTargetY() {
        return targetY;
    }

    public double getTargetZ() {
        return targetZ;
    }

    public void stop() {
        updating = false;
    }

    @Override
    public void onUpdateMoveHelper() {
        if (!updating) return;
        double dx = targetX - fly.posX;
        double dy = targetY - (fly.boundingBox.minY + fly.height * 0.5D);
        double dz = targetZ - fly.posZ;
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        if (distanceSquared < 0.04D) {
            updating = false;
            return;
        }

        double distance = Math.sqrt(distanceSquared);
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
        double desiredSpeed = desiredVelocity(speed, fly.onGround);
        double blend = 0.2D;
        fly.motionX += (dx / distance * desiredSpeed - fly.motionX) * blend;
        fly.motionY += (dy / distance * desiredSpeed - fly.motionY) * blend;
        fly.motionZ += (dz / distance * desiredSpeed - fly.motionZ) * blend;

        float targetYaw = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90;
        float targetPitch = (float) -(Math.atan2(dy, horizontalDistance) * 180 / Math.PI);
        fly.rotationYaw = limitAngle(fly.rotationYaw, targetYaw, 90);
        fly.rotationPitch = limitAngle(fly.rotationPitch, targetPitch, 20);
        fly.renderYawOffset = fly.rotationYaw;
        fly.rotationYawHead = fly.rotationYaw;
        if (fly.isCollidedHorizontally || fly.isCollidedVertically && !fly.onGround) {
            fly.motionY = dy > 0 ? -0.05D : 0.1D;
            updating = false;
        }
    }

    static double desiredVelocity(double speedModifier, boolean onGround) {
        return speedModifier * (onGround ? 0.25D : 0.8D) * 0.25D;
    }

    static float limitAngle(float current, float target, float maximum) {
        float difference = MathHelper.wrapAngleTo180_float(target - current);
        if (difference > maximum) difference = maximum;
        if (difference < -maximum) difference = -maximum;
        return current + difference;
    }
}
