/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;

import industries.angelic.behavioral.compat.alexsmobs.goal.AnimalAIWanderRanged;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.api.tiger.TigerRegistry;
import industries.angelic.mobrewind.common.entity.EntityTiger;

/** The tiger's own goals on Behavioral. */
public final class TigerGoals {

    /**
     * Alex's Mobs' {@code AIMelee}: it stalks its prey from beyond 20 blocks, runs at it from within 20, scaring it,
     * leaps at it from within 12 every 70 checks and paws at it within 4 plus its width; a landed leap pins the prey
     * down. Alex's Mobs snaps its body toward the prey as it leaps; it turns to it.
     */
    public static final class Melee extends ModernGoal<EntityTiger> {

        public Melee(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !mob.isForaging() && !mob.isChild() && mob.validVictim(mob.getAttackTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            mob.wake();
        }

        @Override
        public void tick() {
            if (mob.isResolvingHold()) return;
            EntityLivingBase v = mob.getAttackTarget();
            if (!mob.validVictim(v) || mob.isChild()) {
                mob.setAttackTarget(null);
                return;
            }
            double d = mob.getDistanceToEntity(v);
            if (d > 86) {
                mob.setAttackTarget(null);
                return;
            }
            mob.coolJump();
            if (mob.isHolding()) {
                mob.setRunning(false);
                mob.setStealth(false);
                navigation().stop();
                return;
            }
            mob.setStealth(d > 20);
            mob.setRunning(d <= 20);
            if (d <= 20) mob.scare(v);
            if (mob.getAnimation() == EntityTiger.NO_ANIMATION && d < 12 && mob.onGround && mob.jumpCooldown() == 0)
                mob.beginLeap(v);
            if (mob.getAnimation() == EntityTiger.NO_ANIMATION && (mob.jumpCooldown() > 0 || mob.isInWater())
                && d < 4 + v.width) mob.beginPaw(v);
            if (mob.getAnimation() == EntityTiger.ANIMATION_LEAP) {
                navigation().stop();
                moveControl().face((float) Math.toDegrees(Math.atan2(v.posZ - mob.posZ, v.posX - mob.posX)) - 90, 0);
            } else navigation().moveTo(v, mob.isStealth() ? .75 : 1);
        }

        @Override
        public void stop() {
            mob.stopHunt();
            navigation().stop();
        }
    }

    /**
     * Alex's Mobs' {@code AttackPlayerGoal} (players within 4 blocks, one check in 50, that it has a path to) and its
     * {@code NearestAttackableTargetGoal} for what the tiger registry calls prey (within 86, one check in 110); not
     * for cubs, nor while it holds prey, is in love or forages.
     */
    public static final class Prey extends ModernGoal<EntityTiger> {

        private final boolean players;
        private EntityLivingBase candidate;

        public Prey(String path, NavProfile nav, boolean players) {
            super(path, nav);
            this.players = players;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (mob.isChild() || mob.isResolvingHold()
                || mob.isInLove()
                || mob.isForaging()
                || mob.getAttackTarget() != null
                || random().nextInt(players ? 50 : 110) != 0) return false;
            double radius = players ? 4 : 86, nearest = radius * radius;
            candidate = null;
            Class<? extends EntityLivingBase> kind = players ? EntityPlayer.class : EntityLivingBase.class;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(kind, mob.boundingBox.expand(radius, 4, radius))) {
                EntityLivingBase v = (EntityLivingBase) o;
                double d = mob.getDistanceSqToEntity(v);
                if (d < nearest && mob.validVictim(v)
                    && (players || TigerRegistry.prey(v))
                    && (!players || navigation().createPath(v) != null)) {
                    candidate = v;
                    nearest = d;
                }
            }
            return candidate != null;
        }

        @Override
        public void start() {
            mob.setAttackTarget(candidate);
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }
    }

    /**
     * Alex's Mobs' {@code CreatureAITargetItems} for meat: it goes for meat lying within 9 blocks and eats it,
     * foraging meanwhile.
     */
    public static final class Food extends ModernGoal<EntityTiger> {

        private EntityItem food;

        public Food(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.canForage() || random().nextInt(10) != 0) return false;
            food = null;
            double nearest = Double.MAX_VALUE;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityItem.class, mob.boundingBox.expand(9, 9, 9))) {
                EntityItem e = (EntityItem) o;
                double d = mob.getDistanceSqToEntity(e);
                if (e.ticksExisted > 10 && e.isEntityAlive() && d < nearest && TigerRegistry.meat(e.getEntityItem())) {
                    food = e;
                    nearest = d;
                }
            }
            return food != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.canForage() && food != null
                && food.isEntityAlive()
                && TigerRegistry.meat(food.getEntityItem())
                && (!navigation().isDone() || mob.getDistanceSqToEntity(food) < 3);
        }

        @Override
        public void start() {
            mob.setForaging(true);
            navigation().moveTo(food.posX, food.posY, food.posZ, 1);
        }

        @Override
        public void tick() {
            if (food == null) return;
            lookControl().setLookAt(food, 30, 30);
            if (mob.getDistanceSqToEntity(food) < 3 && mob.canEntityBeSeen(food)) {
                mob.acceptDroppedFood(food);
                food = null;
            } else if (navigation().isDone()) navigation().moveTo(food.posX, food.posY, food.posZ, 1);
        }

        @Override
        public void stop() {
            food = null;
            mob.setForaging(false);
            navigation().stop();
        }
    }

    /**
     * Alex's Mobs' {@code BreedGoal}, with the tiger's own breeding: two tigers ready to breed within 8 blocks go to
     * each other and breed after three seconds together.
     */
    public static final class Breed extends ModernGoal<EntityTiger> {

        private EntityTiger mate;
        private int ticks;

        public Breed(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.readyToBreed()) return false;
            mate = null;
            double nearest = 64;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityTiger.class, mob.boundingBox.expand(8, 8, 8))) {
                EntityTiger a = (EntityTiger) o;
                double d = mob.getDistanceSqToEntity(a);
                if (a != mob && a.readyToBreed() && d < nearest) {
                    mate = a;
                    nearest = d;
                }
            }
            return mate != null;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 80 && mate != null && mob.readyToBreed() && mate.readyToBreed();
        }

        @Override
        public void start() {
            ticks = 0;
            mob.wake();
            mate.wake();
        }

        @Override
        public void tick() {
            ticks += 2;
            lookControl().setLookAt(mate, 10, 30);
            if (mob.getDistanceSqToEntity(mate) < 4) navigation().stop();
            else navigation().moveTo(mate, 1);
            if (ticks >= 60 && mob.getDistanceSqToEntity(mate) < 9 && mob.breedWith(mate)) ticks = 80;
        }

        @Override
        public void stop() {
            mate = null;
            navigation().stop();
        }
    }

    /** Alex's Mobs' {@code AnimalAIWanderRanged(60, 1.0, 14, 7)}, while it is free to move and not hunting. */
    public static final class Wander extends AnimalAIWanderRanged<EntityTiger> {

        public Wander(String path, NavProfile nav) {
            super(path, nav, 60, 1.0D, 14, 7);
        }

        @Override
        public boolean canUse() {
            return free() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return free() && super.canContinueToUse();
        }

        private boolean free() {
            return mob.shouldMove() && mob.canForage() && mob.getAttackTarget() == null;
        }
    }

    private TigerGoals() {}
}
