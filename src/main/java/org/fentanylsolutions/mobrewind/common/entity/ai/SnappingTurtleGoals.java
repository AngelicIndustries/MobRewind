/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle;

/** One MOVE owner at a time; underwater destinations are above the floor, never embedded in it. */
public final class SnappingTurtleGoals {

    public static final class Melee extends EntityAIBase {

        private final EntityAlligatorSnappingTurtle turtle;
        private int delay;

        public Melee(EntityAlligatorSnappingTurtle t) {
            turtle = t;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return !turtle.isInLove() && turtle.validVictim(turtle.getAttackTarget());
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void startExecuting() {
            delay = 0;
            turtle.setWaiting(false);
        }

        @Override
        public void resetTask() {
            turtle.stopMoving();
        }

        @Override
        public void updateTask() {
            EntityLivingBase target = turtle.getAttackTarget();
            if (target == null) return;
            turtle.getLookHelper()
                .setLookPositionWithEntity(target, 30, 30);
            if (turtle.getDistanceToEntity(target) < 1.6 && turtle.clearBite(target)) turtle.stopMoving();
            else if (--delay <= 0) {
                delay = 10;
                turtle.getNavigator()
                    .tryMoveToEntityLiving(target, 1.3);
            }
        }
    }

    public static final class FindWater extends EntityAIBase {

        private final EntityAlligatorSnappingTurtle turtle;
        private int x, y, z, time;

        public FindWater(EntityAlligatorSnappingTurtle t) {
            turtle = t;
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (turtle.isInWater() || turtle.isWaiting()
                || turtle.isInLove()
                || turtle.getAttackTarget() != null
                || !turtle.onGround
                || turtle.getRNG()
                    .nextInt(30) != 0)
                return false;
            int bx = MathHelper.floor_double(turtle.posX), by = MathHelper.floor_double(turtle.posY),
                bz = MathHelper.floor_double(turtle.posZ);
            for (int i = 0; i < 15; i++) {
                x = bx + turtle.getRNG()
                    .nextInt(10) - 5;
                z = bz + turtle.getRNG()
                    .nextInt(10) - 5;
                y = by + 3;
                if (!turtle.worldObj.blockExists(x, y, z)) continue;
                while (y > 1 && turtle.worldObj.isAirBlock(x, y, z)) y--;
                if (turtle.worldObj.getBlock(x, y, z)
                    .getMaterial() == Material.water && turtle.getNavigator()
                        .tryMoveToXYZ(x + .5, y, z + .5, 1))
                    return true;
            }
            return false;
        }

        @Override
        public void startExecuting() {
            time = 0;
        }

        @Override
        public boolean continueExecuting() {
            return ++time < 100 && !turtle.isInWater()
                && !turtle.isInLove()
                && turtle.getAttackTarget() == null
                && !turtle.getNavigator()
                    .noPath();
        }

        @Override
        public void resetTask() {
            turtle.stopMoving();
        }
    }

    public static final class Wander extends EntityAIBase {

        private final EntityAlligatorSnappingTurtle turtle;
        private final EntityAIWander land;
        private boolean landMode;
        private int time;

        public Wander(EntityAlligatorSnappingTurtle t) {
            turtle = t;
            land = new EntityAIWander(t, 1);
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (turtle.isWaiting() || turtle.isInLove() || turtle.getAttackTarget() != null) return false;
            landMode = !turtle.isInWater();
            if (landMode) return turtle.getRNG()
                .nextInt(5) < 4 && land.shouldExecute();
            if (turtle.getRNG()
                .nextInt(120) != 0) return false;
            int bx = MathHelper.floor_double(turtle.posX), by = MathHelper.floor_double(turtle.posY),
                bz = MathHelper.floor_double(turtle.posZ);
            for (int i = 0; i < 15; i++) {
                int x = bx + turtle.getRNG()
                    .nextInt(10) - 5, z = bz
                        + turtle.getRNG()
                            .nextInt(10)
                        - 5,
                    y = by + 3;
                if (!turtle.worldObj.blockExists(x, y, z)) continue;
                while (y > 1 && (turtle.worldObj.isAirBlock(x, y, z) || turtle.worldObj.getBlock(x, y, z)
                    .getMaterial() == Material.water)) y--;
                if (turtle.worldObj.getBlock(x, y + 1, z)
                    .getMaterial() == Material.water && turtle.getNavigator()
                        .tryMoveToXYZ(x + .5, y + 1, z + .5, 1))
                    return true;
            }
            return false;
        }

        @Override
        public void startExecuting() {
            time = 0;
            if (landMode) land.startExecuting();
        }

        @Override
        public boolean continueExecuting() {
            return !turtle.isWaiting() && !turtle.isInLove()
                && turtle.getAttackTarget() == null
                && ++time < 200
                && (landMode ? land.continueExecuting()
                    : !turtle.getNavigator()
                        .noPath());
        }

        @Override
        public void resetTask() {
            if (landMode) land.resetTask();
            turtle.stopMoving();
        }
    }

    private SnappingTurtleGoals() {}
}
