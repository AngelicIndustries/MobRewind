/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMate;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.mobrewind.api.seal.SealRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityOrca;
import org.fentanylsolutions.mobrewind.common.entity.EntitySeal;

/** All navigation writers share movement mutexes. Timed source non-every-tick goals advance every two wall ticks. */
public final class SealGoals {

    public static void install(EntitySeal seal) {
        seal.tasks.addTask(0, new Bask(seal));
        seal.tasks.addTask(1, new Breathe(seal));
        seal.tasks.addTask(2, new EntityAIMate(seal, 1));
        seal.tasks.addTask(3, new ChangeHabitat(seal));
        seal.tasks.addTask(4, new Panic(seal));
        seal.tasks.addTask(5, new EntityAIAttackOnCollide(seal, 1, true));
        seal.tasks.addTask(6, new Dive(seal));
        seal.tasks.addTask(6, new Food(seal));
        seal.tasks.addTask(7, new Wander(seal));
        seal.tasks.addTask(8, new EntityAILookIdle(seal));
        seal.tasks.addTask(8, new EntityAIWatchClosest(seal, EntityPlayer.class, 6));
        seal.tasks.addTask(9, new EntityAIAvoidEntity(seal, EntityOrca.class, 20, 1.3, 1));
        seal.tasks.addTask(10, new Tempt(seal));
        seal.targetTasks.addTask(1, new Prey(seal));
    }

    private abstract static class Goal extends EntityAIBase {

        final EntitySeal mob;

        Goal(EntitySeal mob) {
            this.mob = mob;
            setMutexBits(3);
        }

        @Override
        public void resetTask() {
            mob.getNavigator()
                .clearPathEntity();
        }

        int x() {
            return MathHelper.floor_double(mob.posX);
        }

        int y() {
            return MathHelper.floor_double(mob.posY);
        }

        int z() {
            return MathHelper.floor_double(mob.posZ);
        }

        boolean water(int x, int y, int z) {
            return mob.worldObj.blockExists(x, y, z) && mob.worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water;
        }

        boolean clear(int x, int y, int z) {
            return ((AmphibiousPathNavigator) mob.getNavigator()).clearWater(x, y, z);
        }

        boolean available() {
            return mob.revengeCooldown == 0 && !mob.isInLove() && mob.getAttackTarget() == null;
        }
    }

    private static final class Bask extends Goal {

        Bask(EntitySeal mob) {
            super(mob);
            setMutexBits(5);
        }

        @Override
        public boolean shouldExecute() {
            if (!mob.isBasking() || mob.isInWater() || !available() || mob.hasPendingReward()) return false;
            // Source target-selector food navigation otherwise fights the resting goal indefinitely.
            if (mob.ticksExisted % 3 == 0)
                for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityItem.class, mob.boundingBox.expand(8, 3, 8))) {
                    EntityItem item = (EntityItem) o;
                    if (!item.isDead && mob.wantsFood(item.getEntityItem())) {
                        mob.setBasking(false);
                        return false;
                    }
                }
            return true;
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void updateTask() {
            mob.getNavigator()
                .clearPathEntity();
        }

