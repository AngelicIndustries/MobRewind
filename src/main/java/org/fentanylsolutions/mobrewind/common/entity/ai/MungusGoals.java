/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.mobrewind.common.entity.EntityMungus;

/** One movement selector prevents feeding, courting and beam goals from writing competing paths. */
public final class MungusGoals {

    private abstract static class Move extends EntityAIBase {

        final EntityMungus mob;

        Move(EntityMungus mob) {
            this.mob = mob;
            setMutexBits(3);
        }

        @Override
        public void resetTask() {
            mob.stopMoving();
        }

        @Override
        public void startExecuting() {
            mob.setBeamTarget(null);
        }
    }

    public static final class Tempt extends Move {

        EntityPlayer player;
        int delay;

        public Tempt(EntityMungus mob) {
            super(mob);
        }

        private boolean valid(EntityPlayer p) {
            return p != null && p.isEntityAlive()
                && (mob.isBreedingItem(p.getHeldItem()) || mob.accepts(p.getHeldItem()));
        }

        @Override
        public boolean shouldExecute() {
            if (delay > 0) {
                delay--;
                return false;
            }
            if (!mob.available()) return false;
            player = mob.worldObj.getClosestPlayerToEntity(mob, 10);
            return valid(player);
        }

        @Override
        public boolean continueExecuting() {
            return mob.available() && valid(player) && mob.getDistanceSqToEntity(player) < 100;
        }

        @Override
        public void updateTask() {
            mob.getLookHelper()
                .setLookPositionWithEntity(player, 30, 30);
            if (mob.getDistanceSqToEntity(player) < 6.25) mob.stopMoving();
            else mob.getNavigator()
                .tryMoveToEntityLiving(player, 1);
        }

        @Override
        public void resetTask() {
            super.resetTask();
            player = null;
            delay = 0;
        }
    }

    public static final class Food extends Move {

        EntityItem item;
        int search, repath;

        public Food(EntityMungus mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!mob.available() || mob.getMushroomCount() >= 5 || ++search % 10 != 0) return false;
            item = null;
            double best = 100;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityItem.class, mob.boundingBox.expand(10, 4, 10))) {
                EntityItem candidate = (EntityItem) o;
                double d = mob.getDistanceSqToEntity(candidate);
                if (!candidate.isDead && mob.accepts(candidate.getEntityItem()) && d < best) {
                    item = candidate;
                    best = d;
                }
            }
            return item != null;
        }

        @Override
        public boolean continueExecuting() {
            return mob.available() && item != null
                && !item.isDead
                && mob.accepts(item.getEntityItem())
                && mob.getDistanceSqToEntity(item) < 144;
        }

        @Override
        public void updateTask() {
            mob.getLookHelper()
                .setLookPositionWithEntity(item, 30, 30);
            if (repath++ % 10 == 0) mob.getNavigator()
                .tryMoveToXYZ(item.posX, item.posY, item.posZ, 1);
            mob.takeFood(item);
        }

        @Override
        public void resetTask() {
            super.resetTask();
            item = null;
        }
    }

    public static final class Grow extends Move {

        private int delay = 70, repath;
        private ChunkCoordinates target;

        public Grow(EntityMungus mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!mob.available() || mob.getBeamCounter() < 0
                || mob.getMushroomCount() == 0
                || mob.getMushroom() == null) return false;
            if (--delay > 0) return false;
            delay = 70 + mob.getRNG()
                .nextInt(150);
            int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
                z = MathHelper.floor_double(mob.posZ);
            for (int dy = -6; dy <= 4; dy++)
                for (int r = 0; r < 20; r++) for (int dx = 0; dx <= r; dx = dx > 0 ? -dx : 1 - dx)
                    for (int dz = dx < r && dx > -r ? r : 0; dz <= r; dz = dz > 0 ? -dz : 1 - dz) {
                        if (!mob.worldObj.blockExists(x + dx, y + dy, z + dz)) continue;
                        if (mob.getMushroom()
                            .matches(mob.worldObj, x + dx, y + dy, z + dz)) {
                            target = new ChunkCoordinates(x + dx, y + dy, z + dz);
                            return true;
                        }
                    }
            return false;
        }

        @Override
        public boolean continueExecuting() {
            return mob.available() && mob.getBeamCounter() >= 0
                && target != null
                && mob.getMushroomCount() > 0
                && mob.getMushroom() != null
                && mob.getDistanceSq(target.posX + .5, target.posY + .5, target.posZ + .5) < 1024
                && mob.worldObj.blockExists(target.posX, target.posY, target.posZ)
                && mob.getMushroom()
                    .matches(mob.worldObj, target.posX, target.posY, target.posZ);
        }

        @Override
        public void updateTask() {
            if (visible(mob, target)) {
                mob.stopMoving();
                mob.setBeamTarget(target);
            } else {
                mob.setBeamTarget(null);
                if (repath++ % 10 == 0) mob.getNavigator()
                    .tryMoveToXYZ(target.posX, target.posY, target.posZ, 1);
            }
        }

        @Override
        public void resetTask() {
            super.resetTask();
            target = null;
            mob.setBeamTarget(null);
        }
    }

    public static final class Wander extends Move {

        Vec3 target;

        public Wander(EntityMungus mob) {
            super(mob);
        }

        @Override
        public boolean shouldExecute() {
            if (!mob.available() || mob.getRNG()
                .nextInt(60) != 0) return false;
            target = RandomPositionGenerator.findRandomTarget(mob, 14, 7);
            return target != null;
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            mob.getNavigator()
                .tryMoveToXYZ(target.xCoord, target.yCoord, target.zCoord, 1);
        }

        @Override
        public boolean continueExecuting() {
            return mob.available() && !mob.getNavigator()
                .noPath();
        }
    }

    public static boolean visible(EntityMungus mob, ChunkCoordinates target) {
        if (target == null || mob.getDistanceSq(target.posX + .5, target.posY + .15, target.posZ + .5) > 1024
            || !mob.worldObj.blockExists(target.posX, target.posY, target.posZ)) return false;
        Vec3 eye = Vec3.createVectorHelper(mob.posX, mob.posY + mob.getEyeHeight(), mob.posZ);
        int x = MathHelper.floor_double(eye.xCoord), y = MathHelper.floor_double(eye.yCoord),
            z = MathHelper.floor_double(eye.zCoord);
        if (mob.worldObj.getBlock(x, y, z)
            .isOpaqueCube()) return false;
        MovingObjectPosition hit = mob.worldObj.func_147447_a(
            eye,
            Vec3.createVectorHelper(target.posX + .5, target.posY + .15, target.posZ + .5),
            false,
            true,
            false);
        return hit == null || hit.blockX == target.posX && hit.blockY == target.posY && hit.blockZ == target.posZ;
    }

    private MungusGoals() {}
}
