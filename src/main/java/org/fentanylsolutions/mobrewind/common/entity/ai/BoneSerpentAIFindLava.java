/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;

public final class BoneSerpentAIFindLava extends EntityAIBase {

    private static final double SURFACE_RECOVERY_DISTANCE = 3;
    private static final double SURFACE_RECOVERY_COMPLETION_DISTANCE_SQUARED = 2.25D;
    private static final double SURFACE_RECOVERY_CLEARANCE = 0.45D;
    private static final int SURFACE_RECOVERY_DIRECTIONS = 8;
    private static final int SURFACE_RECOVERY_TIMEOUT = 80;

    private final EntityBoneSerpent serpent;
    private int targetX;
    private int targetY;
    private int targetZ;
    private int surfaceRecoveryTicks;
    private boolean surfaceRecovery;
    private double surfaceRecoveryX;
    private double surfaceRecoveryY;
    private double surfaceRecoveryZ;

    public BoneSerpentAIFindLava(EntityBoneSerpent serpent) {
        this.serpent = serpent;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        if (serpent.getAttackTarget() != null && serpent.isOverLiquidSurface()) return false;
        surfaceRecovery = false;
        if (serpent.isOverLiquidSurface() && findSurfaceRecoveryTarget()) {
            surfaceRecovery = true;
            return true;
        }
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

    private boolean findSurfaceRecoveryTarget() {
        surfaceRecoveryY = BoneSerpentSwimPathing.findSubmergedCruiseY(serpent);
        if (Double.isNaN(surfaceRecoveryY)) return false;
        int firstDirection = serpent.getRNG()
            .nextInt(SURFACE_RECOVERY_DIRECTIONS);
        for (int attempt = 0; attempt < SURFACE_RECOVERY_DIRECTIONS; ++attempt) {
            double angle = (firstDirection + attempt) * Math.PI * 2 / SURFACE_RECOVERY_DIRECTIONS;
            double candidateX = serpent.posX + Math.cos(angle) * SURFACE_RECOVERY_DISTANCE;
            double candidateZ = serpent.posZ + Math.sin(angle) * SURFACE_RECOVERY_DISTANCE;
            if (BoneSerpentSwimPathing.canOccupyLiquidAt(serpent, candidateX, surfaceRecoveryY, candidateZ)) {
                surfaceRecoveryX = candidateX;
                surfaceRecoveryZ = candidateZ;
                return true;
            }
        }
        return false;
    }

    @Override
    public void startExecuting() {
        if (surfaceRecovery) {
            surfaceRecoveryTicks = 0;
            serpent.getNavigator()
                .clearPathEntity();
            pushTowardSurfaceRecovery();
            serpent.getMoveHelper()
                .setMoveTo(surfaceRecoveryX, surfaceRecoveryY, surfaceRecoveryZ, 1);
            MobRewind.debug(
                "bone_serpent_surface_recovery serpent={} start=({},{},{}) target=({},{},{})",
                serpent.getEntityId(),
                rounded(serpent.posX),
                rounded(serpent.posY),
                rounded(serpent.posZ),
                rounded(surfaceRecoveryX),
                rounded(surfaceRecoveryY),
                rounded(surfaceRecoveryZ));
            return;
        }
        serpent.getNavigator()
            .tryMoveToXYZ(targetX + 0.5D, targetY, targetZ + 0.5D, 0.5D);
    }

    @Override
    public boolean continueExecuting() {
        if (surfaceRecovery) {
            return serpent.getAttackTarget() == null && surfaceRecoveryTicks < SURFACE_RECOVERY_TIMEOUT
                && !surfaceRecoveryComplete();
        }
        return !(serpent.getAttackTarget() != null && serpent.isOverLiquidSurface()) && !serpent.isInLiquid()
            && !serpent.getNavigator()
                .noPath();
    }

    @Override
    public void updateTask() {
        if (!surfaceRecovery) return;
        ++surfaceRecoveryTicks;
        if (!serpent.isInLiquid()) pushTowardSurfaceRecovery();
        serpent.getMoveHelper()
            .setMoveTo(surfaceRecoveryX, surfaceRecoveryY, surfaceRecoveryZ, 1);
        if (surfaceRecoveryTicks % 20 == 0) {
            MobRewind.debug(
                "bone_serpent_surface_recovery serpent={} tick={} pos=({},{},{}) motion=({},{},{}) onGround={} overLiquid={} inLiquid={} collidedH={}",
                serpent.getEntityId(),
                surfaceRecoveryTicks,
                rounded(serpent.posX),
                rounded(serpent.posY),
                rounded(serpent.posZ),
                rounded(serpent.motionX),
                rounded(serpent.motionY),
                rounded(serpent.motionZ),
                serpent.onGround,
                serpent.isOverLiquidSurface(),
                serpent.isInLiquid(),
                serpent.isCollidedHorizontally);
        }
    }

    @Override
    public void resetTask() {
        serpent.getNavigator()
            .clearPathEntity();
        surfaceRecovery = false;
        surfaceRecoveryTicks = 0;
    }

    private void pushTowardSurfaceRecovery() {
        double deltaX = surfaceRecoveryX - serpent.posX;
        double deltaZ = surfaceRecoveryZ - serpent.posZ;
        double distance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
        if (distance > 1.0E-5D) {
            double directionX = deltaX / distance;
            double directionZ = deltaZ / distance;
            double projectedMotion = serpent.motionX * directionX + serpent.motionZ * directionZ;
            if (projectedMotion < 0.15D) {
                double acceleration = 0.15D - projectedMotion;
                serpent.motionX += directionX * acceleration;
                serpent.motionZ += directionZ * acceleration;
            }
        }
        serpent.motionY = Math.min(serpent.motionY, -0.08D);
    }

    private boolean surfaceRecoveryComplete() {
        if (!serpent.isInLiquid()) return false;
        double deltaX = surfaceRecoveryX - serpent.posX;
        double deltaZ = surfaceRecoveryZ - serpent.posZ;
        double surfaceY = surfaceRecoveryY + BoneSerpentSwimPathing.SUBMERGED_CRUISE_DEPTH;
        return deltaX * deltaX + deltaZ * deltaZ <= SURFACE_RECOVERY_COMPLETION_DISTANCE_SQUARED
            && serpent.boundingBox.maxY <= surfaceY - SURFACE_RECOVERY_CLEARANCE;
    }

    private static double rounded(double value) {
        return Math.round(value * 100) / 100D;
    }
}
