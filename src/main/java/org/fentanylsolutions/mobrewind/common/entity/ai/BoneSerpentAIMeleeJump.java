/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpentPart;

public final class BoneSerpentAIMeleeJump extends EntityAIBase {

    private static final double CRUISE_LOOKAHEAD = 6;
    private static final double APPROACH_STEP = 0.75D;
    private static final double BREACH_DISTANCE_SQUARED = 150;
    private static final double MINIMUM_SURFACE_CLEARANCE = 0.45D;
    private static final double DIVE_COMPLETION_CLEARANCE = 0.55D;
    private static final double[] RECOVERY_DISTANCES = { 6, 4, 2 };
    private static final double RECOVERY_COMPLETION_DISTANCE_SQUARED = 2.25D;
    private static final double[] COLLISION_RECOVERY_ANGLE_OFFSETS = { 0, Math.PI / 4, -Math.PI / 4, Math.PI / 2,
        -Math.PI / 2 };
    private static final double[] POST_BREACH_ANGLE_OFFSETS = { Math.PI / 2, -Math.PI / 2, Math.PI / 4, -Math.PI / 4,
        0 };
    private static final int MINIMUM_SETTLE_TICKS = 20;
    private static final int RECOVERY_RETARGET_TICKS = 100;

    private final EntityBoneSerpent serpent;
    private int attackCooldown;
    private int recoveryStallTicks;
    private int recoveryTicks;
    private int settleTicks;
    private int lastDebugTick = -20;
    private boolean approaching;
    private boolean breachLeftLiquid;
    private boolean diving;
    private boolean recoveryDestinationSelected;
    private boolean repositionAfterBreach;
    private boolean recovering;
    private double recoveryX;
    private double recoveryY;
    private double recoveryZ;
    private double recoveryLastDistanceSquared = Double.NaN;

    public BoneSerpentAIMeleeJump(EntityBoneSerpent serpent) {
        this.serpent = serpent;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        return serpent.getAttackTarget() != null && (serpent.isInLiquid() || serpent.isOverLiquidSurface())
            && (serpent.jumpCooldown == 0 || repositionAfterBreach || needsRecovery());
    }

    @Override
    public void startExecuting() {
        EntityLivingBase target = serpent.getAttackTarget();
        if (target == null) return;
        if (repositionAfterBreach || needsRecovery()) {
            startRecovery(target);
            return;
        }
        double deltaX = target.posX - serpent.posX;
        double deltaZ = target.posZ - serpent.posZ;
        double distanceSquared = deltaX * deltaX + deltaZ * deltaZ;
        if (distanceSquared < BREACH_DISTANCE_SQUARED) {
            startBreach(target, deltaX, deltaZ);
        } else {
            approaching = true;
            approachTargetUnderSurface(deltaX, deltaZ, distanceSquared);
        }
    }

    private void startBreach(EntityLivingBase target, double deltaX, double deltaZ) {
        approaching = false;
        breachLeftLiquid = false;
        diving = false;
        repositionAfterBreach = true;
        settleTicks = 0;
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
        debugPursuit("breach", target, Double.NaN);
    }

    private boolean needsRecovery() {
        return serpent.onGround || serpent.isCollidedHorizontally;
    }

    private void startRecovery(EntityLivingBase target) {
        approaching = false;
        diving = false;
        recovering = true;
        recoveryDestinationSelected = false;
        recoveryLastDistanceSquared = Double.NaN;
        recoveryStallTicks = 0;
        recoveryTicks = 0;
        settleTicks = MINIMUM_SETTLE_TICKS;
        serpent.jumpCooldown = 0;
        serpent.rotationPitch = 0;
        serpent.getNavigator()
            .clearPathEntity();

        recoveryY = BoneSerpentSwimPathing.findSubmergedCruiseY(serpent);
        if (serpent.isOverLiquidSurface() && selectRecoveryTarget(target)) nudgeTowardRecoveryTarget();
        debugPursuit(repositionAfterBreach ? "reposition_dive_start" : "recover_dive_start", target, recoveryY);
    }

