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

public final class BoneSerpentAIFindLava extends EntityAIBase {

    private final EntityBoneSerpent serpent;
    private int targetX;
    private int targetY;
    private int targetZ;

    public BoneSerpentAIFindLava(EntityBoneSerpent serpent) {
        this.serpent = serpent;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        if (serpent.isInLiquid() || serpent.jumpCooldown > 0 && !serpent.onGround) return false;
        int originX = MathHelper.floor_double(serpent.posX);
        int originY = MathHelper.floor_double(serpent.boundingBox.minY);
        int originZ = MathHelper.floor_double(serpent.posZ);
        boolean found = false;
        for (int attempt = 0; attempt < 15; ++attempt) {
            int x = originX + serpent.getRNG()
                .nextInt(16) - 8;
            int y = Math.min(serpent.worldObj.getActualHeight() - 1, originY + 3);
            int z = originZ + serpent.getRNG()
                .nextInt(16) - 8;
            while (y > 1 && serpent.worldObj.isAirBlock(x, y, z)) --y;
            Material material = serpent.worldObj.getBlock(x, y, z)
                .getMaterial();
            if (material == Material.water || material == Material.lava) {
                targetX = x;
                targetY = y;
                targetZ = z;
                found = true;
            }
        }
        return found;
    }

    @Override
    public void startExecuting() {
        serpent.getNavigator()
            .tryMoveToXYZ(targetX + 0.5D, targetY, targetZ + 0.5D, 0.5D);
    }

    @Override
    public boolean continueExecuting() {
        return !serpent.isInLiquid() && !serpent.getNavigator()
            .noPath();
    }
}
