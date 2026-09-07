/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITarget;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.mobrewind.api.dropbear.DropbearRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityDropBear;

public final class DropbearGoals {

    public static final class Move extends EntityMoveHelper {

        private final EntityDropBear p;
        private double x, y, z, speed;
        private boolean moving;

        public Move(EntityDropBear p) {
            super(p);
            this.p = p;
        }

        @Override
        public void setMoveTo(double x, double y, double z, double speed) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.speed = speed;
            moving = true;
        }

        @Override
        public boolean isUpdating() {
            return moving;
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
            if (!moving || p.isNoAI()) return;
            moving = false;
            double dx = x - p.posX, dz = z - p.posZ, dy = y - p.posY, dist = Math.hypot(dx, dz);
            if (dist < .1) return;
            float desired = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
            p.rotationYaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(desired - p.rotationYaw), -15, 15);
            float error = Math.abs(MathHelper.wrapAngleTo180_float(desired - p.rotationYaw));
            double alignment = Math.max(0, Math.cos(Math.toRadians(error)));
            if (p.isUpsideDown()) {
                double accel = speed * 1.1 * .05 * Math.min(1, dist / .7) * alignment;
                p.motionX += dx / dist * accel;
                p.motionZ += dz / dist * accel;
            } else if (!p.isRising()) {
                p.setAIMoveSpeed(
                    (float) (speed * p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue() * alignment));
                if (dy > p.stepHeight && dist < Math.max(1, p.width) && error < 45) p.getJumpHelper()
                    .setJumping();
            }
        }
    }

    private abstract static class Goal extends EntityAIBase {

        final EntityDropBear p;
        private int last = -1;

        Goal(EntityDropBear p) {
            this.p = p;
            setMutexBits(3);
        }

        @Override
        public final void updateTask() {
            if (last != p.ticksExisted && (p.ticksExisted & 1) == 0) {
                last = p.ticksExisted;
                tick();
            }
        }

        abstract void tick();

        @Override
        public void resetTask() {
            p.getNavigator()
                .clearPathEntity();
            ((Move) p.getMoveHelper()).stop();
        }
    }

    public static final class Melee extends Goal {

        public Melee(EntityDropBear p) {
            super(p);
        }

        @Override
        public boolean shouldExecute() {
            return !p.isNoAI() && p.getAttackTarget() != null
                && p.getAttackTarget()
                    .isEntityAlive();
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        void tick() {
            EntityLivingBase target = p.getAttackTarget();
            if (target == null) return;
            p.getLookHelper()
                .setLookPositionWithEntity(target, 30, 30);
            if (p.isUpsideDown()) {
                double dx = target.posX - p.posX, dz = target.posZ - p.posZ;
                if (dx * dx + dz * dz < 2.5 && p.canEntityBeSeen(target)) {
                    p.setUpsideDown(false);
                    p.motionY = Math.min(p.motionY, -.08);
                } else p.getMoveHelper()
                    .setMoveTo(target.posX, p.posY, target.posZ, 1.1);
            } else if (p.onGround) p.getNavigator()
                .tryMoveToEntityLiving(target, 1.2);
            if (p.getDistanceSqToEntity(target) < 9 && p.canEntityBeSeen(target)) p.attackEntityAsMob(target);
        }
    }

    public static final class Wander extends Goal {

        private double x, y, z;
        private int expires;
        private boolean ceiling;

        public Wander(EntityDropBear p) {
            super(p);
        }

        @Override
        public boolean shouldExecute() {
            if (p.isNoAI() || p.isRising()
                || p.getAttackTarget() != null
                || p.getRNG()
                    .nextInt(25) != 0)
                return false;
            ceiling = p.isUpsideDown();
            if (ceiling) {
                for (int i = 0; i < 15; i++) {
                    x = MathHelper.floor_double(p.posX) + p.getRNG()
                        .nextInt(16) - 8 + .5;
                    z = MathHelper.floor_double(p.posZ) + p.getRNG()
                        .nextInt(16) - 8 + .5;
                    int roof = p.ceiling(x, z, MathHelper.floor_double(p.posY) - 2, 128);
                    if (roof >= 0) {
                        y = roof - p.height;
                        return true;
                    }
                }
                return false;
            }
            Vec3 point = RandomPositionGenerator.findRandomTarget(p, 10, 7);
            if (point == null) return false;
            x = point.xCoord;
            y = point.yCoord;
            z = point.zCoord;
            return true;
        }

        @Override
        public void startExecuting() {
            expires = p.ticksExisted + 200;
            if (!ceiling) p.getNavigator()
                .tryMoveToXYZ(x, y, z, 1);
        }

        @Override
        public boolean continueExecuting() {
            double dx = x - p.posX, dz = z - p.posZ;
            return !p.isNoAI() && p.getAttackTarget() == null
                && ceiling == p.isUpsideDown()
                && p.ticksExisted < expires
                && (ceiling ? dx * dx + dz * dz > 4
                    : !p.getNavigator()
                        .noPath());
        }

        @Override
        void tick() {
            if (ceiling) p.getMoveHelper()
                .setMoveTo(x, y, z, .7);
        }
    }

    public static final class Target extends EntityAITarget {

        private final EntityDropBear p;
        private EntityLivingBase candidate;

        public Target(EntityDropBear p) {
            super(p, true, false);
            this.p = p;
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (p.isNoAI() || p.getRNG()
                .nextInt(5) != 0) return false;
            double range = p.getEntityAttribute(SharedMonsterAttributes.followRange)
                .getAttributeValue(), nearest = range * range;
            AxisAlignedBB box = p.boundingBox.expand(range, 0, range);
            box.minY = 0;
            box.maxY = p.worldObj.getActualHeight();
            candidate = null;
            for (Object o : p.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                EntityLivingBase v = (EntityLivingBase) o;
                double dist = p.getDistanceSqToEntity(v);
                if (DropbearRegistry.prey(v) && dist < nearest && isSuitableTarget(v, false)) {
                    candidate = v;
                    nearest = dist;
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

    private DropbearGoals() {}
}
