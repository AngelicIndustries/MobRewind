package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityWarpedMosco;

/** Cached flight intent, source acceleration, bounded heading. Never face recoil/collision velocity. */
public final class WarpedMoscoMoveHelper extends EntityMoveHelper {

    private final EntityWarpedMosco mob;
    private final ModernGroundMoveHelper ground;
    private double x, y, z, speed;
    private boolean active;

    public WarpedMoscoMoveHelper(EntityWarpedMosco mob) {
        super(mob);
        this.mob = mob;
        ground = new ModernGroundMoveHelper(mob);
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        if (!Double.isFinite(x + y + z + speed)) return;
        this.x = x;
        this.y = y;
        this.z = z;
        this.speed = MathHelper.clamp_double(speed, 0, 5);
        active = true;
        if (!mob.isFlying()) ground.setMoveTo(x, y, z, this.speed);
    }

    @Override
    public boolean isUpdating() {
        return active;
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    public void stop() {
        active = false;
        ground.stop();
    }

    @Override
    public void onUpdateMoveHelper() {
        if (mob.isNoAI()) {
            stop();
            return;
        }
        if (!mob.isFlying()) {
            float old = mob.rotationYaw;
            ground.onUpdateMoveHelper();
            mob.rotationYaw = old
                + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(mob.rotationYaw - old), -15, 15);
            active = false;
            return;
        }
        mob.setMoveForward(0);
        mob.moveStrafing = 0;
        if (!active) return;
        double dx = x - mob.posX, dy = y - mob.posY, dz = z - mob.posZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (distance < (mob.width * 2 + mob.height) / 3) {
            active = false;
            mob.motionX *= .5;
            mob.motionY *= .5;
            mob.motionZ *= .5;
            return;
        }
        double acceleration = speed * .7F * .05D / distance;
        mob.motionX += dx * acceleration;
        mob.motionY += dy * acceleration;
        mob.motionZ += dz * acceleration;
        if (dx * dx + dz * dz > .01) {
            float desired = (float) -Math.toDegrees(Math.atan2(dx, dz));
            mob.rotationYaw += MathHelper
                .clamp_float(MathHelper.wrapAngleTo180_float(desired - mob.rotationYaw), -15, 15);
        }
        mob.renderYawOffset = mob.rotationYaw;
    }
}
