/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.api.kangaroo.KangarooRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;

/** One yaw owner, normal physical hops and mutually exclusive combat/breed/follow/temptation movement. */
public final class KangarooGoals {

    public static final class Move extends EntityMoveHelper {

        private final EntityKangaroo p;
        private double x, y, z, speed;
        private boolean moving, faceOnly;

        public Move(EntityKangaroo p) {
            super(p);
            this.p = p;
        }

        @Override
        public void setMoveTo(double x, double y, double z, double speed) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.speed = p.isInWater() && speed > 0 ? 1.5 : speed;
            moving = speed > 0;
            faceOnly = false;
        }

        @Override
        public boolean isUpdating() {
            return moving;
        }

        @Override
        public double getSpeed() {
            return speed;
        }

        public void stop() {
            moving = false;
            faceOnly = false;
            p.setMoveForward(0);
            p.moveStrafing = 0;
        }

        public void face(EntityLivingBase target) {
            stop();
            x = target.posX;
            z = target.posZ;
            faceOnly = true;
        }

        @Override
        public void onUpdateMoveHelper() {
            p.setMoveForward(0);
            p.moveStrafing = 0;
            if ((!moving && !faceOnly) || !p.shouldMove()) {
                moving = false;
                faceOnly = false;
                return;
            }
            moving = false;
            double dx = x - p.posX, dz = z - p.posZ, distance = Math.hypot(dx, dz);
            if (distance < .1) return;
            float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            // A hop keeps its launch heading; turn on the ground or while swimming, never snap midair.
            if (p.onGround || p.isInWater()) p.rotationYaw += MathHelper
                .clamp_float(MathHelper.wrapAngleTo180_float(desired - p.rotationYaw), -15, 15);
            p.renderYawOffset = p.rotationYaw;
            if (faceOnly) {
                faceOnly = false;
                return;
            }
            double alignment = Math
                .max(0, Math.cos(Math.toRadians(MathHelper.wrapAngleTo180_float(desired - p.rotationYaw))));
            if (p.onGround && !p.isInWater()) {
                // A latched flight heading must be aimed before takeoff, or short waypoints produce endless orbits.
                if (!p.mayHop() || alignment < .965) return;
                p.getJumpHelper()
                    .setJumping();
            }
            p.setAIMoveSpeed(
                (float) (speed * alignment
                    * Math.min(1, distance / .6)
                    * p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue()));
            if (p.isInWater() && y > p.posY + .2) p.getJumpHelper()
                .setJumping();
        }
    }

    public static final class Melee extends EntityAIBase {

        private final EntityKangaroo p;
        private int pathDelay, waterCheck, waterTime;
        private int waterX, waterY, waterZ;
        private boolean water;

        public Melee(EntityKangaroo p) {
            this.p = p;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return p.canDefend() && p.getAttackTarget() != null
                && p.getAttackTarget()
                    .isEntityAlive();
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void startExecuting() {
            pathDelay = waterCheck = waterTime = 0;
            water = false;
            p.wake();
        }

        @Override
        public void resetTask() {
            water = false;
            p.setVisualFlag(0);
            p.getNavigator()
                .clearPathEntity();
        }

        private boolean waterAt(int x, int y, int z) {
            return p.worldObj.blockExists(x, y, z) && p.worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water;
        }

        private void findWater() {
            water = false;
            for (int i = 0; i < 15; i++) {
                int x = MathHelper.floor_double(p.posX) + p.getRNG()
                    .nextInt(15) - 7, z = MathHelper.floor_double(p.posZ)
                        + p.getRNG()
                            .nextInt(15)
                        - 7,
                    y = MathHelper.floor_double(p.posY) + 3;
                if (!p.worldObj.blockExists(x, y, z)) continue;
                while (y > 1 && p.worldObj.isAirBlock(x, y, z)) y--;
                if (waterAt(x, y, z)) {
                    water = true;
                    waterX = x;
                    waterY = y;
                    waterZ = z;
                }
            }
        }

        @Override
        public void updateTask() {
            EntityLivingBase v = p.getAttackTarget();
            if (v == null) return;
            p.getLookHelper()
                .setLookPositionWithEntity(v, 30, 30);
            boolean retreat = v == p.getAITarget() && waterTime < 1400;
            if (retreat) {
                p.drownRetaliator(v);
                if ((!water || !waterAt(waterX, waterY, waterZ)) && --waterCheck <= 0) {
                    findWater();
                    waterCheck = 20;
                }
                if (water) {
                    if (p.isInWater()) waterTime++;
                    double d = p.getDistanceSq(waterX + .5, waterY, waterZ + .5);
                    if (--pathDelay <= 0) {
                        if (d > 1) p.getNavigator()
                            .tryMoveToXYZ(waterX + .5, waterY, waterZ + .5, MathHelper.clamp_double(d * .5, 1, 2.3));
                        else p.getNavigator()
                            .clearPathEntity();
                        pathDelay = 10;
                    }
                    if (d < 3 && p.isInWater()) {
                        p.standFor(100);
                        p.setVisualFlag(1);
                    } else p.setVisualFlag(0);
                }
            }
            if (!retreat || !water) {
                p.setVisualFlag(0);
                if (p.canReach(v)) p.faceForCombat(v);
                else if (--pathDelay <= 0) {
                    pathDelay = 4 + p.getRNG()
                        .nextInt(7);
                    if (!p.getNavigator()
                        .tryMoveToEntityLiving(v, 1.2)) pathDelay += 15;
                }
            }
            if (p.getAnimation() == IAnimatedEntity.NO_ANIMATION && p.canReach(v)) p.attackEntityAsMob(v);
            // No source per-tick water pull/launch spam; only the accepted animated hit changes combat velocity.
        }
    }

    public static final class Breed extends EntityAIBase {

        private final EntityKangaroo p;
        private EntityKangaroo mate;
        private int time;

        public Breed(EntityKangaroo p) {
            this.p = p;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!p.readyToBreed()) return false;
            mate = null;
            double best = 64;
            for (Object o : p.worldObj.getEntitiesWithinAABB(EntityKangaroo.class, p.boundingBox.expand(8, 8, 8))) {
                EntityKangaroo other = (EntityKangaroo) o;
                if (other != p && other.readyToBreed() && p.getDistanceSqToEntity(other) < best) {
                    mate = other;
                    best = p.getDistanceSqToEntity(other);
                }
            }
            return mate != null;
        }

        @Override
        public boolean continueExecuting() {
            return time < 60 && mate != null && p.readyToBreed() && mate.readyToBreed();
        }

        @Override
        public void startExecuting() {
            time = 0;
            p.wake();
        }

        @Override
        public void updateTask() {
            if (mate == null) return;
            p.getLookHelper()
                .setLookPositionWithEntity(mate, 10, 30);
            p.getNavigator()
                .tryMoveToEntityLiving(mate, 1);
            if (++time >= 60 && p.getDistanceSqToEntity(mate) < 9) p.breedWith(mate);
        }

        @Override
        public void resetTask() {
            mate = null;
            time = 0;
            p.getNavigator()
                .clearPathEntity();
        }
    }

    public static final class Follow extends EntityAIBase {

        private final EntityKangaroo p;
        private EntityLivingBase owner;
        private int delay;

        public Follow(EntityKangaroo p) {
            this.p = p;
            setMutexBits(3);
        }

        private boolean ready() {
            return !p.isNoAI() && !p.isInLove()
                && !p.forcedSit()
                && p.getCommand() == 1
                && p.ridingEntity == null
                && p.getAttackTarget() == null;
        }

        @Override
        public boolean shouldExecute() {
            owner = p.getOwner();
            return ready() && owner != null && owner.isEntityAlive() && p.getDistanceSqToEntity(owner) >= 25;
        }

        @Override
        public boolean continueExecuting() {
            return ready() && owner != null
                && owner.isEntityAlive()
                && owner.worldObj == p.worldObj
                && p.getDistanceSqToEntity(owner) > 4;
        }

        @Override
        public void startExecuting() {
            p.wake();
            delay = 0;
        }

        @Override
        public void resetTask() {
            owner = null;
            p.getNavigator()
                .clearPathEntity();
        }

        @Override
        public void updateTask() {
            if (owner == null) return;
            p.getLookHelper()
                .setLookPositionWithEntity(owner, 10, 30);
            if (--delay <= 0) {
                delay = 10;
                if (p.getDistanceSqToEntity(owner) < 144 || !p.teleportToOwner(owner)) p.getNavigator()
                    .tryMoveToEntityLiving(owner, 1.2);
            }
        }
    }

    public static final class RideParent extends EntityAIBase {

        private final EntityKangaroo child;
        private EntityKangaroo parent;
        private int delay;

        public RideParent(EntityKangaroo child) {
            this.child = child;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!child.canIdle() || !child.isChild() || child.ridingEntity != null) return false;
            parent = null;
            double best = 256;
            for (Object o : child.worldObj
                .getEntitiesWithinAABB(EntityKangaroo.class, child.boundingBox.expand(8, 4, 8))) {
                EntityKangaroo candidate = (EntityKangaroo) o;
                double d = child.getDistanceSqToEntity(candidate);
                if (candidate.canCarryBaby(child) && d < best) {
                    best = d;
                    parent = candidate;
                }
            }
            return parent != null;
        }

        @Override
        public boolean continueExecuting() {
            return parent != null && parent.canCarryBaby(child) && child.getDistanceSqToEntity(parent) <= 256;
        }

        @Override
        public void startExecuting() {
            delay = 0;
            child.wake();
        }

        @Override
        public void updateTask() {
            if (parent == null) return;
            if (child.getDistanceSqToEntity(parent) < 4) child.enterPouch(parent);
            else if (--delay <= 0) {
                delay = 20;
                child.getNavigator()
                    .tryMoveToEntityLiving(parent, 1.25);
            }
        }

        @Override
        public void resetTask() {
            parent = null;
            child.getNavigator()
                .clearPathEntity();
        }
    }

    public static final class Tempt extends EntityAIBase {

        private final EntityKangaroo p;
        private EntityPlayer player;
        private int retry, pathDelay;

        public Tempt(EntityKangaroo p) {
            this.p = p;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!p.canIdle() || p.ticksExisted < retry) return false;
            player = null;
            double best = 100;
            for (Object o : p.worldObj.playerEntities) {
                EntityPlayer v = (EntityPlayer) o;
                double d = p.getDistanceSqToEntity(v);
                if (v.isEntityAlive() && d < best && KangarooRegistry.tameFood(v.getHeldItem())) {
                    player = v;
                    best = d;
                }
            }
            return player != null;
        }

        @Override
        public boolean continueExecuting() {
            return p.canIdle() && player != null
                && player.isEntityAlive()
                && player.worldObj == p.worldObj
                && p.getDistanceSqToEntity(player) < 100
                && KangarooRegistry.tameFood(player.getHeldItem());
        }

        @Override
        public void startExecuting() {
            pathDelay = 0;
            p.wake();
        }

        @Override
        public void resetTask() {
            player = null;
            retry = p.ticksExisted + 100;
            p.getNavigator()
                .clearPathEntity();
        }

        @Override
        public void updateTask() {
            if (player == null) return;
            p.getLookHelper()
                .setLookPositionWithEntity(player, 30, 30);
            if (p.getDistanceSqToEntity(player) < 6.25) p.getNavigator()
                .clearPathEntity();
            else if (--pathDelay <= 0) {
                pathDelay = 2;
                p.getNavigator()
                    .tryMoveToEntityLiving(player, 1.2);
            }
        }
    }

    public static final class Wander extends ModernRandomStrollGoal {

        private final EntityKangaroo p;

        public Wander(EntityKangaroo p) {
            super(p, 1.2, 110, 10, 7);
            this.p = p;
        }

        @Override
        protected int getExecutionChance() {
            return 55;
        }

        @Override
        public boolean shouldExecute() {
            return p.canIdle() && p.shouldMove() && super.shouldExecute();
        }

        @Override
        public boolean continueExecuting() {
            return p.canIdle() && p.shouldMove() && super.continueExecuting();
        }
    }

    private KangarooGoals() {}
}
