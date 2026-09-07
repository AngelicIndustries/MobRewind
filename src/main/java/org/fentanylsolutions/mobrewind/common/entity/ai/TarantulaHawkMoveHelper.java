package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk;

/** One intended heading for walking and erratic flight; neither recoil nor interpolation becomes steering input. */
public final class TarantulaHawkMoveHelper extends EntityMoveHelper {

    private final EntityTarantulaHawk hawk;
    private double x, y, z, speed;
    private boolean moving;

    public TarantulaHawkMoveHelper(EntityTarantulaHawk a) {
        super(a);
        hawk = a;
    }

    public void setMoveTo(double x, double y, double z, double speed) {
        if (!Double.isFinite(x + y + z + speed)) {
            stop();
            return;
        }
        this.x = x;
        this.y = y;
        this.z = z;
        this.speed = speed;
        moving = speed > 0;
    }

    public boolean isUpdating() {
        return moving;
    }

    public double getSpeed() {
        return speed;
    }

    public void stop() {
        moving = false;
        hawk.setMoveForward(0);
        hawk.setAIMoveSpeed(0);
    }

    public static float heading(float yaw, double dx, double dz) {
        if (dx * dx + dz * dz < .01) return yaw;
        float wanted = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        return yaw + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(wanted - yaw), -15, 15);
    }

    public void onUpdateMoveHelper() {
        hawk.setMoveForward(0);
        hawk.moveStrafing = 0;
        hawk.setAIMoveSpeed(0);
        if (!moving || !hawk.mayMove()) {
            stop();
            return;
        }
        double dx = x - hawk.posX, dy = y - hawk.posY, dz = z - hawk.posZ, h = dx * dx + dz * dz, d = h + dy * dy;
        if (hawk.isFlying() ? d < (hawk.isLanding() ? .0064 : .36) : h < .04 && Math.abs(dy) < .6) {
            stop();
            hawk.motionX *= .5;
            hawk.motionZ *= .5;
            if (hawk.isFlying()) hawk.motionY *= .5;
            return;
        }
        hawk.rotationYaw = heading(hawk.rotationYaw, dx, dz);
        hawk.renderYawOffset = hawk.rotationYaw;
        float wanted = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
        float delta = h < .01 ? 0 : MathHelper.wrapAngleTo180_float(wanted - hawk.rotationYaw);
        if (hawk.isFlying()) {
            double len = Math.sqrt(d), accel = speed * .05;
            if (Math.abs(delta) > 75) {
                hawk.motionX *= .7;
                hawk.motionZ *= .7;
            } else {
                double strafe = hawk.isLanding() ? 0 : Math.sin(hawk.ticksExisted * .2) * 2 * .003 * Math.min(len, 100);
                double angle = Math.toRadians(hawk.rotationYaw + 90);
                hawk.motionX += dx / len * accel + Math.sin(Math.PI + angle) * strafe;
                hawk.motionZ += dz / len * accel + Math.cos(angle) * strafe;
            }
            hawk.motionY += dy / len * accel;
        } else {
            moving = false;
            double align = Math.max(0, Math.cos(Math.toRadians(delta)));
            hawk.setAIMoveSpeed(
                (float) (speed * align
                    * Math.min(1, Math.sqrt(h) * 2)
                    * hawk.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue()));
            if (dy > hawk.stepHeight && h < Math.max(1, hawk.width)) hawk.getJumpHelper()
                .setJumping();
        }
    }
}
