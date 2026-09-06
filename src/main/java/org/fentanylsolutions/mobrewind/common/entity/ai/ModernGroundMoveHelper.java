package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

/** Modern 90-degree intent steering and transient strafing, with one writer and swept collision checks. */
public final class ModernGroundMoveHelper extends EntityMoveHelper {

    private final EntityLiving mob;
    private double x, y, z, speed;
    private int mode;
    private float forward, side;

    public ModernGroundMoveHelper(EntityLiving mob) {
        super(mob);
        this.mob = mob;
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.speed = speed;
        mode = 1;
    }

    @Override
    public boolean isUpdating() {
        return mode == 1;
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    public void strafe(float forward, float side) {
        this.forward = forward;
        this.side = side;
        mode = 2;
    }

    public void stop() {
        mode = 0;
        mob.setMoveForward(0);
        mob.moveStrafing = 0;
    }

    @Override
    public void onUpdateMoveHelper() {
        int current = mode;
        mode = 0;
        mob.setMoveForward(0);
        mob.moveStrafing = 0;
        float attribute = (float) mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue();
        if (current == 2) {
            float movement = attribute * .25F;
            double yaw = Math.toRadians(mob.rotationYaw),
                dx = (side * Math.cos(yaw) - forward * Math.sin(yaw)) * movement,
                dz = (forward * Math.cos(yaw) + side * Math.sin(yaw)) * movement;
            if (!mob.worldObj.getCollidingBoundingBoxes(mob, mob.boundingBox.addCoord(dx, 0, dz))
                .isEmpty()) {
                forward = 1;
                side = 0;
            }
            mob.setAIMoveSpeed(movement);
            mob.setMoveForward(forward);
            mob.moveStrafing = side;
        } else if (current == 1) {
            double dx = x - mob.posX, dy = y - mob.posY, dz = z - mob.posZ;
            if (dx * dx + dy * dy + dz * dz < 2.5E-7) return;
            float desired = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90;
            float difference = MathHelper.wrapAngleTo180_float(desired - mob.rotationYaw);
            double retain = ModernFastMobSteering.momentumRetention(Math.abs(difference));
            mob.motionX *= retain;
            mob.motionZ *= retain;
            mob.rotationYaw += MathHelper.clamp_float(difference, -90, 90);
            mob.setAIMoveSpeed((float) speed * attribute);
            if (dy > mob.stepHeight && dx * dx + dz * dz < Math.max(1, mob.width)) mob.getJumpHelper()
                .setJumping();
        }
    }
}
