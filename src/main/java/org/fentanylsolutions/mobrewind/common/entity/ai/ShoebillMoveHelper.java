/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityShoebill;

/** Cached ground/flight intent. External damage velocity never supplies the bird's facing. */
public final class ShoebillMoveHelper extends EntityMoveHelper {

    private final EntityShoebill bird;
    private final ModernGroundMoveHelper ground;
    private double x, y, z, speed;
    private boolean moving;

    public ShoebillMoveHelper(EntityShoebill bird) {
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
        if (!moving) ground.stop();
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

    public static float intentYaw(float current, double dx, double dz) {
        if (dx * dx + dz * dz < 1E-8) return current;
        float delta = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(dz, dx)) - 90 - current);
        return current + MathHelper.clamp_float(delta, -10, 10);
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
        if (dist < (bird.width * 2 + bird.height) / 3) {
            moving = false;
            bird.motionX *= .5;
            bird.motionY *= .5;
            bird.motionZ *= .5;
            return;
        }
        double acceleration = .035 * speed / dist;
        bird.motionX += dx * acceleration;
        bird.motionY += dy * acceleration;
        bird.motionZ += dz * acceleration;
        bird.rotationYaw = intentYaw(bird.rotationYaw, dx, dz);
        bird.renderYawOffset = bird.rotationYaw;
    }

    public String debugState() {
        return "moving=" + moving + " target=" + x + "," + y + "," + z + " speed=" + speed;
    }
}
