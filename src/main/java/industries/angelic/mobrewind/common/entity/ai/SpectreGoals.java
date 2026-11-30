/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.api.spectre.SpectreRegistry;
import industries.angelic.mobrewind.common.entity.EntitySpectre;

/** The spectre's goals on Behavioral. */
public final class SpectreGoals {

    /**
     * Not in Alex's Mobs: on a lead tied to a fence or held by a rider, it flies to within 4 blocks of the holder and
     * waits there, rather than wandering off on its long lead.
     */
    public static final class Tether extends ModernGoal<EntitySpectre> {

        public Tether(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.hasNormalTether();
        }

        @Override
        public void stop() {
            moveControl().stop();
        }

        @Override
        public void tick() {
            Entity holder = mob.getLeashedToEntity();
            if (holder != null && mob.getDistanceSqToEntity(holder) > 16)
                moveControl().setWantedPosition(holder.posX, holder.posY + holder.getEyeHeight(), holder.posZ, 1.0D);
            else {
                moveControl().stop();
                mob.dampFlight();
            }
        }
    }

    /**
     * Alex's Mobs' {@code TemptHeartGoal}: it flies to the nearest player within 64 blocks holding a soul heart who
     * doesn't hold its lead, looking at them and stopping within 2.5 blocks; after one it leaves hearts alone for 100
     * of its ticks.
     */
    public static final class Heart extends ModernGoal<EntitySpectre> {

        private EntityPlayer player;
        private int delay;

        public Heart(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean valid(EntityPlayer p) {
            return p != null && p.isEntityAlive()
                && p.worldObj == mob.worldObj
                && p != mob.getLeashedToEntity()
                && mob.getDistanceSqToEntity(p) <= 4096
                && SpectreRegistry.holdsHeart(p);
        }

        @Override
        public boolean canUse() {
            if (delay > 0) {
                delay--;
                return false;
            }
            player = null;
            double best = 4096;
            for (Object o : mob.worldObj.playerEntities) {
                EntityPlayer p = (EntityPlayer) o;
                double d = mob.getDistanceSqToEntity(p);
                if (valid(p) && d <= best) {
                    best = d;
                    player = p;
                }
            }
            return player != null;
        }

        @Override
        public boolean canContinueToUse() {
            return valid(player) && !mob.hasNormalTether();
        }

        @Override
        public void start() {
            mob.setLured(true);
            moveControl().stop();
            mob.trace("LURE_START");
        }

        @Override
        public void stop() {
            player = null;
            delay = 100;
            mob.setLured(false);
            moveControl().stop();
            mob.trace("LURE_STOP");
        }

        @Override
        public void tick() {
            if (!valid(player)) return;
            lookControl().setLookAt(player, 30, 30);
            if (mob.getDistanceSqToEntity(player) < 6.25) {
                moveControl().stop();
                mob.dampFlight();
            } else moveControl().setWantedPosition(player.posX, player.posY + player.getEyeHeight(), player.posZ, 1.0D);
        }
    }

    /**
     * Alex's Mobs' {@code FlyGoal}: it flies its compass heading 15 blocks at a time, at 70 over the void or 10 to 19
     * above the ground; over an island it circles 5 to 14 blocks out for up to 100 of its ticks, then goes on and
     * doesn't look for islands for 1200.
     */
    public static final class Fly extends ModernGoal<EntitySpectre> {

        private boolean island, clockwise;
        private int circleTime, radius = 14, islandCheck = 20;
        private Vec3 target;

        public Fly(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !mob.isLured() && !mob.hasNormalTether();
        }

        @Override
        public void start() {
            clockwise = random().nextBoolean();
            radius = 5 + random().nextInt(10);
            target = null;
        }

        @Override
        public void stop() {
            island = false;
            islandCheck = 0;
            circleTime = 0;
            target = null;
            moveControl().stop();
        }

        @Override
        public void tick() {
            if (islandCheck-- <= 0) {
                islandCheck = 20;
                if (circleTime == 0) {
                    island = mob.surfaceHeight(MathHelper.floor_double(mob.posX), MathHelper.floor_double(mob.posZ))
                        > 2;
                    if (island) mob.randomizeDirection();
                }
            }
            if (island) {
                if (++circleTime > 100) {
                    island = false;
                    islandCheck = 1200;
                    mob.trace("ISLAND_EXIT");
                }
            } else if (circleTime > 0) circleTime--;
            if (target == null) target = island ? islandTarget() : forwardTarget();
            moveControl().setWantedPosition(target.xCoord, target.yCoord, target.zCoord, 1.0D);
            if (mob.getDistanceSq(target.xCoord, target.yCoord, target.zCoord) < 5.5) target = null;
        }

        private Vec3 forwardTarget() {
            int dir = mob.getCardinalInt(),
                x = MathHelper.floor_double(mob.posX) + (dir == 4 ? -15 : dir == 5 ? 15 : 0),
                z = MathHelper.floor_double(mob.posZ) + (dir == 2 ? -15 : dir == 3 ? 15 : 0);
            int surface = mob.surfaceHeight(x, z),
                y = surface < 15 ? 70 + random().nextInt(2) : surface + 10 + random().nextInt(10);
            return Vec3.createVectorHelper(x + .5, Math.min(250, y) + .5, z + .5);
        }

        private Vec3 islandTarget() {
            int bx = MathHelper.floor_double(mob.posX), bz = MathHelper.floor_double(mob.posZ),
                surface = mob.surfaceHeight(bx, bz);
            if (surface < 3) {
                island = false;
                return forwardTarget();
            }
            float angle = 0.0174532925F * 3F * (clockwise ? -circleTime : circleTime);
            int x = (int) (bx + radius * MathHelper.sin(angle)), z = (int) (bz + radius * MathHelper.cos(angle)),
                y = Math.min(surface + 10, MathHelper.floor_double(mob.posY) + random().nextInt(3));
            return Vec3.createVectorHelper(x + .5, Math.min(250, y) + .5, z + .5);
        }
    }

    private SpectreGoals() {}
}
