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

    private final EntityBoneSerpent serpent;
    private final double speed;
    private final int chance;
    private double targetX;
    private double targetY;
    private double targetZ;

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
        for (int attempt = 0; attempt < 15; ++attempt) {
            int x = originX + serpent.getRNG()
                .nextInt(65) - 32;
            int y = MathHelper.clamp_int(
                originY + serpent.getRNG()
                    .nextInt(33) - 16,
                1,
                serpent.worldObj.getActualHeight() - 2);
            int z = originZ + serpent.getRNG()
                .nextInt(65) - 32;
            Material material = serpent.worldObj.getBlock(x, y, z)
                .getMaterial();
            if (material == Material.water || material == Material.lava) {
                targetX = x + 0.5D;
                targetY = y;
                targetZ = z + 0.5D;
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
            targetX = x + 0.5D;
            targetY = y - 0.5D;
            targetZ = z + 0.5D;
            return true;
        }
        return false;
    }

    @Override
    public boolean continueExecuting() {
        return serpent.isInLiquid() && serpent.getAttackTarget() == null
            && serpent.getDistanceSq(targetX, targetY, targetZ) > 2;
    }

    @Override
    public void startExecuting() {
        serpent.getMoveHelper()
            .setMoveTo(targetX, targetY, targetZ, speed);
    }

    @Override
    public void updateTask() {
        serpent.getMoveHelper()
            .setMoveTo(targetX, targetY, targetZ, speed);
    }
}
