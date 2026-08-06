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
    private static final double ROUTE_SUBMERGENCE_CLEARANCE = 0.25D;
    // This depth leaves room above a two-block-deep floor while keeping the head horns and animated body hidden.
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

    /**
     * A serpent resting on a shallow liquid floor cannot satisfy the fully-submerged route validator. This checks a
     * horizontal escape route using solid collisions plus liquid at the body's center, allowing it to reach a deeper
     * column without repeatedly choosing a new direction.
     */
    static boolean canRecoverAcrossShallowLiquid(EntityBoneSerpent serpent, double x, double z) {
        double deltaX = x - serpent.posX;
        double deltaZ = z - serpent.posZ;
        double distance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        int samples = Math.max(1, MathHelper.ceiling_double_int(distance / ROUTE_SAMPLE_DISTANCE));
        for (int sample = 1; sample <= samples; ++sample) {
            double progress = (double) sample / samples;
            double sampleX = serpent.posX + deltaX * progress;
            double sampleZ = serpent.posZ + deltaZ * progress;
            AxisAlignedBB sampleBox = serpent.boundingBox
                .getOffsetBoundingBox(sampleX - serpent.posX, 0, sampleZ - serpent.posZ);
            if (!serpent.worldObj.getCollidingBoundingBoxes(serpent, sampleBox)
                .isEmpty()) return false;
            int centerY = MathHelper.floor_double((sampleBox.minY + sampleBox.maxY) * 0.5D);
            if (!isLiquid(serpent, sampleX, centerY, sampleZ)) return false;
        }
        return true;
    }

    static boolean canOccupyLiquidAt(EntityBoneSerpent serpent, double x, double y, double z) {
        AxisAlignedBB sampleBox = serpent.boundingBox
            .getOffsetBoundingBox(x - serpent.posX, y - serpent.posY, z - serpent.posZ);
        if (!serpent.worldObj.getCollidingBoundingBoxes(serpent, sampleBox)
            .isEmpty()) return false;

        int minimumX = MathHelper.floor_double(sampleBox.minX + 1.0E-5D);
        int maximumX = MathHelper.floor_double(sampleBox.maxX - 1.0E-5D);
        int minimumY = MathHelper.floor_double(sampleBox.minY + 1.0E-5D);
        int maximumY = MathHelper.floor_double(sampleBox.maxY + ROUTE_SUBMERGENCE_CLEARANCE - 1.0E-5D);
        int minimumZ = MathHelper.floor_double(sampleBox.minZ + 1.0E-5D);
        int maximumZ = MathHelper.floor_double(sampleBox.maxZ - 1.0E-5D);
        for (int blockX = minimumX; blockX <= maximumX; ++blockX) {
            for (int blockY = minimumY; blockY <= maximumY; ++blockY) {
                for (int blockZ = minimumZ; blockZ <= maximumZ; ++blockZ) {
                    if (!isLiquid(serpent, blockX, blockY, blockZ)) return false;
                }
            }
        }
        return true;
    }

    /** Returns a body-origin Y that keeps the entire hitbox beneath the current liquid surface. */
    static double findSubmergedCruiseY(EntityBoneSerpent serpent) {
        return findSubmergedCruiseY(serpent, serpent.posX, serpent.posZ);
    }

    static double findSubmergedCruiseY(EntityBoneSerpent serpent, double xPosition, double zPosition) {
        int x = MathHelper.floor_double(xPosition);
        int z = MathHelper.floor_double(zPosition);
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

    static double findDeepestSubmergedY(EntityBoneSerpent serpent, double x, double cruiseY, double z,
        double requestedExtraDepth) {
        double selectedY = cruiseY;
        for (double extraDepth = 0.5D; extraDepth <= requestedExtraDepth + 1.0E-8D; extraDepth += 0.5D) {
            double candidateY = cruiseY - extraDepth;
            if (!canOccupyLiquidAt(serpent, x, candidateY, z)) break;
            selectedY = candidateY;
        }
        return selectedY;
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
