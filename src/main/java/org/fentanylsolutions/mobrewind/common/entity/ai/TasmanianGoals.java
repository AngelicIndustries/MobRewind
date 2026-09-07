/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITarget;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.api.tasmanian.TasmanianRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityTasmanianDevil;

public final class TasmanianGoals {

    public static final class Move extends EntityMoveHelper {

        private final EntityTasmanianDevil p;
        private double x, y, z, speed;
        private boolean moving;

        public Move(EntityTasmanianDevil p) {
            super(p);
            this.p = p;
        }

        @Override
        public void setMoveTo(double x, double y, double z, double speed) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.speed = speed;
            moving = speed > 0;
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
            p.setMoveForward(0);
            p.moveStrafing = 0;
        }

        @Override
        public void onUpdateMoveHelper() {
            p.setMoveForward(0);
            p.moveStrafing = 0;
            if (!moving || !p.shouldMove()) {
                moving = false;
                return;
            }
            moving = false;
            double dx = x - p.posX, dz = z - p.posZ, d2 = dx * dx + dz * dz;
            if (d2 < .0025) return;
            float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            p.rotationYaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(desired - p.rotationYaw), -15, 15);
            p.renderYawOffset = p.rotationYaw;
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

        private final EntityTasmanianDevil p;
        private int attackDelay, pathDelay;

        public Melee(EntityTasmanianDevil p) {
            this.p = p;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return !p.isNoAI() && p.getAnimation() != EntityTasmanianDevil.ANIMATION_HOWL
                && p.getAttackTarget() != null
                && p.getAttackTarget()
                    .isEntityAlive();
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void startExecuting() {
            attackDelay = pathDelay = 0;
            p.wake();
        }

        @Override
        public void resetTask() {
            p.getNavigator()
                .clearPathEntity();
        }

        @Override
        public void updateTask() {
            EntityLivingBase v = p.getAttackTarget();
            if (v == null) return;
            p.getLookHelper()
                .setLookPositionWithEntity(v, 30, 30);
            if (--pathDelay <= 0) {
                pathDelay = 4 + p.getRNG()
                    .nextInt(7);
                if (!p.getNavigator()
                    .tryMoveToEntityLiving(v, 1.5)) pathDelay += 15;
            }
            if (attackDelay > 0) attackDelay--;
            if (attackDelay == 0 && p.canReachVictim(v)) {
                attackDelay = 20;
                p.attackEntityAsMob(v);
            }
        }
    }

    public static final class Prey extends EntityAITarget {

        private final EntityTasmanianDevil p;
        private EntityLivingBase candidate;

        public Prey(EntityTasmanianDevil p) {
            super(p, false, false);
            this.p = p;
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (p.isNoAI() || p.isInLove()
                || p.getAnimation() == EntityTasmanianDevil.ANIMATION_HOWL
                || p.getRNG()
                    .nextInt(60) != 0)
                return false;
            candidate = null;
            double range = p.getEntityAttribute(SharedMonsterAttributes.followRange)
                .getAttributeValue(), nearest = range * range;
            for (Object o : p.worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, p.boundingBox.expand(range, 4, range))) {
                EntityLivingBase v = (EntityLivingBase) o;
                double d = p.getDistanceSqToEntity(v);
                if (d < nearest && TasmanianRegistry.prey(v) && isSuitableTarget(v, false)) {
                    candidate = v;
                    nearest = d;
                }
            }
            return candidate != null;
        }

        @Override
        public void startExecuting() {
            p.setAttackTarget(candidate);
            super.startExecuting();
        }

        @Override
        public boolean continueExecuting() {
            return !p.isNoAI() && super.continueExecuting();
        }

