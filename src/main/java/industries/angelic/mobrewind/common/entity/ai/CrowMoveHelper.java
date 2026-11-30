/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import industries.angelic.mobrewind.common.entity.EntityCrow;

/** Cached land/air control, with destination yaw and bounded vertical braking. */
public final class CrowMoveHelper extends EntityMoveHelper {

    private final EntityCrow bird;
    private final ModernGroundMoveHelper ground;
    private double x, y, z, speed;
    private boolean moving;

    public CrowMoveHelper(EntityCrow bird) {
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

    public static double verticalAcceleration(double distance, double velocity, double speed) {
        double desired = MathHelper.clamp_double(distance * .15, -.45 * speed, .45 * speed);
        return MathHelper.clamp_double(desired / .98 - velocity, -.035 * speed, .035 * speed);
    }

    @Override
    public void onUpdateMoveHelper() {
        if (!bird.free() || bird.isSitting()) {
            stop();
            return;
        }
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
            stop();
            bird.motionX *= .5;
            bird.motionY *= .5;
            bird.motionZ *= .5;
            return;
        }
        double accel = .035 * speed / dist;
        bird.motionX += dx * accel;
        bird.motionZ += dz * accel;
        bird.motionY += verticalAcceleration(dy, bird.motionY, speed);
        bird.rotationYaw = intentYaw(bird.rotationYaw, dx, dz);
        bird.renderYawOffset = bird.rotationYaw;
    }

    public String debugState() {
        return moving + " target=" + x + "," + y + "," + z + " speed=" + speed;
    }

    /** Turns at most 10 degrees a tick toward where it is going. */
    private static float intentYaw(float yaw, double dx, double dz) {
        if (dx * dx + dz * dz < 1E-8) return yaw;
        float d = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(dz, dx)) - 90 - yaw);
        return yaw + MathHelper.clamp_float(d, -10, 10);
    }
}
