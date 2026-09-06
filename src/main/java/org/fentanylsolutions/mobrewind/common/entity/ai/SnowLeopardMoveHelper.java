package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntitySnowLeopard;

/** Intent-only ground facing, yielding entirely to the ballistic pounce. */
public final class SnowLeopardMoveHelper extends EntityMoveHelper {

    private final EntitySnowLeopard cat;
    private double x, y, z, speed;
    private boolean moving;

    public SnowLeopardMoveHelper(EntitySnowLeopard cat) {
        super(cat);
        this.cat = cat;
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
        cat.setMoveForward(0);
        cat.moveStrafing = 0;
    }

    public static float intentYaw(float yaw, double dx, double dz) {
        if (dx * dx + dz * dz < 1E-8) return yaw;
        float d = MathHelper.wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(dz, dx)) - 90 - yaw);
        return yaw + MathHelper.clamp_float(d, -12, 12);
    }

    @Override
    public void onUpdateMoveHelper() {
        cat.setMoveForward(0);
        cat.moveStrafing = 0;
        if (!moving || cat.isResting() || cat.isLeaping()) {
            moving = false;
            return;
        }
        moving = false;
        double dx = x - cat.posX, dz = z - cat.posZ;
        if (dx * dx + dz * dz < .0025) return;
        cat.rotationYaw = intentYaw(cat.rotationYaw, dx, dz);
        cat.renderYawOffset = cat.rotationYaw;
        double desired = Math.toDegrees(Math.atan2(dz, dx)) - 90, align = Math
            .max(0, Math.cos(Math.toRadians(MathHelper.wrapAngleTo180_float((float) desired - cat.rotationYaw))));
        double distanceThrottle = Math.min(1, Math.sqrt(dx * dx + dz * dz) / .4);
        cat.setAIMoveSpeed(
            (float) (speed * align
                * distanceThrottle
                * cat.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue()));
        if (y - cat.posY > cat.stepHeight && dx * dx + dz * dz < Math.max(1, cat.width)) cat.getJumpHelper()
            .setJumping();
    }
}
