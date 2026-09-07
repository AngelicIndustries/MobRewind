/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntitySpectre;

/** One cached intent controller. Recoil, leash forces and remote interpolation never write heading. */
public final class SpectreMoveHelper extends EntityMoveHelper {

    private final EntitySpectre bird;
    private double x, y, z, speed;
    private boolean moving;

    public SpectreMoveHelper(EntitySpectre b) {
        super(b);
        bird = b;
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.speed = speed;
        moving = speed > 0 && Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
    }

    @Override
    public boolean isUpdating() {
        return moving;
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    public void stop(boolean damp) {
        moving = false;
        if (damp) {
            bird.motionX *= .5;
            bird.motionY *= .5;
            bird.motionZ *= .5;
        }
        bird.setMoveForward(0);
        bird.moveStrafing = 0;
    }

    public static float intentYaw(float yaw, double dx, double dz) {
        if (dx * dx + dz * dz < 1E-8) return yaw;
        return yaw + MathHelper.clamp_float(
            MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(dz, dx)) - 90 - yaw),
            -10,
            10);
    }

    @Override
    public void onUpdateMoveHelper() {
        bird.setMoveForward(0);
        bird.moveStrafing = 0;
        if (!moving) return;
        double dx = x - bird.posX, dy = y - bird.posY, dz = z - bird.posZ, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d < .3) {
            stop(true);
            return;
        }
        double scale = speed * .05 / d;
        bird.motionX += dx * scale;
        bird.motionY += verticalAcceleration(bird.motionY, dy, speed);
        bird.motionZ += dz * scale;
        bird.rotationYaw = intentYaw(bird.rotationYaw, dx, dz);
        bird.renderYawOffset = bird.rotationYaw;
    }

    /** Intangible carriers must brake before a new lower surface target, not coast through it. */
    public static double verticalAcceleration(double velocity, double remaining, double speed) {
        double desired = MathHelper.clamp_double(remaining * .12, -.65 * speed, .65 * speed);
        return MathHelper.clamp_double(desired / .98 - velocity, -.05 * speed, .05 * speed);
    }
}
