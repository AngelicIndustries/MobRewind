/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;

final class BoneSerpentSwimPathing {

    private static final double ROUTE_SAMPLE_DISTANCE = 0.75D;
    // The liquid move helper's small upward bias makes it settle about 0.29 blocks above its requested Y. A target
    // this deep still leaves room above a two-block-deep floor while keeping the head and animated body hidden.
    static final double SUBMERGED_CRUISE_DEPTH = 1.95D;

    private BoneSerpentSwimPathing() {}

    static boolean canSwimDirectlyTo(EntityBoneSerpent serpent, double x, double y, double z) {
        double deltaX = x - serpent.posX;
        double deltaY = y - serpent.posY;
        double deltaZ = z - serpent.posZ;
        double distance = Math.sqrt(deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ);
        int samples = Math.max(1, MathHelper.ceiling_double_int(distance / ROUTE_SAMPLE_DISTANCE));
        for (int sample = 1; sample <= samples; ++sample) {
            double progress = (double) sample / samples;
            double sampleX = serpent.posX + deltaX * progress;
            double sampleY = serpent.posY + deltaY * progress;
            double sampleZ = serpent.posZ + deltaZ * progress;
            if (!canOccupyLiquidAt(serpent, sampleX, sampleY, sampleZ)) return false;
        }
        return true;
    }

    static boolean canOccupyLiquidAt(EntityBoneSerpent serpent, double x, double y, double z) {
        if (!isLiquid(serpent, x, y, z)) return false;
        AxisAlignedBB sampleBox = serpent.boundingBox
            .getOffsetBoundingBox(x - serpent.posX, y - serpent.posY, z - serpent.posZ);
        return serpent.worldObj.getCollidingBoundingBoxes(serpent, sampleBox)
            .isEmpty();
    }

    /** Returns a body-origin Y that keeps the entire hitbox beneath the current liquid surface. */
    static double findSubmergedCruiseY(EntityBoneSerpent serpent) {
        int x = MathHelper.floor_double(serpent.posX);
        int z = MathHelper.floor_double(serpent.posZ);
        int liquidY = MathHelper.floor_double(serpent.posY);
        if (!isLiquid(serpent, x, liquidY, z) && isLiquid(serpent, x, liquidY - 1, z)) --liquidY;
        if (!isLiquid(serpent, x, liquidY, z)) return Double.NaN;

        int surfaceY = liquidY + 1;
        while (surfaceY < serpent.worldObj.getActualHeight() - 1 && isLiquid(serpent, x, surfaceY, z)) {
            ++surfaceY;
        }
        double cruiseY = surfaceY - SUBMERGED_CRUISE_DEPTH;
        return isLiquid(serpent, x, MathHelper.floor_double(cruiseY), z) ? cruiseY : Double.NaN;
    }

    private static boolean isLiquid(EntityBoneSerpent serpent, double x, double y, double z) {
        return isLiquid(serpent, MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
    }

    private static boolean isLiquid(EntityBoneSerpent serpent, int x, int y, int z) {
        Material material = serpent.worldObj.getBlock(x, y, z)
            .getMaterial();
        return material == Material.water || material == Material.lava;
    }
}
