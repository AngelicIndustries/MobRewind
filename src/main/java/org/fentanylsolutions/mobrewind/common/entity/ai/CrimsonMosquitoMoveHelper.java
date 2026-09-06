/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityMoveHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityCrimsonMosquito;

/** Three-dimensional acceleration controller used by the Crimson Mosquito. */
public final class CrimsonMosquitoMoveHelper extends EntityMoveHelper {

    private final EntityCrimsonMosquito mosquito;
    private double targetX;
    private double targetY;
    private double targetZ;
    private double speed;
    private boolean updating;

    public CrimsonMosquitoMoveHelper(EntityCrimsonMosquito mosquito) {
        super(mosquito);
        this.mosquito = mosquito;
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
        if (!updating || !mosquito.isFlying()) return;
        double dx = targetX - mosquito.posX;
        // Goals measure arrival from Entity.posY, as does the pinned MoveControl. Measuring from the hitbox center can
        // make the controller stop outside the goal's firing radius and strand a blood-filled Mosquito indefinitely.
        double dy = targetY - mosquito.posY;
        double dz = targetZ - mosquito.posZ;
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        double stoppingDistance = averageSize(mosquito.width, mosquito.height);
        if (distanceSquared < stoppingDistance * stoppingDistance) {
            updating = false;
            mosquito.motionX *= 0.5D;
            mosquito.motionY *= 0.5D;
            mosquito.motionZ *= 0.5D;
            return;
        }

        double distance = Math.sqrt(distanceSquared);
        double acceleration = acceleration(speed, mosquito.isSick());
        mosquito.motionX += dx / distance * acceleration;
        mosquito.motionY += dy / distance * acceleration;
        mosquito.motionZ += dz / distance * acceleration;

        // Face intent instead of the accumulated velocity. Knockback and collision impulses otherwise make a flying
        // mob alternate around zero several times per second—the same yaw-axis tweak found and fixed on Sunbirds and
        // beached Orcas during parity testing.
        EntityLivingBase attackTarget = mosquito.getAttackTarget();
        double facingX = attackTarget == null ? dx : attackTarget.posX - mosquito.posX;
        double facingZ = attackTarget == null ? dz : attackTarget.posZ - mosquito.posZ;
        float yaw = yawForIntent(facingX, facingZ, mosquito.rotationYaw);
        mosquito.rotationYaw = yaw;
        mosquito.renderYawOffset = yaw;
        mosquito.rotationYawHead = yaw;
    }

    static double acceleration(double speedModifier, boolean sick) {
        if (sick && speedModifier >= 1) speedModifier = 0.35D;
        return speedModifier * 0.05D;
    }

    static double averageSize(float width, float height) {
        return (width + height + width) / 3.0D;
    }

    static float yawForIntent(double targetDeltaX, double targetDeltaZ, float fallbackYaw) {
        if (targetDeltaX * targetDeltaX + targetDeltaZ * targetDeltaZ < 1.0E-8D) return fallbackYaw;
        return (float) -(Math.atan2(targetDeltaX, targetDeltaZ) * 180D / Math.PI);
    }
}
