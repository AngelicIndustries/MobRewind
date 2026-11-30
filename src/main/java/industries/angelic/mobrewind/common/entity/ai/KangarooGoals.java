/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.entity.EntityKangaroo;

/** The kangaroo's own goals on Behavioral. */
public final class KangarooGoals {

    /**
     * Alex's Mobs' {@code KangarooAIMelee}: boxes and kicks its target; one that hurt it is led into water within 7
     * blocks, where the kangaroo stands and holds it under, for up to 1400 of its ticks in the water.
     */
    public static final class Melee extends ModernGoal<EntityKangaroo> {

        private int waterCheck, waterTime;
        private int waterX, waterY, waterZ;
        private boolean water;

        public Melee(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.canDefend() && mob.getAttackTarget() != null
                && mob.getAttackTarget()
                    .isEntityAlive();
        }

        @Override
        public void start() {
            waterCheck = waterTime = 0;
            water = false;
            mob.wake();
        }

        @Override
        public void stop() {
            water = false;
            mob.setVisualFlag(0);
            navigation().stop();
        }

        private boolean waterAt(int x, int y, int z) {
            return mob.worldObj.blockExists(x, y, z) && mob.worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water;
        }

        private void findWater() {
            water = false;
            for (int i = 0; i < 15; i++) {
                int x = MathHelper.floor_double(mob.posX) + random().nextInt(15) - 7,
                    z = MathHelper.floor_double(mob.posZ) + random().nextInt(15) - 7,
                    y = MathHelper.floor_double(mob.posY) + 3;
                if (!mob.worldObj.blockExists(x, y, z)) continue;
                while (y > 1 && mob.worldObj.isAirBlock(x, y, z)) y--;
                if (waterAt(x, y, z)) {
                    water = true;
                    waterX = x;
                    waterY = y;
                    waterZ = z;
                }
            }
        }

        @Override
        public void tick() {
            EntityLivingBase v = mob.getAttackTarget();
            if (v == null) return;
            lookControl().setLookAt(v, 30, 30);
            boolean retreat = v == mob.getAITarget() && waterTime < 1400;
            if (retreat) {
                mob.drownRetaliator(v);
                if ((!water || !waterAt(waterX, waterY, waterZ)) && --waterCheck <= 0) {
                    findWater();
                    waterCheck = 20;
                }
                if (water) {
                    if (mob.isInWater()) waterTime++;
                    double d = mob.getDistanceSq(waterX + .5, waterY, waterZ + .5);
                    if (d > 1)
                        navigation().moveTo(waterX + .5, waterY, waterZ + .5, MathHelper.clamp_double(d * .5, 1, 2.3));
                    else navigation().stop();
                    if (d < 3 && mob.isInWater()) {
                        mob.standFor(100);
                        mob.setVisualFlag(1);
                    } else mob.setVisualFlag(0);
                }
            }
            if (!retreat || !water) {
                mob.setVisualFlag(0);
                if (mob.canReach(v)) {
                    // Squares up to it rather than walking into it.
                    navigation().stop();
                    moveControl().strafe(0.0F, 0.0F, v);
                } else navigation().moveTo(v, 1.2D);
            }
            if (mob.getAnimation() == IAnimatedEntity.NO_ANIMATION && mob.canReach(v)) mob.attackEntityAsMob(v);
        }
    }

    /** Alex's Mobs' {@code BreedGoal}, with its own checks: the two meet and, after three seconds close by, breed. */
    public static final class Breed extends ModernGoal<EntityKangaroo> {

        private EntityKangaroo mate;
        private int time;

        public Breed(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.readyToBreed()) return false;
            mate = null;
            double best = 64;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityKangaroo.class, mob.boundingBox.expand(8, 8, 8))) {
                EntityKangaroo other = (EntityKangaroo) o;
                if (other != mob && other.readyToBreed() && mob.getDistanceSqToEntity(other) < best) {
                    mate = other;
                    best = mob.getDistanceSqToEntity(other);
                }
            }
            return mate != null;
        }

        @Override
        public boolean canContinueToUse() {
            return time < 60 && mate != null && mob.readyToBreed() && mate.readyToBreed();
        }

        @Override
        public void start() {
            time = 0;
            mob.wake();
        }

        @Override
        public void tick() {
            if (mate == null) return;
            lookControl().setLookAt(mate, 10, 30);
            navigation().moveTo(mate, 1.0D);
            if (++time >= adjustedTickDelay(60) && mob.getDistanceSqToEntity(mate) < 9) mob.breedWith(mate);
        }

        @Override
        public void stop() {
            mate = null;
            time = 0;
            navigation().stop();
        }
    }

    /**
     * Alex's Mobs' {@code TameableAIFollowOwner}, for its follow command: from 5 blocks off it goes to its owner, and
     * from beyond 12 it teleports there if it can.
     */
    public static final class Follow extends ModernGoal<EntityKangaroo> {

        private EntityLivingBase owner;
        private int delay;

        public Follow(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean ready() {
            return !mob.isNoAI() && !mob.isInLove()
                && !mob.forcedSit()
                && mob.getCommand() == 1
                && mob.ridingEntity == null
                && mob.getAttackTarget() == null;
        }

        @Override
        public boolean canUse() {
            owner = mob.getOwner();
            return ready() && owner != null && owner.isEntityAlive() && mob.getDistanceSqToEntity(owner) >= 25;
        }

        @Override
        public boolean canContinueToUse() {
            return ready() && owner != null
                && owner.isEntityAlive()
                && owner.worldObj == mob.worldObj
                && mob.getDistanceSqToEntity(owner) > 4;
        }

        @Override
        public void start() {
            mob.wake();
            delay = 0;
        }

        @Override
        public void stop() {
            owner = null;
            navigation().stop();
        }

        @Override
        public void tick() {
            if (owner == null) return;
            lookControl().setLookAt(owner, 10, 30);
            if (--delay <= 0) {
                delay = adjustedTickDelay(10);
                if (mob.getDistanceSqToEntity(owner) >= 144 && mob.teleportToOwner(owner)) navigation().stop();
            }
            navigation().moveTo(owner, 1.2D);
        }
    }

    /** Alex's Mobs' {@code AnimalAIRideParent}: a joey goes to the nearest adult that can carry it and climbs in. */
    public static final class RideParent extends ModernGoal<EntityKangaroo> {

        private EntityKangaroo parent;

        public RideParent(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.canIdle() || !mob.isChild() || mob.ridingEntity != null) return false;
            parent = null;
            double best = 256;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityKangaroo.class, mob.boundingBox.expand(8, 4, 8))) {
                EntityKangaroo candidate = (EntityKangaroo) o;
                double d = mob.getDistanceSqToEntity(candidate);
                if (candidate.canCarryBaby(mob) && d < best) {
                    best = d;
                    parent = candidate;
                }
            }
            return parent != null;
        }

        @Override
        public boolean canContinueToUse() {
            return parent != null && parent.canCarryBaby(mob) && mob.getDistanceSqToEntity(parent) <= 256;
        }

        @Override
        public void start() {
            mob.wake();
        }

        @Override
        public void tick() {
            if (parent == null) return;
            if (mob.getDistanceSqToEntity(parent) < 4) mob.enterPouch(parent);
            else navigation().moveTo(parent, 1.25D);
        }

        @Override
        public void stop() {
            parent = null;
            navigation().stop();
        }
    }

    private KangarooGoals() {}
}
