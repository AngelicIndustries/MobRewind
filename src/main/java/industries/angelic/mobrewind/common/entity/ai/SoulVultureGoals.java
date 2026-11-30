/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.entity.EntitySoulVulture;

/** The soul vulture's goals on Behavioral. */
public final class SoulVultureGoals {

    /** Its flight goals: they claim its moving and looking, and drop where they sent it when they stop. */
    public abstract static class FlightGoal extends ModernGoal<EntitySoulVulture> {

        protected FlightGoal(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public void stop() {
            moveControl().stop();
        }
    }

    /**
     * Alex's Mobs' {@code AICirclePerch}: flying with a perch, it circles 5 to 10 blocks out and 1 to 3 above it,
     * faster with a target, and after 360 of its ticks without one lands on it, staying 400 to 1599. As before, it
     * gives a perch up that stops being one or that it can't land on in time.
     */
    public static final class Circle extends FlightGoal {

        private int circleTicks, yLevel;
        private float speed, radius;
        private boolean clockwise;

        public Circle(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean canUse() {
            return mob.isFlying() && mob.getPerchPos() != null && !mob.shouldSwoop();
        }

        @Override
        public void start() {
            circleTicks = 0;
            speed = .8F + random().nextFloat() * .4F;
            yLevel = random().nextInt(3);
            radius = 5 + random().nextFloat() * 5;
            clockwise = random().nextBoolean();
        }

        @Override
        public void stop() {
            super.stop();
            circleTicks = mob.circleTicks = 0;
            mob.resetTackleCooldown();
        }

        @Override
        public void tick() {
            ChunkCoordinates p = mob.getPerchPos();
            if (p == null) return;
            mob.circleTicks = ++circleTicks;
            double velocity = mob.getAttackTarget() != null ? speed * 1.55 : speed;
            if (circleTicks > 360 && mob.getAttackTarget() == null) {
                if (!mob.isPerchBlock(p) || circleTicks > 520) {
                    mob.setPerchPos(null);
                    moveControl().stop();
                    return;
                }
                moveControl().setWantedPosition(p.posX + .5, p.posY + 1.1, p.posZ + .5, velocity);
                mob.landOnPerch();
            } else {
                double angle = Math.toRadians(3 * (clockwise ? -circleTicks : circleTicks));
                int x = MathHelper.floor_double(p.posX + radius * Math.sin(angle)),
                    z = MathHelper.floor_double(p.posZ + radius * Math.cos(angle)), y = p.posY + 1 + yLevel;
                if (mob.clearTarget(x + .5, y + .5, z + .5))
                    moveControl().setWantedPosition(x + .5, y + .5, z + .5, velocity);
            }
        }
    }

    /**
     * Alex's Mobs' {@code AIFlyRandom}: flying without a perch or prey, it flies to a spot it can see 9 to 19 blocks
     * off, 5 to 9 over the ground, or 4 once over 16; as before, it gives one up after 100 of its ticks.
     */
    public static final class RandomFlight extends FlightGoal {

        private ChunkCoordinates target;
        private int age;

        public RandomFlight(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean canUse() {
            if (!mob.isFlying() || mob.getPerchPos() != null || mob.shouldSwoop()) return false;
            target = findTarget();
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isFlying() && mob.getPerchPos() == null
                && !mob.shouldSwoop()
                && target != null
                && age < 100
                && mob.getDistanceSq(target.posX + .5, target.posY + .5, target.posZ + .5) > 2.4
                && !mob.isCollidedHorizontally;
        }

        @Override
        public void start() {
            age = 0;
        }

        @Override
        public void stop() {
            super.stop();
            target = null;
        }

        @Override
        public void tick() {
            age++;
            if (target != null)
                moveControl().setWantedPosition(target.posX + .5, target.posY + .5, target.posZ + .5, 1.0D);
        }

        private ChunkCoordinates findTarget() {
            for (int i = 0; i < 8; i++) {
                double r = -9.45 - random().nextInt(10), a = Math.toRadians(mob.renderYawOffset) + 3.15
                    + random().nextFloat() * (random().nextBoolean() ? 1 : -1);
                int x = MathHelper.floor_double(mob.posX + r * Math.sin(Math.PI + a)),
                    z = MathHelper.floor_double(mob.posZ + r * Math.cos(a)),
                    y = Math.min(253, MathHelper.floor_double(mob.posY));
                if (!mob.worldObj.blockExists(x, y, z)) continue;
                while (y > 2 && mob.worldObj.isAirBlock(x, y, z)) --y;
                y += mob.posY - y > 16 ? 4 : 5 + random().nextInt(5);
                if (mob.getDistanceSq(x + .5, y + .5, z + .5) > 6 && mob.clearTarget(x + .5, y + .5, z + .5))
                    return new ChunkCoordinates(x, y, z);
            }
            return null;
        }
    }

    /**
     * Alex's Mobs' {@code AITackleMelee}: off its cooldown, it takes off and dives at its prey's eyes at twice the
     * speed, and a hit steals health, up to five souls' worth.
     */
    public static final class Tackle extends FlightGoal {

        public Tackle(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean canUse() {
            return mob.shouldSwoop();
        }

        @Override
        public void start() {
            mob.setFlying(true);
        }

        @Override
        public void stop() {
            super.stop();
            mob.setTackling(false);
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (!mob.validVictim(target)) return;
            mob.setTackling(mob.isFlying());
            moveControl().setWantedPosition(target.posX, target.posY + target.getEyeHeight(), target.posZ, 2.0D);
            lookControl().setLookAt(target, 30, 30);
            if (mob.tackle(target)) moveControl().stop();
        }
    }

    private SoulVultureGoals() {}
}