    private boolean selectRecoveryTarget(EntityLivingBase target) {
        if (Double.isNaN(recoveryY)) return false;
        double awayX = serpent.posX - target.posX;
        double awayZ = serpent.posZ - target.posZ;
        double horizontalDistance = Math.sqrt(awayX * awayX + awayZ * awayZ);
        if (horizontalDistance < 1.0E-5D) {
            double yaw = serpent.rotationYaw * Math.PI / 180;
            awayX = -Math.sin(yaw);
            awayZ = Math.cos(yaw);
        } else {
            awayX /= horizontalDistance;
            awayZ /= horizontalDistance;
        }

        double[] angleOffsets = repositionAfterBreach ? POST_BREACH_ANGLE_OFFSETS : COLLISION_RECOVERY_ANGLE_OFFSETS;
        int firstAngle = repositionAfterBreach ? serpent.getRNG()
            .nextInt(angleOffsets.length - 1) : 0;
        for (double recoveryDistance : RECOVERY_DISTANCES) {
            for (int attempt = 0; attempt < angleOffsets.length; ++attempt) {
                double angle = angleOffsets[(firstAngle + attempt) % angleOffsets.length];
                double directionX = awayX * Math.cos(angle) - awayZ * Math.sin(angle);
                double directionZ = awayX * Math.sin(angle) + awayZ * Math.cos(angle);
                double candidateX = serpent.posX + directionX * recoveryDistance;
                double candidateZ = serpent.posZ + directionZ * recoveryDistance;
                if (BoneSerpentSwimPathing.canSwimDirectlyTo(serpent, candidateX, recoveryY, candidateZ)) {
                    recoveryX = candidateX;
                    recoveryZ = candidateZ;
                    recoveryDestinationSelected = true;
                    recoveryLastDistanceSquared = Double.NaN;
                    recoveryStallTicks = 0;
                    recoveryTicks = 0;
                    return true;
                }
            }
        }
        return false;
    }

    private void nudgeTowardRecoveryTarget() {
        double recoveryDirectionX = recoveryX - serpent.posX;
        double recoveryDirectionZ = recoveryZ - serpent.posZ;
        double recoveryDirectionLength = Math
            .sqrt(recoveryDirectionX * recoveryDirectionX + recoveryDirectionZ * recoveryDirectionZ);
        if (recoveryDirectionLength > 1.0E-5D) {
            recoveryDirectionX /= recoveryDirectionLength;
            recoveryDirectionZ /= recoveryDirectionLength;
        }
        serpent.motionX += recoveryDirectionX * 0.12D;
        serpent.motionY = Math.min(serpent.motionY, -0.05D);
        serpent.motionZ += recoveryDirectionZ * 0.12D;
    }

    private void updateRecovery(EntityLivingBase target) {
        ++recoveryTicks;
        double cruiseY = BoneSerpentSwimPathing.findSubmergedCruiseY(serpent);
        if (!Double.isNaN(cruiseY)) recoveryY = cruiseY;
        if (Double.isNaN(recoveryY)) return;

        serpent.rotationPitch *= 0.8F;
        serpent.getNavigator()
            .clearPathEntity();
        double surfaceY = recoveryY + BoneSerpentSwimPathing.SUBMERGED_CRUISE_DEPTH;
        boolean bodySubmerged = serpent.boundingBox.maxY <= surfaceY - DIVE_COMPLETION_CLEARANCE
            && isBodySubmerged(surfaceY);
        if (!recoveryDestinationSelected) {
            serpent.motionX *= 0.6D;
            serpent.motionZ *= 0.6D;
            serpent.getMoveHelper()
                .setMoveTo(serpent.posX, recoveryY, serpent.posZ, 1);
            debugPursuit(repositionAfterBreach ? "reposition_dive" : "recover_dive", target, recoveryY);
            if (recoveryTicks >= MINIMUM_SETTLE_TICKS && bodySubmerged && selectRecoveryTarget(target)) {
                debugPursuit(repositionAfterBreach ? "reposition_start" : "recover_start", target, recoveryY);
            }
            return;
        }

        serpent.getMoveHelper()
            .setMoveTo(recoveryX, recoveryY, recoveryZ, 1);
        double deltaX = recoveryX - serpent.posX;
        double deltaZ = recoveryZ - serpent.posZ;
        double recoveryDistanceSquared = deltaX * deltaX + deltaZ * deltaZ;
        debugPursuit(repositionAfterBreach ? "reposition" : "recover", target, recoveryY);
        if (recoveryDistanceSquared <= RECOVERY_COMPLETION_DISTANCE_SQUARED && !needsRecovery() && bodySubmerged) {
            recovering = false;
            repositionAfterBreach = false;
            approaching = true;
            settleTicks = MINIMUM_SETTLE_TICKS;
            return;
        }

        boolean madeProgress = Double.isNaN(recoveryLastDistanceSquared)
            || recoveryLastDistanceSquared - recoveryDistanceSquared >= 0.01D;
        recoveryLastDistanceSquared = recoveryDistanceSquared;
        recoveryStallTicks = serpent.isCollidedHorizontally || !madeProgress ? recoveryStallTicks + 1 : 0;
        if (recoveryStallTicks >= 10 || recoveryTicks >= RECOVERY_RETARGET_TICKS) {
            debugPursuit("reposition_retarget", target, recoveryY);
            recoveryDestinationSelected = false;
            recoveryLastDistanceSquared = Double.NaN;
            recoveryStallTicks = 0;
            recoveryTicks = MINIMUM_SETTLE_TICKS;
            serpent.motionX *= 0.2D;
            serpent.motionZ *= 0.2D;
        }
    }

