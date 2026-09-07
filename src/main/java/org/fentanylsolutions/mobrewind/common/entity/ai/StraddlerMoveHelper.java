package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityStraddler;

/** One intent-yaw writer for ground/lava navigation and combat strafing. */
public final class StraddlerMoveHelper extends EntityMoveHelper {

    private final EntityStraddler mob;
    private double x, y, z, speed;
    private float forward, side;
    private int mode;
    private EntityLivingBase facing;

    public StraddlerMoveHelper(EntityStraddler mob) {
        super(mob);
        this.mob = mob;
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.speed = speed;
        mode = speed > 0 ? 1 : 0;
    }

    @Override
    public boolean isUpdating() {
        return mode != 0;
    }

    @Override
    public double getSpeed() {
        return speed;
    }

    public void strafe(float forward, float side, EntityLivingBase target) {
        this.forward = forward;
        this.side = side;
        facing = target;
        mode = 2;
    }

    public void stop() {
        mode = 0;
        facing = null;
        mob.setMoveForward(0);
        mob.moveStrafing = 0;
    }

    @Override
    public void onUpdateMoveHelper() {
        int current = mode;
        mode = 0;
        mob.setMoveForward(0);
        mob.moveStrafing = 0;
        if (mob.isNoAI() || current == 0) return;
        double dx = x - mob.posX, dz = z - mob.posZ;
        if (current == 2 && facing != null) {
            dx = facing.posX - mob.posX;
            dz = facing.posZ - mob.posZ;
        }
        if (dx * dx + dz * dz > 1E-8) {
            float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            mob.rotationYaw += MathHelper
                .clamp_float(MathHelper.wrapAngleTo180_float(desired - mob.rotationYaw), -15, 15);
        }
        if (current == 2) {
            mob.setAIMoveSpeed(
                (float) mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue() * .25F);
            mob.setMoveForward(forward);
            mob.moveStrafing = side;
            double yaw = Math.toRadians(mob.rotationYaw), sx = (side * Math.cos(yaw) - forward * Math.sin(yaw)) * .1,
                sz = (forward * Math.cos(yaw) + side * Math.sin(yaw)) * .1;
            if (!mob.worldObj.getCollidingBoundingBoxes(mob, mob.boundingBox.addCoord(sx, 0, sz))
                .isEmpty()) {
                mob.moveStrafing = 0;
                mob.setMoveForward(0);
            }
        } else if (dx * dx + dz * dz > .04) {
            float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            if (Math.abs(MathHelper.wrapAngleTo180_float(desired - mob.rotationYaw)) < 60) mob.setAIMoveSpeed(
                (float) (speed * mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue()));
            if (y - mob.posY > mob.stepHeight && dx * dx + dz * dz < Math.max(1, mob.width)) mob.getJumpHelper()
                .setJumping();
        }
    }
}
