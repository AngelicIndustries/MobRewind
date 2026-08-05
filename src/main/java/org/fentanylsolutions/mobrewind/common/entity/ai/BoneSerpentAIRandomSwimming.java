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

public final class BoneSerpentAIRandomSwimming extends EntityAIBase {

    private static final int STALL_CHECK_INTERVAL = 20;
    private static final double MIN_TARGET_PROGRESS = 0.25D;

    private final EntityBoneSerpent serpent;
    private final double speed;
    private final int chance;
    private double targetX;
    private double targetY;
    private double targetZ;
    private int runningTicks;
    private double lastTargetDistance;

    public BoneSerpentAIRandomSwimming(EntityBoneSerpent serpent, double speed, int chance) {
        this.serpent = serpent;
        this.speed = speed;
        this.chance = chance;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        if (!serpent.isInLiquid() || serpent.getAttackTarget() != null
            || serpent.getRNG()
                .nextInt(chance) != 0) {
            return false;
        }
        float surfaceChance = serpent.isInLava() ? 0.7F : 0.3F;
        if (serpent.getRNG()
            .nextFloat() < surfaceChance && findSurfaceTarget()) return true;
        int originX = MathHelper.floor_double(serpent.posX);
        int originY = MathHelper.floor_double(serpent.posY);
        int originZ = MathHelper.floor_double(serpent.posZ);
        for (int attempt = 0; attempt < 24; ++attempt) {
            int horizontalRange = attempt < 12 ? 32 : 10;
            int verticalRange = attempt < 12 ? 16 : 7;
            int x = originX + serpent.getRNG()
                .nextInt(horizontalRange * 2 + 1) - horizontalRange;
            int y = MathHelper.clamp_int(
                originY + serpent.getRNG()
                    .nextInt(verticalRange * 2 + 1) - verticalRange,
                1,
                serpent.worldObj.getActualHeight() - 2);
            int z = originZ + serpent.getRNG()
                .nextInt(horizontalRange * 2 + 1) - horizontalRange;
            Material material = serpent.worldObj.getBlock(x, y, z)
                .getMaterial();
            double candidateX = x + 0.5D;
            double candidateY = y;
            double candidateZ = z + 0.5D;
            if ((material == Material.water || material == Material.lava)
                && BoneSerpentSwimPathing.canSwimDirectlyTo(serpent, candidateX, candidateY, candidateZ)) {
                targetX = candidateX;
                targetY = candidateY;
                targetZ = candidateZ;
                return true;
            }
        }
        return false;
    }

    private boolean findSurfaceTarget() {
        int x = MathHelper.floor_double(serpent.posX);
        int y = MathHelper.floor_double(serpent.posY);
        int z = MathHelper.floor_double(serpent.posZ);
        while (y < serpent.worldObj.getActualHeight() - 2) {
            Material material = serpent.worldObj.getBlock(x, y, z)
                .getMaterial();
            if (material != Material.water && material != Material.lava) break;
            ++y;
        }
        Material below = serpent.worldObj.getBlock(x, y - 1, z)
            .getMaterial();
        if ((below == Material.water || below == Material.lava) && serpent.worldObj.isAirBlock(x, y, z)
            && serpent.worldObj.isAirBlock(x, y + 1, z)) {
            double candidateX = x + 0.5D;
            double candidateY = y - 0.99D;
            double candidateZ = z + 0.5D;
            if (BoneSerpentSwimPathing.canSwimDirectlyTo(serpent, candidateX, candidateY, candidateZ)) {
                targetX = candidateX;
                targetY = candidateY;
                targetZ = candidateZ;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean continueExecuting() {
        double targetDistanceSquared = serpent.getDistanceSq(targetX, targetY, targetZ);
        if (!serpent.isInLiquid() || serpent.getAttackTarget() != null || targetDistanceSquared <= 2) return false;
        if (++runningTicks % STALL_CHECK_INTERVAL != 0) return true;
        double targetDistance = Math.sqrt(targetDistanceSquared);
        if (lastTargetDistance - targetDistance < MIN_TARGET_PROGRESS) return false;
        lastTargetDistance = targetDistance;
        return true;
    }

    @Override
    public void startExecuting() {
        runningTicks = 0;
        lastTargetDistance = Math.sqrt(serpent.getDistanceSq(targetX, targetY, targetZ));
        serpent.getMoveHelper()
            .setMoveTo(targetX, targetY, targetZ, speed);
    }

    @Override
    public void updateTask() {
        serpent.getMoveHelper()
            .setMoveTo(targetX, targetY, targetZ, speed);
    }
}
