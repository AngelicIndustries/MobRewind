/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.api.cockroach.CockroachRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityCockroach;

public final class CockroachGoals {

    private abstract static class Goal extends EntityAIBase {

        final EntityCockroach mob;

        Goal(EntityCockroach mob) {
            this.mob = mob;
            setMutexBits(3);
        }

        @Override
        public void resetTask() {
            mob.getNavigator()
                .clearPathEntity();
        }

        boolean free() {
            return mob.isEntityAlive() && !mob.isDancing() && !mob.isInLove();
        }
    }

    public static final class Tempt extends Goal {

        private EntityPlayer player;
        private int retry;

        public Tempt(EntityCockroach mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!free() || mob.ticksExisted < retry) return false;
            player = mob.worldObj.getClosestPlayerToEntity(mob, 10);
            return player != null && CockroachRegistry.isFoodstuff(player.getCurrentEquippedItem());
        }

        @Override
        public boolean continueExecuting() {
            return free() && player != null
                && player.isEntityAlive()
                && mob.getDistanceSqToEntity(player) < 100
                && CockroachRegistry.isFoodstuff(player.getCurrentEquippedItem());
        }

        @Override
        public void updateTask() {
            mob.getLookHelper()
                .setLookPositionWithEntity(player, 30, 30);
            if (mob.getDistanceSqToEntity(player) < 6.25) mob.getNavigator()
                .clearPathEntity();
            else mob.getNavigator()
                .tryMoveToEntityLiving(player, 1);
        }

        @Override
        public void resetTask() {
            super.resetTask();
            player = null;
            retry = mob.ticksExisted + 100;
        }
    }

    public static final class FleeLight extends Goal {

        private double x, y, z;

        public FleeLight(EntityCockroach mob) {
            super(mob);
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!free() || mob.isBreaded()
                || mob.getAttackTarget() != null
                || mob.getRNG()
                    .nextInt(34) != 0)
                return false;
            int bx = MathHelper.floor_double(mob.posX), by = MathHelper.floor_double(mob.posY),
                bz = MathHelper.floor_double(mob.posZ);
            if (mob.worldObj.getBlockLightValue(bx, by, bz) < 10) return false;
            for (int i = 0; i < 10; i++) {
                int tx = bx + mob.getRNG()
                    .nextInt(20) - 10, ty = by
                        + mob.getRNG()
                            .nextInt(6)
                        - 3,
                    tz = bz + mob.getRNG()
                        .nextInt(20) - 10;
                if (mob.worldObj.blockExists(tx, ty, tz) && mob.worldObj.getBlockLightValue(tx, ty, tz) < 10) {
                    x = tx + .5;
                    y = ty;
                    z = tz + .5;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return free() && !mob.isBreaded()
                && !mob.getNavigator()
                    .noPath();
        }

        @Override
        public void startExecuting() {
            mob.getNavigator()
                .tryMoveToXYZ(x, y, z, 1);
        }
    }

    public static final class Food extends Goal {

        private EntityItem item;
        private int search, route;

        public Food(EntityCockroach mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!mob.wantsFood() || mob.ticksExisted < search) return false;
            search = mob.ticksExisted + 10;
            item = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(
                EntityItem.class,
                AxisAlignedBB.getBoundingBox(
                    mob.posX - 8.5,
                    mob.posY - 8.5,
                    mob.posZ - 8.5,
                    mob.posX + 9.5,
                    mob.posY + 9.5,
                    mob.posZ + 9.5))) {
                EntityItem candidate = (EntityItem) o;
                double distance = mob.getDistanceSqToEntity(candidate);
                if (org.fentanylsolutions.mobrewind.config.MobConfig.debugCockroach && mob.getCustomNameTag()
                    .startsWith("CockroachTrace"))
                    org.fentanylsolutions.mobrewind.MobRewind.LOG.info(
                        "[CockroachFoodTrace] candidate mob={} item={} xyz={},{},{} food={} dead={} sight={} d2={}",
                        mob.getEntityId(),
                        candidate.getEntityItem(),
                        candidate.posX,
                        candidate.posY,
                        candidate.posZ,
                        mob.canTargetItem(candidate.getEntityItem()),
                        candidate.isDead,
                        mob.canEntityBeSeen(candidate),
                        distance);
                if (!candidate.isDead && mob.canTargetItem(candidate.getEntityItem())
                    && distance < best
                    && mob.canEntityBeSeen(candidate)) {
                    best = distance;
                    item = candidate;
                }
            }
            return item != null;
        }

        @Override
        public boolean continueExecuting() {
            return mob.wantsFood() && item != null
                && !item.isDead
                && mob.canTargetItem(item.getEntityItem())
                && mob.getDistanceSqToEntity(item) < 256;
        }

        @Override
        public void startExecuting() {
            route = 0;
        }

        @Override
        public void updateTask() {
            mob.getLookHelper()
                .setLookPositionWithEntity(item, 30, 30);
            if (mob.getDistanceSqToEntity(item) < 2) {
                mob.consumeOffering(item);
                mob.getNavigator()
                    .clearPathEntity();
            } else if (--route <= 0) {
                route = 10;
                boolean routed = mob.getNavigator()
                    .tryMoveToEntityLiving(item, 1);
                if (org.fentanylsolutions.mobrewind.config.MobConfig.debugCockroach && mob.getCustomNameTag()
                    .startsWith("CockroachTrace"))
                    org.fentanylsolutions.mobrewind.MobRewind.LOG.info(
                        "[CockroachFoodTrace] route={} mob={},{},{} item={},{},{} ground={} path={}",
                        routed,
                        mob.posX,
                        mob.posY,
                        mob.posZ,
                        item.posX,
                        item.posY,
                        item.posZ,
                        mob.onGround,
                        mob.getNavigator()
                            .getPath());
            }
        }

        @Override
        public void resetTask() {
            super.resetTask();
            item = null;
        }
    }

    private CockroachGoals() {}
}
