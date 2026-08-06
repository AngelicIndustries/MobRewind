/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;

/** Amphibious move controller with genuine vertical steering in water and vanilla-equivalent land steering. */
public final class CrocodileMoveHelper extends EntityMoveHelper {

    private final EntityCrocodile crocodile;
    private double targetX;
    private double targetY;
    private double targetZ;
    private double speed;
    private boolean updating;

    public CrocodileMoveHelper(EntityCrocodile crocodile) {
        super(crocodile);
        this.crocodile = crocodile;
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

    @Override
    public void onUpdateMoveHelper() {
        crocodile.setMoveForward(0);
        if (crocodile.isInWater()) crocodile.motionY += 0.005D;
        if (crocodile.shouldStopMoving()) {
            updating = false;
            crocodile.setAIMoveSpeed(0);
            return;
        }
        if (!updating) return;
        updating = false;
        double dx = targetX - crocodile.posX;
        double dy = targetY - (crocodile.boundingBox.minY + crocodile.height * 0.5D);
        double dz = targetZ - crocodile.posZ;
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        if (distanceSquared < 2.500000277905201E-7D) return;

        float targetYaw = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90;
        crocodile.rotationYaw = limitAngle(crocodile.rotationYaw, targetYaw, crocodile.isInWater() ? 3 : 30);
        double movement = speed * crocodile.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue();
        if (crocodile.isInWater()) {
            float swimSpeed = (float) movement * 0.4F;
            // Legacy water travel applies a separate 0.04 acceleration factor, so feed the unscaled movement value
            // forward while retaining the upstream 0.4-scaled speed for vertical steering.
            crocodile.setAIMoveSpeed((float) movement);
            double distance = Math.sqrt(distanceSquared);
            crocodile.motionY += swimSpeed * dy / distance * 0.6D;
        } else {
            crocodile.setAIMoveSpeed((float) movement);
            if (dy > 0 && dx * dx + dz * dz < 1) crocodile.getJumpHelper()
                .setJumping();
        }
    }

    private static float limitAngle(float current, float target, float maximum) {
        float difference = MathHelper.wrapAngleTo180_float(target - current);
        if (difference > maximum) difference = maximum;
        if (difference < -maximum) difference = -maximum;
        return current + difference;
    }
}
