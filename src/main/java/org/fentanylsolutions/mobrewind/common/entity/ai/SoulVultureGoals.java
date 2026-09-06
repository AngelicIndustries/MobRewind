/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntitySoulVulture;

/** Mutually exclusive MOVE/LOOK goals with the measured ordinary modern two-tick update cadence. */
public final class SoulVultureGoals {

    public abstract static class FlightGoal extends EntityAIBase {

        protected final EntitySoulVulture bird;
        private int cadence;

        protected FlightGoal(EntitySoulVulture b) {
            bird = b;
            setMutexBits(3);
        }

        @Override
        public void startExecuting() {
            cadence = 0;
        }

        @Override
        public void resetTask() {
            bird.stopFlightIntent();
        }

        @Override
        public final void updateTask() {
            if (cadence++ % 2 == 0) tickGoal();
        }

        protected abstract void tickGoal();
    }

    public static final class Circle extends FlightGoal {

        private int circleTicks, yLevel;
        private float speed, radius;
        private boolean clockwise;

        public Circle(EntitySoulVulture b) {
            super(b);
        }

        @Override
        public boolean shouldExecute() {
            return bird.isFlying() && bird.getPerchPos() != null && !bird.shouldSwoop();
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            circleTicks = 0;
            speed = .8F + bird.getRNG()
                .nextFloat() * .4F;
            yLevel = bird.getRNG()
                .nextInt(3);
            radius = 5 + bird.getRNG()
                .nextFloat() * 5;
            clockwise = bird.getRNG()
                .nextBoolean();
        }

        @Override
        public void resetTask() {
            super.resetTask();
            circleTicks = 0;
        }

        @Override
        protected void tickGoal() {
            ChunkCoordinates p = bird.getPerchPos();
            if (p == null) return;
            ++circleTicks;
            double velocity = bird.getAttackTarget() != null ? speed * 1.55 : speed;
            if (circleTicks > 360 && bird.getAttackTarget() == null) {
                if (!bird.isPerchBlock(p) || circleTicks > 520) {
                    bird.setPerchPos(null);
                    bird.stopFlightIntent();
                    return;
                }
                bird.moveTo(p.posX + .5, p.posY + 1.1, p.posZ + .5, velocity);
                bird.landOnPerch();
            } else {
                double angle = Math.toRadians(3 * (clockwise ? -circleTicks : circleTicks));
                // Source integer block waypoints, but floor negative coordinates symmetrically.
                int x = MathHelper.floor_double(p.posX + radius * Math.sin(angle)),
                    z = MathHelper.floor_double(p.posZ + radius * Math.cos(angle)), y = p.posY + 1 + yLevel;
                if (bird.clearTarget(x + .5, y + .5, z + .5)) bird.moveTo(x + .5, y + .5, z + .5, velocity);
            }
        }

        public int debugCircleTicks() {
            return circleTicks;
        }
    }

    public static final class RandomFlight extends FlightGoal {

        private ChunkCoordinates target;
        private int age;

        public RandomFlight(EntitySoulVulture b) {
            super(b);
        }

        @Override
        public boolean shouldExecute() {
            if (!bird.isFlying() || bird.getPerchPos() != null || bird.shouldSwoop()) return false;
            target = findTarget();
            return target != null;
        }

        @Override
        public boolean continueExecuting() {
            return bird.isFlying() && bird.getPerchPos() == null
                && !bird.shouldSwoop()
                && target != null
                && age < 100
                && bird.getDistanceSq(target.posX + .5, target.posY + .5, target.posZ + .5) > 2.4
                && !bird.isCollidedHorizontally;
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            age = 0;
        }

        @Override
        public void resetTask() {
            super.resetTask();
            target = null;
        }

        @Override
        protected void tickGoal() {
            age++;
            if (target != null) bird.moveTo(target.posX + .5, target.posY + .5, target.posZ + .5, 1);
        }

        private ChunkCoordinates findTarget() {
            for (int i = 0; i < 8; i++) {
                double r = -9.45 - bird.getRNG()
                    .nextInt(10), a = Math.toRadians(bird.renderYawOffset) + 3.15
                        + bird.getRNG()
                            .nextFloat()
                            * (bird.getRNG()
                                .nextBoolean() ? 1 : -1);
                int x = MathHelper.floor_double(bird.posX + r * Math.sin(Math.PI + a)),
                    z = MathHelper.floor_double(bird.posZ + r * Math.cos(a)),
                    y = Math.min(253, MathHelper.floor_double(bird.posY));
                if (!bird.worldObj.blockExists(x, y, z)) continue;
                while (y > 2 && bird.worldObj.isAirBlock(x, y, z)) --y;
                y += bird.posY - y > 16 ? 4
                    : 5 + bird.getRNG()
                        .nextInt(5);
                if (bird.getDistanceSq(x + .5, y + .5, z + .5) > 6 && bird.clearTarget(x + .5, y + .5, z + .5))
                    return new ChunkCoordinates(x, y, z);
            }
            return null;
        }
    }

    public static final class Tackle extends FlightGoal {

        public Tackle(EntitySoulVulture b) {
            super(b);
        }

        @Override
        public boolean shouldExecute() {
            return bird.shouldSwoop();
        }

        @Override
        public boolean continueExecuting() {
            return bird.shouldSwoop();
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            bird.setFlying(true);
        }

        @Override
        public void resetTask() {
            super.resetTask();
            bird.setTackling(false);
        }

        @Override
        protected void tickGoal() {
            EntityLivingBase target = bird.getAttackTarget();
            if (!bird.validVictim(target)) return;
            bird.setTackling(bird.isFlying());
            bird.moveTo(target.posX, target.posY + target.getEyeHeight(), target.posZ, 2);
            bird.getLookHelper()
                .setLookPositionWithEntity(target, 30, 30);
            bird.tackle(target);
        }
    }

    private SoulVultureGoals() {}
}
