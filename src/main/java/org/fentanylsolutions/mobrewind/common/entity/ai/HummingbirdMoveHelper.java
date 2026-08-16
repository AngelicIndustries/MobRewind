/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityMoveHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityHummingbird;

/** Three-dimensional acceleration controller corresponding to the source {@code FlightMoveController}. */
public final class HummingbirdMoveHelper extends EntityMoveHelper {

    private static final double GENERAL_SPEED = 1.5D;
    private final EntityHummingbird bird;
    private double targetX;
    private double targetY;
    private double targetZ;
    private double speed;
    private boolean updating;

    public HummingbirdMoveHelper(EntityHummingbird bird) {
        super(bird);
        this.bird = bird;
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
        double dx = targetX - bird.posX;
        double dy = targetY - bird.posY;
        double dz = targetZ - bird.posZ;
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        double stoppingDistance = (bird.width + bird.height + bird.width) / 3.0D;
        if (distanceSquared < stoppingDistance * stoppingDistance) {
            updating = false;
            bird.motionX *= 0.5D;
            bird.motionY *= 0.5D;
            bird.motionZ *= 0.5D;
            return;
        }

        double distance = Math.sqrt(distanceSquared);
        double acceleration = acceleration(speed);
        bird.motionX += dx / distance * acceleration;
        bird.motionY += dy / distance * acceleration;
        bird.motionZ += dz / distance * acceleration;
        bird.rotationYaw = yawForMotion(bird.motionX, bird.motionZ);
        bird.renderYawOffset = bird.rotationYaw;
        bird.rotationYawHead = bird.rotationYaw;
    }

    static double acceleration(double speedModifier) {
        return speedModifier * GENERAL_SPEED * 0.05D;
    }

    static float yawForMotion(double motionX, double motionZ) {
        return (float) -(Math.atan2(motionX, motionZ) * 180 / Math.PI);
    }
}
