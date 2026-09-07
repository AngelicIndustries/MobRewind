/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.mobrewind.api.spectre.SpectreRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntitySpectre;

public final class SpectreGoals {

    public static final class Tether extends EntityAIBase {

        private final EntitySpectre bird;

        public Tether(EntitySpectre b) {
            bird = b;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            return bird.hasNormalTether();
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void resetTask() {
            bird.stopFlight(false);
        }

        @Override
        public void updateTask() {
            Entity h = bird.getLeashedToEntity();
            if (h != null && bird.getDistanceSqToEntity(h) > 16) bird.getMoveHelper()
                .setMoveTo(h.posX, h.posY + h.getEyeHeight(), h.posZ, 1);
            else bird.stopFlight(true);
        }
    }

    public static final class Heart extends EntityAIBase {

        private final EntitySpectre bird;
        private EntityPlayer player;
        private int delay, cadence;

        public Heart(EntitySpectre b) {
            bird = b;
            setMutexBits(3);
        }

        private boolean valid(EntityPlayer p) {
            return p != null && p.isEntityAlive()
                && p.worldObj == bird.worldObj
                && p != bird.getLeashedToEntity()
                && bird.getDistanceSqToEntity(p) <= 4096
                && SpectreRegistry.holdsHeart(p);
        }

        @Override
        public boolean shouldExecute() {
            if (delay > 0) {
                delay--;
                return false;
            }
            player = null;
            double best = 4096;
            for (Object o : bird.worldObj.playerEntities) {
                EntityPlayer p = (EntityPlayer) o;
                double d = bird.getDistanceSqToEntity(p);
                if (valid(p) && d <= best) {
                    best = d;
                    player = p;
                }
            }
            return player != null;
        }

        @Override
        public boolean continueExecuting() {
            return valid(player) && !bird.hasNormalTether();
        }

        @Override
        public void startExecuting() {
            cadence = 0;
            bird.setLured(true);
            bird.stopFlight(false);
            bird.trace("LURE_START");
        }

        @Override
        public void resetTask() {
            player = null;
            delay = 100;
            bird.setLured(false);
            bird.stopFlight(false);
            bird.trace("LURE_STOP");
        }

        @Override
        public void updateTask() {
            if (cadence++ % 2 != 0 || !valid(player)) return;
            bird.getLookHelper()
                .setLookPositionWithEntity(player, 30, 30);
            if (bird.getDistanceSqToEntity(player) < 6.25) bird.stopFlight(true);
            else bird.getMoveHelper()
                .setMoveTo(player.posX, player.posY + player.getEyeHeight(), player.posZ, 1);
        }
    }

    public static final class Fly extends EntityAIBase {

        private final EntitySpectre bird;
        private boolean island, clockwise;
        private int circleTime, radius = 14, islandCheck = 20, cadence;
        private Vec3 target;

        public Fly(EntitySpectre b) {
            bird = b;
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            return !bird.isLured() && !bird.hasNormalTether();
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void startExecuting() {
            clockwise = bird.getRNG()
                .nextBoolean();
            radius = 5 + bird.getRNG()
                .nextInt(10);
            cadence = 0;
            target = null;
        }

        @Override
        public void resetTask() {
            island = false;
            islandCheck = 0;
            circleTime = 0;
            target = null;
            bird.stopFlight(false);
        }

        @Override
        public void updateTask() {
            if (cadence++ % 2 != 0) return;
            if (islandCheck-- <= 0) {
                islandCheck = 20;
                if (circleTime == 0) {
                    island = height(MathHelper.floor_double(bird.posX), MathHelper.floor_double(bird.posZ)) > 2;
                    if (island) bird.randomizeDirection();
                }
            }
            if (island) {
                if (++circleTime > 100) {
                    island = false;
                    islandCheck = 1200;
                    bird.trace("ISLAND_EXIT");
                }
            } else if (circleTime > 0) circleTime--;
            if (target == null) target = island ? islandTarget() : forwardTarget();
            bird.getMoveHelper()
                .setMoveTo(target.xCoord, target.yCoord, target.zCoord, 1);
            if (bird.getDistanceSq(target.xCoord, target.yCoord, target.zCoord) < 5.5) target = null;
        }

        private int height(int x, int z) {
            return bird.surfaceHeight(x, z);
        }

        private Vec3 forwardTarget() {
            int dir = bird.getCardinalInt(),
                x = MathHelper.floor_double(bird.posX) + (dir == 4 ? -15 : dir == 5 ? 15 : 0),
                z = MathHelper.floor_double(bird.posZ) + (dir == 2 ? -15 : dir == 3 ? 15 : 0);
            int surface = height(x, z), y = surface < 15 ? 70 + bird.getRNG()
                .nextInt(2)
                : surface + 10
                    + bird.getRNG()
                        .nextInt(10);
            return Vec3.createVectorHelper(x + .5, Math.min(250, y) + .5, z + .5);
        }

        private Vec3 islandTarget() {
            int bx = MathHelper.floor_double(bird.posX), bz = MathHelper.floor_double(bird.posZ),
                surface = height(bx, bz);
            if (surface < 3) {
                island = false;
                return forwardTarget();
            }
            float angle = 0.0174532925F * 3F * (clockwise ? -circleTime : circleTime);
            int x = (int) (bx + radius * MathHelper.sin(angle)), z = (int) (bz + radius * MathHelper.cos(angle)),
                y = Math.min(
                    surface + 10,
                    MathHelper.floor_double(bird.posY) + bird.getRNG()
                        .nextInt(3));
            return Vec3.createVectorHelper(x + .5, Math.min(250, y) + .5, z + .5);
        }
    }

    private SpectreGoals() {}
}