        @Override
        public void resetTask() {
            super.resetTask();
            mob.setBasking(false);
        }
    }

    private static final class Breathe extends Goal {

        Breathe(EntitySeal mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            return mob.getAir() < 140;
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public boolean isInterruptible() {
            return false;
        }

        @Override
        public void updateTask() {
            mob.setBasking(false);
            if (mob.ticksExisted % 10 != 0 && mob.getMoveHelper()
                .isUpdating()) return;
            int px = x(), pz = z(), top = y();
            while (top < Math.min(254, y() + 8) && water(px, top, pz)) top++;
            mob.getNavigator()
                .clearPathEntity();
            // The final half-block above the water raises its eyes without requiring an unsupported air A* node.
            mob.getMoveHelper()
                .setMoveTo(px + .5, top - .1, pz + .5, 1);
        }
    }

    private static final class ChangeHabitat extends Goal {

        private ChunkCoordinates target;
        private int elapsed, nextSearch;

        ChangeHabitat(EntitySeal mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!available() || mob.hasPendingReward() || mob.isBasking() || mob.ticksExisted < nextSearch)
                return false;
            nextSearch = mob.ticksExisted + 20;
            boolean leave = mob.isInWater() && mob.shouldLeaveWater();
            if (!leave && (mob.isInWater() || !mob.onGround || !mob.shouldEnterWater())) return false;
            target = null;
            for (int i = 0; i < 15; i++) {
                int px = x() + mob.getRNG()
                    .nextInt(32) - 16, pz = z()
                        + mob.getRNG()
                            .nextInt(32)
                        - 16,
                    py = Math.min(254, y() + 3);
                if (!mob.worldObj.blockExists(px, py, pz)) continue;
                while (py > 1 && mob.worldObj.isAirBlock(px, py, pz)) py--;
                if (leave) {
                    if (water(px, py, pz) || !clear(px, py + 1, pz)) continue;
                    boolean wet = false;
                    for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                        for (int dy = -1; dy <= 0; dy++) if (water(px + dx, py + 1 + dy, pz + dz)) wet = true;
                    if (wet) continue;
                    py++;
                } else if (!water(px, py, pz) || !clear(px, py, pz)) continue;
                net.minecraft.pathfinding.PathEntity path = mob.getNavigator()
                    .getPathToXYZ(px + .5, py, pz + .5);
                if (path != null) {
                    target = new ChunkCoordinates(px, py, pz);
                    break;
                }
            }
            return target != null;
        }

        @Override
        public void startExecuting() {
            elapsed = 0;
            mob.getNavigator()
                .tryMoveToXYZ(target.posX + .5, target.posY, target.posZ + .5, 1);
        }

        @Override
        public boolean continueExecuting() {
            return available() && !mob.hasPendingReward()
                && ++elapsed < 300
                && !mob.getNavigator()
                    .noPath();
        }
    }

    private static final class Panic extends Goal {

        private Vec3 target;
        private int elapsed;

        Panic(EntitySeal mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase attacker = mob.getAITarget();
            if (attacker == null || !attacker.isEntityAlive()) return false;
            target = RandomPositionGenerator.findRandomTargetBlockAwayFrom(
                mob,
                16,
                7,
                Vec3.createVectorHelper(attacker.posX, attacker.posY, attacker.posZ));
            return target != null;
        }

        @Override
        public void startExecuting() {
            elapsed = 0;
            mob.setBasking(false);
            mob.getNavigator()
                .tryMoveToXYZ(target.xCoord, target.yCoord, target.zCoord, 1.6);
        }

        @Override
        public boolean continueExecuting() {
            return mob.revengeCooldown > 0 && ++elapsed < 100
                && !mob.getNavigator()
                    .noPath();
        }
    }

    public static final class Dive extends Goal {

        private ChunkCoordinates dig;
        private int digTicks, elapsed, nextSearch;

        public Dive(EntitySeal mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!available() || mob.feeder() == null || mob.ticksExisted < nextSearch) return false;
            if (mob.getHeldItem() != null || !mob.pendingRewardKey()
                .isEmpty()) return true;
            nextSearch = mob.ticksExisted + 20;
            dig = null;
            for (int i = 0; i < 15; i++) {
                int px = x() + mob.getRNG()
                    .nextInt(15) - 7, pz = z()
                        + mob.getRNG()
                            .nextInt(15)
                        - 7,
                    py = y() + (mob.isInWater() ? 0 : 3);
                if (!mob.worldObj.blockExists(px, py, pz)) continue;
                while (py > 1 && mob.worldObj.isAirBlock(px, py, pz)) py--;
                if (!water(px, py, pz)) continue;
                while (py > 1 && water(px, py, pz)) py--;
                if (SealRegistry
                    .isDiggable(mob.worldObj.getBlock(px, py, pz), mob.worldObj.getBlockMetadata(px, py, pz))
                    && water(px, py + 1, pz)
                    && clear(px, py + 1, pz)) {
                    dig = new ChunkCoordinates(px, py, pz);
                    return true;
                }
            }
            return false;
        }

        @Override
        public void startExecuting() {
            digTicks = elapsed = 0;
            mob.setBasking(false);
            mob.trace("DIVE_START");
        }

        @Override
        public boolean continueExecuting() {
            return available() && mob.feeder() != null
                && elapsed < 1200
                && (mob.getHeldItem() != null || !mob.pendingRewardKey()
                    .isEmpty() || dig != null && water(dig.posX, dig.posY + 1, dig.posZ));
        }

        @Override
        public void updateTask() {
            elapsed++;
            mob.setBasking(false);
            if (mob.getHeldItem() != null) {
                mob.setDigging(false);
                EntityPlayer player = mob.feeder();
                if (mob.deliverReward(player)) {
                    mob.getNavigator()
                        .clearPathEntity();
                    return;
                }
                if (elapsed % 10 == 1) mob.getNavigator()
                    .tryMoveToEntityLiving(player, 1);
            } else if (!mob.pendingRewardKey()
                .isEmpty()) {
                    mob.setDigging(false);
                    mob.getNavigator()
                        .clearPathEntity();
                } else if (dig != null) {
                    if (mob.getDistanceSq(dig.posX + .5, dig.posY + 1.5, dig.posZ + .5) < 2) {
                        mob.getNavigator()
                            .clearPathEntity();
                        mob.setDigging(true);
                        if (elapsed % 2 == 0) {
                            digTicks++;
                            if (digTicks % 5 == 0) mob.playSound(
                                mob.worldObj.getBlock(dig.posX, dig.posY, dig.posZ).stepSound.getStepResourcePath(),
                                1,
                                .5F + mob.getRNG()
                                    .nextFloat() * .5F);
                            if (digTicks >= 100) {
                                mob.commitReward();
                                digTicks = 0;
                            }
                        }
                    } else {
                        mob.setDigging(false);
                        if (elapsed % 10 == 1) mob.getNavigator()
                            .tryMoveToXYZ(dig.posX + .5, dig.posY + 1, dig.posZ + .5, 1);
                    }
                }
        }

        @Override
        public void resetTask() {
            super.resetTask();
            mob.setDigging(false);
            dig = null;
            digTicks = elapsed = 0;
        }
    }

    private static final class Food extends Goal {

        private EntityItem target;
        private int elapsed, nextSearch;

        Food(EntitySeal mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!available() || mob.hasPendingReward() || mob.ticksExisted < nextSearch) return false;
            nextSearch = mob.ticksExisted + 10;
            target = null;
            double nearest = 256;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(
                EntityItem.class,
                net.minecraft.util.AxisAlignedBB.getBoundingBox(
                    mob.posX - 8.5,
                    mob.posY - 8.5,
                    mob.posZ - 8.5,
                    mob.posX + 9.5,
                    mob.posY + 9.5,
                    mob.posZ + 9.5))) {
                EntityItem item = (EntityItem) o;
                double distance = mob.getDistanceSqToEntity(item);
                if (!item.isDead && mob.wantsFood(item.getEntityItem())
                    && distance < nearest
                    && mob.canEntityBeSeen(item)) {
                    target = item;
                    nearest = distance;
                }
            }
            return target != null;
        }

        @Override
        public void startExecuting() {
            elapsed = 0;
            mob.setBasking(false);
        }

        @Override
        public boolean continueExecuting() {
            return target != null && !target.isDead
                && available()
                && elapsed < 200
                && mob.wantsFood(target.getEntityItem());
        }

        @Override
        public void updateTask() {
            elapsed++;
            if (mob.consumeOffering(target)) {
                target = null;
                mob.getNavigator()
                    .clearPathEntity();
                return;
            }
            if (elapsed % 10 == 1) mob.getNavigator()
                .tryMoveToEntityLiving(target, 1);
        }

        @Override
        public void resetTask() {
            super.resetTask();
            target = null;
        }
    }

    private static final class Wander extends ModernRandomStrollGoal {

        private final EntitySeal seal;

        Wander(EntitySeal seal) {
            super(seal, 1, 7, 10, 7);
            this.seal = seal;
        }

        @Override
        public boolean shouldExecute() {
            return !seal.isBasking() && !seal.isInLove()
                && seal.revengeCooldown == 0
                && !seal.hasPendingReward()
                && seal.getAttackTarget() == null
                && super.shouldExecute();
        }

        @Override
        protected Vec3 findTarget() {
            if (!seal.isInWater()) return super.findTarget();
            for (int i = 0; i < 10; i++) {
                int x = MathHelper.floor_double(seal.posX) + seal.getRNG()
                    .nextInt(21) - 10, y = MathHelper.floor_double(seal.posY)
                        + seal.getRNG()
                            .nextInt(15)
                        - 7,
                    z = MathHelper.floor_double(seal.posZ) + seal.getRNG()
                        .nextInt(21) - 10;
                if (seal.worldObj.blockExists(x, y, z) && seal.worldObj.getBlock(x, y, z)
                    .getMaterial() == Material.water
                    && ((AmphibiousPathNavigator) seal.getNavigator()).clearWater(x, y, z))
                    return Vec3.createVectorHelper(x + .5, y, z + .5);
            }
            return null;
        }
    }

    private static final class Tempt extends Goal {

        private EntityPlayer player;

        Tempt(EntitySeal mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!available() || mob.hasPendingReward()) return false;
            player = mob.worldObj.getClosestPlayerToEntity(mob, 10);
            return valid();
        }

        private boolean valid() {
            return player != null && player.isEntityAlive()
                && (SealRegistry.isOffering(player.getHeldItem()) || SealRegistry.isBreedable(player.getHeldItem()));
        }

        @Override
        public boolean continueExecuting() {
            return available() && !mob.hasPendingReward() && valid() && mob.getDistanceSqToEntity(player) < 100;
        }

        @Override
        public void updateTask() {
            mob.getLookHelper()
                .setLookPositionWithEntity(player, 1, 1);
            if (mob.getDistanceSqToEntity(player) < 6.25) mob.getNavigator()
                .clearPathEntity();
            else if (mob.ticksExisted % 10 == 0) mob.getNavigator()
                .tryMoveToEntityLiving(player, 1.1);
        }
    }

    private static final class Prey extends Goal {

        private EntityLivingBase target;

        Prey(EntitySeal mob) {
            super(mob);
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!available() || mob.hasPendingReward()
                || mob.getRNG()
                    .nextInt(19) != 0)
                return false;
            target = null;
            double nearest = 16 * 16;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, mob.boundingBox.expand(16, 8, 16))) {
                EntityLivingBase candidate = (EntityLivingBase) o;
                double distance = mob.getDistanceSqToEntity(candidate);
                if (candidate.isEntityAlive() && SealRegistry.isPrey(candidate)
                    && distance < nearest
                    && mob.canEntityBeSeen(candidate)
                    && mob.getNavigator()
                        .getPathToEntityLiving(candidate) != null) {
                    target = candidate;
                    nearest = distance;
                }
            }
            return target != null;
        }

        @Override
        public void startExecuting() {
            mob.setAttackTarget(target);
            mob.setBasking(false);
        }

        @Override
        public boolean continueExecuting() {
            return target != null && target.isEntityAlive()
                && mob.revengeCooldown == 0
                && mob.getDistanceSqToEntity(target) < 16 * 16;
        }

        @Override
        public void resetTask() {
            mob.setAttackTarget(null);
            target = null;
        }
    }

    private SealGoals() {}
}
