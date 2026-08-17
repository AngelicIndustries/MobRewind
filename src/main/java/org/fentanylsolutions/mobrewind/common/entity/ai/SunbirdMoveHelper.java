/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityMoveHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntitySunbird;

/** Three-dimensional acceleration controller corresponding to the source Sunbird move controller. */
public final class SunbirdMoveHelper extends EntityMoveHelper {

    private final EntitySunbird sunbird;
    private double targetX;
    private double targetY;
    private double targetZ;
    private double speed;
    private boolean updating;

    public SunbirdMoveHelper(EntitySunbird sunbird) {
        super(sunbird);
        this.sunbird = sunbird;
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
    }

    public void stop() {
        updating = false;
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

    @Override
    public void onUpdateMoveHelper() {
        if (!updating) return;
        double dx = targetX - sunbird.posX;
        double dy = targetY - sunbird.posY;
        double dz = targetZ - sunbird.posZ;
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        double stoppingDistance = averageSize(sunbird.width, sunbird.height);
        if (distanceSquared < stoppingDistance * stoppingDistance) {
            updating = false;
            sunbird.motionX *= 0.5D;
            sunbird.motionY *= 0.5D;
            sunbird.motionZ *= 0.5D;
            return;
        }

        double distance = Math.sqrt(distanceSquared);
        double acceleration = acceleration(speed);
        sunbird.motionX += dx / distance * acceleration;
        sunbird.motionY += dy / distance * acceleration;
        sunbird.motionZ += dz / distance * acceleration;
        // Face the controller's intent, not the total velocity. Damage knockback is an external impulse and can
        // remain in the velocity vector after hurtTime reaches zero; using it caused a snap followed by a reverse
        // turn as the controller gradually cancelled the recoil.
        float yaw = yawForIntent(dx, dz, sunbird.rotationYaw);
        sunbird.rotationYaw = yaw;
        sunbird.renderYawOffset = yaw;
    }

    static double acceleration(double speedModifier) {
        return speedModifier * 0.05D;
    }

    static double averageSize(float width, float height) {
        return (width + height + width) / 3.0D;
    }

    static float yawForMotion(double motionX, double motionZ) {
        return (float) -(Math.atan2(motionX, motionZ) * 180D / Math.PI);
    }

    static float yawForIntent(double targetDeltaX, double targetDeltaZ, float fallbackYaw) {
        if (targetDeltaX * targetDeltaX + targetDeltaZ * targetDeltaZ < 1.0E-8D) return fallbackYaw;
        return yawForMotion(targetDeltaX, targetDeltaZ);
    }
}
