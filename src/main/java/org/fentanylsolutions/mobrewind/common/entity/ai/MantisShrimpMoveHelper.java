/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityMantisShrimp;

/** Cached land/sink-swim controllers; heading follows the path, never recoil or renderer displacement. */
public final class MantisShrimpMoveHelper extends EntityMoveHelper {

    private final EntityMantisShrimp shrimp;
    private final ModernGroundMoveHelper ground;
    private double x, y, z, speed;
    private boolean moving;

    public MantisShrimpMoveHelper(EntityMantisShrimp shrimp) {
        super(shrimp);
        this.shrimp = shrimp;
        ground = new ModernGroundMoveHelper(shrimp);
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
        ground.stop();
        shrimp.swimVertical = 0;
        shrimp.setAIMoveSpeed(0);
    }

    @Override
    public void onUpdateMoveHelper() {
        shrimp.setMoveForward(0);
        shrimp.moveStrafing = shrimp.swimVertical = 0;
        if (!moving || shrimp.isSitting()) {
            stop();
            return;
        }
        double dx = x - shrimp.posX, dy = y - shrimp.posY, dz = z - shrimp.posZ, horizontal = Math.hypot(dx, dz);
        if (dx * dx + dy * dy + dz * dz < .04) {
            stop();
            return;
        }
        if (!shrimp.isInWater()) {
            float old = shrimp.rotationYaw;
            ground.setMoveTo(x, y, z, speed);
            ground.onUpdateMoveHelper();
            float error = MathHelper.wrapAngleTo180_float(shrimp.rotationYaw - old);
            shrimp.rotationYaw = old + MathHelper.clamp_float(error, -10, 10);
            // Turn in place for distant rear-facing waypoints instead of walking backward off the shore.
            if (Math.abs(error) > 60) shrimp.setMoveForward(0);
            shrimp.rotationPitch = approach(shrimp.rotationPitch, 0, 5);
        } else {
            float error = 0;
            if (horizontal > .1) {
                float wanted = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
                error = MathHelper.wrapAngleTo180_float(wanted - shrimp.rotationYaw);
                shrimp.rotationYaw += MathHelper.clamp_float(error, -10, 10);
            }
            float desired = (float) (speed * 3
                * shrimp.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue());
            if (dy > 0 && shrimp.isCollidedHorizontally) {
                if (shrimp.motionY < .16) shrimp.motionY = Math.min(.16, shrimp.motionY + .08);
            } else shrimp.motionY += shrimp.getAIMoveSpeed() * MathHelper.clamp_double(dy, -2, 2) * .6;
            shrimp.setAIMoveSpeed(desired * .02F);
            float pitch = MathHelper.clamp_float((float) -Math.toDegrees(Math.atan2(dy, horizontal)), -85, 85);
            shrimp.rotationPitch = approach(shrimp.rotationPitch, pitch, 5);
            double radians = Math.toRadians(shrimp.rotationPitch);
            // Local arrival throttle prevents tight circles around adjacent mining/follow waypoints.
            float align = (float) (Math.max(0, Math.cos(Math.toRadians(error))) * Math.min(1, horizontal));
            shrimp.setMoveForward((float) Math.cos(radians) * desired * align);
            shrimp.swimVertical = (float) -Math.sin(radians) * desired;
        }
        shrimp.renderYawOffset = shrimp.rotationYaw;
        shrimp.rotationYawHead = shrimp.rotationYaw;
    }

    private static float approach(float value, float target, float step) {
        return value + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(target - value), -step, step);
    }
}
