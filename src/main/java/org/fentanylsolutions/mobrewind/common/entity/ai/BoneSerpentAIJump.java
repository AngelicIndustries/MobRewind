/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;

public final class BoneSerpentAIJump extends EntityAIBase {

    private static final int[] JUMP_DISTANCES = { 0, 1, 4, 5, 6, 7 };

    private final EntityBoneSerpent serpent;
    private final int interval;
    private int directionX;
    private int directionZ;

    public BoneSerpentAIJump(EntityBoneSerpent serpent, int interval) {
        this.serpent = serpent;
        this.interval = interval;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        if (!serpent.isInLiquid() || serpent.getAttackTarget() != null
            || serpent.jumpCooldown > 0
            || serpent.getRNG()
                .nextInt(interval) != 0)
            return false;
        int direction = MathHelper.floor_double(serpent.rotationYaw * 4 / 360 + 0.5D) & 3;
        directionX = direction == 1 ? -1 : direction == 3 ? 1 : 0;
        directionZ = direction == 0 ? 1 : direction == 2 ? -1 : 0;
        int originX = MathHelper.floor_double(serpent.posX);
        int originY = MathHelper.floor_double(serpent.posY);
        int originZ = MathHelper.floor_double(serpent.posZ);
        for (int distance : JUMP_DISTANCES) {
            int x = originX + directionX * distance;
            int z = originZ + directionZ * distance;
            Material material = serpent.worldObj.getBlock(x, originY, z)
                .getMaterial();
            if ((material != Material.water && material != Material.lava)
                || !serpent.worldObj.isAirBlock(x, originY + 1, z)
                || !serpent.worldObj.isAirBlock(x, originY + 2, z)) return false;
        }
        return true;
    }

    @Override
    public void startExecuting() {
        serpent.motionX += directionX * 0.6D;
        serpent.motionY += 0.7F + serpent.getRNG()
            .nextFloat() * 0.8F;
        serpent.motionZ += directionZ * 0.6D;
        serpent.getNavigator()
            .clearPathEntity();
        serpent.jumpCooldown = serpent.getRNG()
            .nextInt(32) + 32;
    }

    @Override
    public boolean continueExecuting() {
        double verticalMotionSquared = serpent.motionY * serpent.motionY;
        return serpent.jumpCooldown > 0
            && (verticalMotionSquared >= 0.03F || serpent.rotationPitch == 0
                || Math.abs(serpent.rotationPitch) >= 10
                || !serpent.isInWater())
            && !serpent.onGround;
    }

    @Override
    public void updateTask() {
        double horizontal = Math.sqrt(serpent.motionX * serpent.motionX + serpent.motionZ * serpent.motionZ);
        double length = Math.sqrt(horizontal * horizontal + serpent.motionY * serpent.motionY);
        if (length > 1.0E-5D) {
            serpent.rotationPitch = (float) (Math.signum(-serpent.motionY) * Math.acos(horizontal / length)
                * 180
                / Math.PI);
        }
    }

    @Override
    public void resetTask() {
        serpent.rotationPitch = 0;
    }
}
