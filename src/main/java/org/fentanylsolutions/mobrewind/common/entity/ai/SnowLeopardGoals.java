/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.mobrewind.common.entity.EntitySnowLeopard;

public final class SnowLeopardGoals {

    public static final class Melee extends EntityAIBase {

        private final EntitySnowLeopard cat;
        private EntityLivingBase victim;
        private Vec3 vantage;
        private boolean stalking, launchReady;
        private int cadence, pathDelay, stalkAge, jumpCooldown;

        public Melee(EntitySnowLeopard cat) {
            this.cat = cat;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase v = cat.getAttackTarget();
            return v != null && v.isEntityAlive()
                && !cat.isChild()
                && !cat.isResting()
                && (!cat.isInLove() || v == cat.getAITarget());
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute() && victim == cat.getAttackTarget();
        }

        @Override
        public void startExecuting() {
            victim = cat.getAttackTarget();
            stalking = cat.getDistanceSqToEntity(victim)
                > (victim instanceof EntityPlayer && victim == cat.getAITarget() ? 100 : 16);
            launchReady = false;
            vantage = null;
            cadence = pathDelay = stalkAge = jumpCooldown = 0;
        }

        @Override
        public void resetTask() {
            cat.setSlSneaking(false);
            cat.endLeap();
            cat.stopMoving();
            victim = null;
            vantage = null;
            stalking = launchReady = false;
        }

        @Override
        public void updateTask() {
            if (cadence++ % 2 != 0 || victim == null) return;
            if (jumpCooldown > 0) jumpCooldown--;
            double distance = cat.getDistanceSqToEntity(victim);
            cat.getLookHelper()
                .setLookPositionWithEntity(victim, 30, 10);
            if (cat.isLeaping()) return;
            if (stalking) {
                stalkAge++;
                cat.setSlSneaking(!launchReady);
                if (!launchReady) {
                    if (vantage == null || victim.getDistanceSq(vantage.xCoord, vantage.yCoord, vantage.zCoord) > 250) {
                        vantage = findVantage();
                        pathDelay = 0;
                    }
                    if (vantage != null && cat.getDistanceSq(vantage.xCoord, vantage.yCoord, vantage.zCoord) < 9
                        && cat.canEntityBeSeen(victim)
                        || stalkAge > 20 && distance < 9 && cat.canEntityBeSeen(victim)) {
                        launchReady = true;
                        cat.stopMoving();
                    } else if (stalkAge > 100) {
                        stalking = false;
                        cat.setSlSneaking(false);
                        vantage = null;
                        cat.stopMoving();
                    } else if (--pathDelay <= 0) {
                        pathDelay = 10;
                        boolean path = vantage != null && cat.getNavigator()
                            .tryMoveToXYZ(vantage.xCoord, vantage.yCoord, vantage.zCoord, 1);
                        if (!path) cat.getNavigator()
                            .tryMoveToEntityLiving(victim, 1);
                    }
                }
                if (launchReady && jumpCooldown == 0 && cat.onGround) {
                    if (cat.beginLeap(victim)) jumpCooldown = 10 + cat.getRNG()
                        .nextInt(10);
                    else if (stalkAge > 120) {
                        stalking = false;
                        cat.setSlSneaking(false);
                    }
                }
                if (launchReady && distance < 9 && !cat.isLeaping() && jumpCooldown > 0) {
                    stalking = false;
                    launchReady = false;
                }
            } else {
                cat.setSlSneaking(false);
                if (--pathDelay <= 0) {
                    pathDelay = 10;
                    cat.getNavigator()
                        .tryMoveToEntityLiving(victim, 1);
                }
                if (distance < 9) cat.attackEntityAsMob(victim);
            }
        }

        private Vec3 findVantage() {
            Vec3 best = null;
            double directionX = victim.posX - cat.posX, directionZ = victim.posZ - cat.posZ;
            for (int i = 0; i < 100; i++) {
                int x = MathHelper.floor_double(victim.posX) + cat.getRNG()
                    .nextInt(17) - 8, z = MathHelper.floor_double(victim.posZ)
                        + cat.getRNG()
                            .nextInt(17)
                        - 8,
                    y = MathHelper.floor_double(victim.posY) + cat.getRNG()
                        .nextInt(7) - 2;
                double dx = x + .5 - victim.posX, dz = z + .5 - victim.posZ;
                if (dx * directionX + dz * directionZ < 0 || victim.getDistanceSq(x + .5, y, z + .5) <= 50
                    || y < 1
                    || y > 252
                    || !cat.worldObj.blockExists(x, y, z)
                    || cat.worldObj.getBlock(x, y, z)
                        .getMaterial()
                        .isLiquid())
                    continue;
                double half = cat.width * .5;
                AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
                    x + .5 - half,
                    y + .001,
                    z + .5 - half,
                    x + .5 + half,
                    y + cat.height,
                    z + .5 + half);
                if (!cat.worldObj.func_147461_a(box)
                    .isEmpty() || cat.worldObj.func_147461_a(box.getOffsetBoundingBox(0, -.05, 0))
                        .isEmpty())
                    continue;
                if (best == null || y > best.yCoord) best = Vec3.createVectorHelper(x + .5, y, z + .5);
            }
            return best;
        }
    }

    public static final class Food extends EntityAIBase {

        private final EntitySnowLeopard cat;
        private EntityItem target;
        private int age, pathDelay;

        public Food(EntitySnowLeopard cat) {
            this.cat = cat;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!cat.wantsFood() || cat.worldObj.getTotalWorldTime() % 10 != 0 && cat.getRNG()
                .nextInt(10) != 0) return false;
            double best = Double.MAX_VALUE;
            target = null;
            for (Object o : cat.worldObj.getEntitiesWithinAABB(EntityItem.class, cat.boundingBox.expand(9, 9, 9))) {
                EntityItem e = (EntityItem) o;
                double d = cat.getDistanceSqToEntity(e);
                if (!e.isDead && e.ticksExisted > 30 && cat.canTargetItem(e.getEntityItem()) && d < best) {
                    target = e;
                    best = d;
                }
            }
            return target != null;
        }

        @Override
        public boolean continueExecuting() {
            return cat.wantsFood() && target != null
                && !target.isDead
                && cat.canTargetItem(target.getEntityItem())
                && age < 240;
        }

        @Override
        public void startExecuting() {
            age = pathDelay = 0;
            cat.setFoodGoalActive(true);
        }

        @Override
        public void resetTask() {
            cat.setFoodGoalActive(false);
            target = null;
            cat.stopMoving();
        }

        @Override
        public void updateTask() {
            if (age++ % 2 != 0 || target == null) return;
            if (cat.consumeOffering(target)) {
                resetTask();
                return;
            }
            if (--pathDelay <= 0) {
                pathDelay = 30 + cat.getRNG()
                    .nextInt(40);
                cat.getNavigator()
                    .tryMoveToXYZ(target.posX, target.posY, target.posZ, 1);
            }
        }
    }

    private SnowLeopardGoals() {}
}