    private void approachTargetUnderSurface(double deltaX, double deltaZ, double distanceSquared) {
        double cruiseY = BoneSerpentSwimPathing.findSubmergedCruiseY(serpent);
        EntityLivingBase target = serpent.getAttackTarget();
        if (Double.isNaN(cruiseY)) {
            debugPursuit("no_submerged_route", target, cruiseY);
            return;
        }

        double surfaceY = cruiseY + BoneSerpentSwimPathing.SUBMERGED_CRUISE_DEPTH;
        double headClearance = surfaceY - serpent.boundingBox.maxY;
        if (headClearance < MINIMUM_SURFACE_CLEARANCE || diving && headClearance < DIVE_COMPLETION_CLEARANCE) {
            diving = true;
            settleTicks = MINIMUM_SETTLE_TICKS;
            serpent.motionX *= 0.8D;
            serpent.motionZ *= 0.8D;
            serpent.getMoveHelper()
                .setMoveTo(serpent.posX, cruiseY, serpent.posZ, 1);
            debugPursuit("dive", target, cruiseY);
            return;
        }
        if (diving) {
            diving = false;
            settleTicks = MINIMUM_SETTLE_TICKS;
        }
        if (settleTicks > 0 || !isBodySubmerged(surfaceY)) {
            if (settleTicks > 0) --settleTicks;
            serpent.motionX *= 0.8D;
            serpent.motionZ *= 0.8D;
            serpent.rotationPitch *= 0.8F;
            serpent.getMoveHelper()
                .setMoveTo(serpent.posX, cruiseY, serpent.posZ, 0.5D);
            debugPursuit("settle", target, cruiseY);
            return;
        }

        double distance = Math.sqrt(distanceSquared);
        double advance = Math.min(distance, CRUISE_LOOKAHEAD);
        double directionX = deltaX / distance;
        double directionZ = deltaZ / distance;
        for (; advance >= APPROACH_STEP; advance -= APPROACH_STEP) {
            double candidateX = serpent.posX + directionX * advance;
            double candidateZ = serpent.posZ + directionZ * advance;
            if (BoneSerpentSwimPathing.canSwimDirectlyTo(serpent, candidateX, cruiseY, candidateZ)) {
                serpent.getMoveHelper()
                    .setMoveTo(candidateX, cruiseY, candidateZ, 1);
                debugPursuit("cruise", target, cruiseY);
                return;
            }
        }
        if (Math.abs(serpent.posY - cruiseY) > 0.1D
            && BoneSerpentSwimPathing.canSwimDirectlyTo(serpent, serpent.posX, cruiseY, serpent.posZ)) {
            serpent.getMoveHelper()
                .setMoveTo(serpent.posX, cruiseY, serpent.posZ, 1);
        }
        debugPursuit("blocked", target, cruiseY);
    }

