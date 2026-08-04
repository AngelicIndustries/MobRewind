/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;

public final class BoneSerpentAIMeleeJump extends EntityAIBase {

    private final EntityBoneSerpent serpent;
    private int attackCooldown;

    public BoneSerpentAIMeleeJump(EntityBoneSerpent serpent) {
        this.serpent = serpent;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        return serpent.getAttackTarget() != null && !serpent.onGround
            && serpent.isInLiquid()
            && serpent.jumpCooldown == 0;
    }

    @Override
    public void startExecuting() {
        EntityLivingBase target = serpent.getAttackTarget();
        if (target == null) return;
        double deltaX = target.posX - serpent.posX;
        double deltaZ = target.posZ - serpent.posZ;
        double distanceSquared = deltaX * deltaX + deltaZ * deltaZ;
        if (distanceSquared < 150) {
            serpent.faceEntity(target, 260, 30);
            double smoothX = Math.min(Math.abs(deltaX), 1);
            double smoothZ = Math.min(Math.abs(deltaZ), 1);
            serpent.motionX += deltaX * 0.09D * smoothX;
            serpent.motionY += 1 + serpent.getRNG()
                .nextFloat() * 0.8F;
            serpent.motionZ += deltaZ * 0.09D * smoothZ;
            serpent.getNavigator()
                .clearPathEntity();
            serpent.jumpCooldown = serpent.getRNG()
                .nextInt(32) + 64;
        } else {
            serpent.getMoveHelper()
                .setMoveTo(target.posX, target.posY, target.posZ, 1);
        }
    }

    @Override
    public boolean continueExecuting() {
        double verticalMotionSquared = serpent.motionY * serpent.motionY;
        return serpent.getAttackTarget() != null && serpent.jumpCooldown > 0
            && (verticalMotionSquared >= 0.03F || serpent.rotationPitch == 0
                || Math.abs(serpent.rotationPitch) >= 10
                || !serpent.isInWater())
            && !serpent.onGround;
    }

    @Override
    public void updateTask() {
        if (attackCooldown > 0) --attackCooldown;
        EntityLivingBase target = serpent.getAttackTarget();
        if (target != null && serpent.getDistanceToEntity(target) < 3 && attackCooldown <= 0) {
            serpent.attackEntityAsMob(target);
            attackCooldown = 20;
        }
        updatePitch();
    }

    @Override
    public void resetTask() {
        serpent.rotationPitch = 0;
        attackCooldown = 0;
    }

    private void updatePitch() {
        double horizontal = Math.sqrt(serpent.motionX * serpent.motionX + serpent.motionZ * serpent.motionZ);
        double length = Math.sqrt(horizontal * horizontal + serpent.motionY * serpent.motionY);
        if (length > 1.0E-5D) {
            serpent.rotationPitch = (float) (Math.signum(-serpent.motionY) * Math.acos(horizontal / length)
                * 180
                / Math.PI);
        }
    }
}
