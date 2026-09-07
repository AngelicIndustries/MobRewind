/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.api.tiger.TigerRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityTiger;

public final class TigerGoals {

    public static final class Move extends EntityMoveHelper {

        private final EntityTiger p;
        private double x, y, z, speed;
        private boolean moving, facing;

        public Move(EntityTiger p) {
            super(p);
            this.p = p;
        }

        public void setMoveTo(double x, double y, double z, double speed) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.speed = speed;
            moving = true;
        }

        public void face(double x, double z) {
            this.x = x;
            this.z = z;
            facing = true;
        }

        public void stop() {
            moving = facing = false;
            p.setMoveForward(0);
            p.moveStrafing = 0;
        }

        public boolean isUpdating() {
            return moving;
        }

        public double getSpeed() {
            return speed;
        }

        public static float heading(float old, double dx, double dz) {
            if (dx * dx + dz * dz < 1E-6) return old;
            float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            return old + MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(desired - old), -15, 15);
        }

        public void onUpdateMoveHelper() {
            p.setMoveForward(0);
            p.moveStrafing = 0;
            if (p.isNoAI() || p.isHolding() || p.isSitting() || p.isSleeping()) {
                moving = facing = false;
                return;
            }
            if (!moving && !facing) return;
            boolean walk = moving && !facing && p.getAnimation() != EntityTiger.ANIMATION_LEAP;
            if (org.fentanylsolutions.mobrewind.MobRewind.isDebugMode() && p.ticksExisted % 20 == 0
                && p.getCustomNameTag()
                    .startsWith("TigerNetwork"))
                org.fentanylsolutions.mobrewind.MobRewind.LOG.info(
                    "[TigerMoveTrace] id={} intent={},{},{} pos={},{},{} walk={} yaw={} collided={} box={}",
                    p.getEntityId(),
                    x,
                    y,
                    z,
                    p.posX,
                    p.posY,
                    p.posZ,
                    walk,
                    p.rotationYaw,
                    p.isCollidedHorizontally,
                    p.boundingBox);
            moving = facing = false;
            double dx = x - p.posX, dz = z - p.posZ, d2 = dx * dx + dz * dz;
            if (d2 < .0025) return;
            p.rotationYaw = heading(p.rotationYaw, dx, dz);
            p.renderYawOffset = p.rotationYaw;
            if (!walk) return;
            float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            double align = Math
                .max(0, Math.cos(Math.toRadians(MathHelper.wrapAngleTo180_float(desired - p.rotationYaw))));
            p.setAIMoveSpeed(
                (float) (speed * align
                    * Math.min(1, Math.sqrt(d2) / .4)
                    * p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue()));
            if (y - p.posY > p.stepHeight && d2 < Math.max(1, p.width)) p.getJumpHelper()
                .setJumping();
        }
    }

    public static final class Melee extends EntityAIBase {

        private final EntityTiger p;

        public Melee(EntityTiger p) {
            this.p = p;
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            return !p.isNoAI() && !p.isForaging() && !p.isChild() && p.validVictim(p.getAttackTarget());
        }

        public boolean continueExecuting() {
            return shouldExecute();
        }

        public void startExecuting() {
            p.wake();
        }

        public void updateTask() {
            p.combatTick();
        }

        public void resetTask() {
            p.stopHunt();
        }
    }

    public static final class Prey extends EntityAIBase {

        private final EntityTiger p;
        private final boolean players;
        private EntityLivingBase candidate;

        public Prey(EntityTiger p, boolean players) {
            this.p = p;
            this.players = players;
            setMutexBits(1);
        }

        public boolean shouldExecute() {
            if (p.isNoAI() || p.isChild()
                || p.isResolvingHold()
                || p.isInLove()
                || p.isForaging()
                || p.getAttackTarget() != null
                || p.getRNG()
                    .nextInt(players ? 50 : 110) != 0)
                return false;
            double radius = players ? 4 : 86, nearest = radius * radius;
            candidate = null;
            for (Object o : p.worldObj.getEntitiesWithinAABB(
                (Class) (players ? EntityPlayer.class : EntityLivingBase.class),
                p.boundingBox.expand(radius, 4, radius))) {
                EntityLivingBase v = (EntityLivingBase) o;
                double d = p.getDistanceSqToEntity(v);
                if (d < nearest && p.validVictim(v)
                    && (players || TigerRegistry.prey(v))
                    && (!players || p.getNavigator()
                        .getPathToEntityLiving(v) != null)) {
                    candidate = v;
                    nearest = d;
                }
            }
            return candidate != null;
        }

        public void startExecuting() {
            p.setAttackTarget(candidate);
        }

        public boolean continueExecuting() {
            return false;
        }
    }

    public static final class Food extends EntityAIBase {

        private final EntityTiger p;
        private EntityItem food;
        private int pathDelay;

        public Food(EntityTiger p) {
            this.p = p;
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (!p.canForage() || p.getRNG()
                .nextInt(10) != 0 && p.worldObj.getTotalWorldTime() % 10 != 0) return false;
            food = null;
            double nearest = Double.MAX_VALUE;
            for (Object o : p.worldObj.getEntitiesWithinAABB(EntityItem.class, p.boundingBox.expand(9, 9, 9))) {
                EntityItem e = (EntityItem) o;
                double d = p.getDistanceSqToEntity(e);
                if (e.ticksExisted > 10 && e.isEntityAlive() && d < nearest && TigerRegistry.meat(e.getEntityItem())) {
                    food = e;
                    nearest = d;
                }
            }
            return food != null;
        }

        public boolean continueExecuting() {
            return p.canForage() && food != null
                && food.isEntityAlive()
                && TigerRegistry.meat(food.getEntityItem())
                && (!p.getNavigator()
                    .noPath() || p.getDistanceSqToEntity(food) < 3);
        }

        public void startExecuting() {
            p.setForaging(true);
            pathDelay = 0;
            move();
        }

        private void move() {
            if (food != null && --pathDelay <= 0) {
                p.getNavigator()
                    .tryMoveToXYZ(food.posX, food.posY, food.posZ, 1);
                pathDelay = 30 + p.getRNG()
                    .nextInt(40);
            }
        }

        public void updateTask() {
            if ((p.ticksExisted & 1) != 0 || food == null) return;
            if (p.getDistanceSqToEntity(food) < 3 && p.canEntityBeSeen(food)) {
                p.acceptDroppedFood(food);
                resetTask();
            } else move();
        }

        public void resetTask() {
            food = null;
            p.setForaging(false);
            p.getNavigator()
                .clearPathEntity();
        }
    }

    public static final class Breed extends EntityAIBase {

        private final EntityTiger p;
        private EntityTiger mate;
        private int ticks;

        public Breed(EntityTiger p) {
            this.p = p;
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (!p.readyToBreed()) return false;
            mate = null;
            double nearest = 64;
            for (Object o : p.worldObj.getEntitiesWithinAABB(EntityTiger.class, p.boundingBox.expand(8, 8, 8))) {
                EntityTiger a = (EntityTiger) o;
                double d = p.getDistanceSqToEntity(a);
                if (a != p && a.readyToBreed() && d < nearest) {
                    mate = a;
                    nearest = d;
                }
            }
            return mate != null;
        }

        public boolean continueExecuting() {
            return ticks < 80 && mate != null && p.readyToBreed() && mate.readyToBreed();
        }

        public void startExecuting() {
            ticks = 0;
            p.wake();
            mate.wake();
        }

        public void updateTask() {
            ticks++;
            p.getLookHelper()
                .setLookPositionWithEntity(mate, 10, 30);
            if (p.getDistanceSqToEntity(mate) < 4) p.getNavigator()
                .clearPathEntity();
            else if (ticks % 5 == 0) p.getNavigator()
                .tryMoveToEntityLiving(mate, 1);
            if (ticks >= 60 && p.getDistanceSqToEntity(mate) < 9 && p.breedWith(mate)) ticks = 80;
        }

        public void resetTask() {
            mate = null;
            p.getNavigator()
                .clearPathEntity();
        }
    }

    public static final class Wander extends ModernRandomStrollGoal {

        private final EntityTiger p;

        public Wander(EntityTiger p) {
            super(p, 1, 60, 14, 7);
            this.p = p;
        }

        protected int getExecutionChance() {
            return 30;
        }

        public boolean shouldExecute() {
            return p.shouldMove() && p.canForage() && p.getAttackTarget() == null && super.shouldExecute();
        }

        public boolean continueExecuting() {
            return p.shouldMove() && p.canForage() && p.getAttackTarget() == null && super.continueExecuting();
        }
    }

    private TigerGoals() {}
}
