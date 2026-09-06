/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntitySoulVulture;

/** One cached controller, intent yaw only; damage impulses never drive model orientation. */
public final class SoulVultureMoveHelper extends EntityMoveHelper {

    private final EntitySoulVulture bird;
    private final ModernGroundMoveHelper ground;
    private double x, y, z, speed;
    private boolean moving;

    public SoulVultureMoveHelper(EntitySoulVulture bird) {
        super(bird);
        this.bird = bird;
        ground = new ModernGroundMoveHelper(bird);
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.speed = speed;
        moving = speed > 0;
        if (!bird.isFlying()) ground.setMoveTo(x, y, z, speed);
    }

    public void stop() {
        moving = false;
        ground.stop();
    }

    @Override
    public boolean isUpdating() {
        return bird.isFlying() ? moving : ground.isUpdating();
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    public static float intentYaw(float yaw, double dx, double dz) {
        if (dx * dx + dz * dz < 1E-8) return yaw;
        float d = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(dz, dx)) - 90 - yaw);
        return yaw + MathHelper.clamp_float(d, -10, 10);
    }

    @Override
    public void onUpdateMoveHelper() {
        if (!bird.isFlying()) {
            ground.onUpdateMoveHelper();
            return;
        }
        bird.setMoveForward(0);
        bird.moveStrafing = 0;
        bird.setAIMoveSpeed(0);
        if (!moving) return;
        double dx = x - bird.posX, dy = y - bird.posY, dz = z - bird.posZ,
            dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < .3) {
            stop();
            bird.motionX *= .5;
            bird.motionY *= .5;
            bird.motionZ *= .5;
            return;
        }
        double a = speed * .05 / dist;
        bird.motionX += dx * a;
        bird.motionY += dy * a;
        bird.motionZ += dz * a;
        bird.rotationYaw = intentYaw(bird.rotationYaw, dx, dz);
        bird.renderYawOffset = bird.rotationYaw;
    }

    public String debugState() {
        return moving + " target=" + x + "," + y + "," + z + " speed=" + speed;
    }
}