        @Override
        public void resetTask() {
            candidate = null;
            super.resetTask();
        }
    }

    public static final class Wander extends ModernRandomStrollGoal {

        private final EntityTasmanianDevil p;

        public Wander(EntityTasmanianDevil p) {
            super(p, 1, 60, 10, 7);
            this.p = p;
        }

        @Override
        protected int getExecutionChance() {
            return 30;
        }

        @Override
        public boolean shouldExecute() {
            return p.canForage() && p.shouldMove() && super.shouldExecute();
        }

        @Override
        public boolean continueExecuting() {
            return p.canForage() && p.shouldMove() && super.continueExecuting();
        }
    }

    public static final class Tempt extends EntityAIBase {

        private final EntityTasmanianDevil p;
        private EntityPlayer player;
        private int retryAt;

        public Tempt(EntityTasmanianDevil p) {
            this.p = p;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!p.canForage() || p.ticksExisted < retryAt) return false;
            player = null;
            double nearest = 100;
            for (Object o : p.worldObj.playerEntities) {
                EntityPlayer candidate = (EntityPlayer) o;
                double d = p.getDistanceSqToEntity(candidate);
                if (candidate.isEntityAlive() && d < nearest && TasmanianRegistry.howl(candidate.getHeldItem())) {
                    player = candidate;
                    nearest = d;
                }
            }
            return player != null;
        }

        @Override
        public boolean continueExecuting() {
            return player != null && p.canForage()
                && player.isEntityAlive()
                && p.getDistanceSqToEntity(player) < 100
                && TasmanianRegistry.howl(player.getHeldItem());
        }

        @Override
        public void startExecuting() {
            p.wake();
        }

        @Override
        public void resetTask() {
            player = null;
            retryAt = p.ticksExisted + 100;
            p.getNavigator()
                .clearPathEntity();
        }

        @Override
        public void updateTask() {
            if ((p.ticksExisted & 1) != 0 || player == null) return;
            p.getLookHelper()
                .setLookPositionWithEntity(player, 30, 30);
            if (p.getDistanceSqToEntity(player) < 6.25) p.getNavigator()
                .clearPathEntity();
            else p.getNavigator()
                .tryMoveToEntityLiving(player, 1.1);
        }
    }

    public static final class Food extends EntityAIBase {

        private final EntityTasmanianDevil p;
        private EntityItem food;
        private int pathDelay;

        public Food(EntityTasmanianDevil p) {
            this.p = p;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!p.canForage() || p.getRNG()
                .nextInt(10) != 0 && p.worldObj.getTotalWorldTime() % 10 != 0) return false;
            food = null;
            double nearest = Double.MAX_VALUE;
            net.minecraft.util.AxisAlignedBB box = net.minecraft.util.AxisAlignedBB
                .getBoundingBox(p.posX - 8.5, p.posY - 8.5, p.posZ - 8.5, p.posX + 9.5, p.posY + 9.5, p.posZ + 9.5);
            for (Object o : p.worldObj.getEntitiesWithinAABB(EntityItem.class, box)) {
                EntityItem item = (EntityItem) o;
                double d = p.getDistanceSqToEntity(item);
                if (item.isEntityAlive() && item.ticksExisted > 30
                    && d < nearest
                    && TasmanianRegistry.dropped(item.getEntityItem())) {
                    food = item;
                    nearest = d;
                }
            }
            return food != null;
        }

        @Override
        public boolean continueExecuting() {
            return p.canForage() && food != null
                && food.isEntityAlive()
                && TasmanianRegistry.dropped(food.getEntityItem())
                && (!p.getNavigator()
                    .noPath() || p.getDistanceSqToEntity(food) < 2);
        }

        @Override
        public void startExecuting() {
            p.wake();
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

        @Override
        public void updateTask() {
            if ((p.ticksExisted & 1) != 0 || food == null) return;
            if (p.getDistanceSqToEntity(food) < 2 && p.canEntityBeSeen(food)) {
                p.acceptDroppedFood(food);
                resetTask();
            } else move();
        }

        @Override
        public void resetTask() {
            food = null;
            p.getNavigator()
                .clearPathEntity();
        }
    }

    public static final class Breed extends EntityAIBase {

        private final EntityTasmanianDevil p;
        private EntityTasmanianDevil mate;
        private int time;

        public Breed(EntityTasmanianDevil p) {
            this.p = p;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!p.readyToBreed()) return false;
            mate = null;
            double nearest = 64;
            for (Object o : p.worldObj
                .getEntitiesWithinAABB(EntityTasmanianDevil.class, p.boundingBox.expand(8, 8, 8))) {
                EntityTasmanianDevil other = (EntityTasmanianDevil) o;
                double d = p.getDistanceSqToEntity(other);
                if (other != p && other.readyToBreed() && d < nearest) {
                    mate = other;
                    nearest = d;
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
                .setLookPositionWithEntity(mate, 10, p.getVerticalFaceSpeed());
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

    private TasmanianGoals() {}
}