    private boolean isBodySubmerged(double surfaceY) {
        double maximumY = surfaceY - MINIMUM_SURFACE_CLEARANCE;
        if (serpent.boundingBox.maxY > maximumY) return false;
        for (EntityBoneSerpentPart part : serpent.getSegments()) {
            if (part.isActive() && part.boundingBox.maxY > maximumY) return false;
        }
        return true;
    }

    @Override
    public boolean continueExecuting() {
        if (recovering) {
            return serpent.getAttackTarget() != null
                && (serpent.isInLiquid() || serpent.isOverLiquidSurface() || recoveryTicks < MINIMUM_SETTLE_TICKS);
        }
        if (approaching) {
            return serpent.getAttackTarget() != null && serpent.isInLiquid() && serpent.jumpCooldown == 0;
        }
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
        if (target == null) return;
        if (recovering) {
            updateRecovery(target);
            return;
        }
        if (approaching) {
            double deltaX = target.posX - serpent.posX;
            double deltaZ = target.posZ - serpent.posZ;
            double distanceSquared = deltaX * deltaX + deltaZ * deltaZ;
            if (distanceSquared < BREACH_DISTANCE_SQUARED) {
                startBreach(target, deltaX, deltaZ);
            } else {
                approachTargetUnderSurface(deltaX, deltaZ, distanceSquared);
            }
            return;
        }
        if (!serpent.isInLiquid()) breachLeftLiquid = true;
        if (repositionAfterBreach && breachLeftLiquid && serpent.isInLiquid()) {
            startRecovery(target);
            return;
        }
        if (needsRecovery()) {
            startRecovery(target);
            return;
        }
        if (serpent.getDistanceToEntity(target) < 3 && attackCooldown <= 0) {
            if (serpent.getEntitySenses()
                .canSee(target)) {
                serpent.attackEntityAsMob(target);
                attackCooldown = 20;
            } else {
                attackCooldown = 5;
                debugPursuit("attack_blocked_los", target, Double.NaN);
            }
        }
        updatePitch();
    }

    @Override
    public void resetTask() {
        approaching = false;
        diving = false;
        recoveryDestinationSelected = false;
        recoveryLastDistanceSquared = Double.NaN;
        recoveryStallTicks = 0;
        recovering = false;
        recoveryTicks = 0;
        settleTicks = 0;
        serpent.rotationPitch = 0;
        attackCooldown = 0;
        if (serpent.getAttackTarget() == null) repositionAfterBreach = false;
        serpent.mobrewind$recordPursuitDebugState("reset");
    }

    private void debugPursuit(String phase, EntityLivingBase target, double cruiseY) {
        serpent.mobrewind$recordPursuitDebugState(phase);
        if (serpent.worldObj.isRemote || !MobRewind.isDebugMode() || serpent.ticksExisted - lastDebugTick < 20) return;
        lastDebugTick = serpent.ticksExisted;
        double surfaceY = Double.isNaN(cruiseY) ? Double.NaN : cruiseY + BoneSerpentSwimPathing.SUBMERGED_CRUISE_DEPTH;
        double highestBodyY = serpent.boundingBox.maxY;
        for (EntityBoneSerpentPart part : serpent.getSegments()) {
            if (part.isActive()) highestBodyY = Math.max(highestBodyY, part.boundingBox.maxY);
        }
        double targetDistance = target == null ? Double.NaN : serpent.getDistanceToEntity(target);
        MobRewind.debug(
            "bone_serpent_pursuit serpent={} phase={} pos=({},{},{}) cruiseY={} headClearance={} bodyClearance={} motion=({},{},{}) targetDistance={} jumpCooldown={} collidedHorizontally={}",
            serpent.getEntityId(),
            phase,
            rounded(serpent.posX),
            rounded(serpent.posY),
            rounded(serpent.posZ),
            rounded(cruiseY),
            rounded(surfaceY - serpent.boundingBox.maxY),
            rounded(surfaceY - highestBodyY),
            rounded(serpent.motionX),
            rounded(serpent.motionY),
            rounded(serpent.motionZ),
            rounded(targetDistance),
            serpent.jumpCooldown,
            serpent.isCollidedHorizontally);
    }

    private static double rounded(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return value;
        return Math.round(value * 100) / 100D;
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
