/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityMimicube;

/** One-shot modern move/strafe intent with source ground jump scheduling. */
public final class MimicubeMoveHelper extends EntityMoveHelper {

    private final EntityMimicube cube;
    private double x, y, z, speed;
    private int mode, jumpDelay;
    private float forward, side;

    public MimicubeMoveHelper(EntityMimicube cube) {
        super(cube);
        this.cube = cube;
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
        return mode != 0;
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

    @Override
    public void onUpdateMoveHelper() {
        float attribute = (float) cube.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .getAttributeValue();
        if (cube.onGround) {
            cube.setAIMoveSpeed((float) speed * attribute);
            if (jumpDelay-- <= 0 && mode != 0) {
                jumpDelay = 10 + cube.getRNG()
                    .nextInt(20);
                if (cube.getAttackTarget() != null) jumpDelay /= 3;
                cube.getJumpHelper()
                    .setJumping();
                cube.playSound("mobrewind:entity.mimicube.jump", 1, 1);
            } else {
                cube.moveStrafing = 0;
                cube.setMoveForward(0);
                cube.setAIMoveSpeed(0);
            }
        }
        int operation = mode;
        mode = 0;
        if (operation == 1) {
            double dx = x - cube.posX, dy = y - cube.posY, dz = z - cube.posZ;
            if (dx * dx + dy * dy + dz * dz < 2.5E-7) {
                cube.setMoveForward(0);
                return;
            }
            float wanted = (float) (Math.atan2(dz, dx) * 180 / Math.PI) - 90;
            cube.rotationYaw += MathHelper
                .clamp_float(MathHelper.wrapAngleTo180_float(wanted - cube.rotationYaw), -90, 90);
            cube.setAIMoveSpeed((float) speed * attribute);
            if (dy > cube.stepHeight && dx * dx + dz * dz < Math.max(1, cube.width)) cube.getJumpHelper()
                .setJumping();
        } else if (operation == 2) {
            float amount = attribute * .25F;
            float length = Math.max(1, MathHelper.sqrt_float(forward * forward + side * side));
            double yaw = Math.toRadians(cube.rotationYaw);
            double dx = (side * Math.cos(yaw) - forward * Math.sin(yaw)) * amount / length;
            double dz = (forward * Math.cos(yaw) + side * Math.sin(yaw)) * amount / length;
            if (!cube.worldObj.getCollidingBoundingBoxes(cube, cube.boundingBox.addCoord(dx, 0, dz))
                .isEmpty()) {
                forward = 1;
                side = 0;
            }
            cube.setAIMoveSpeed(amount);
            cube.setMoveForward(forward);
            cube.moveStrafing = side;
        } else cube.setMoveForward(0);
    }
}
