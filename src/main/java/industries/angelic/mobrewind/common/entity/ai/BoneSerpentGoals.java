/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.compat.modern.goal.RandomStrollGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.entity.EntityBoneSerpent;

/**
 * The bone serpent's goals on Behavioral. It stays hidden in lava or water and only breaks the surface to leap at its
 * prey, now and then, so the leap comes as a surprise; on land it is helpless and makes for liquid at once.
 */
public final class BoneSerpentGoals {

    /**
     * Stranded on land, it crawls to the nearest liquid within 16 blocks as fast as it can, or wanders until it finds
     * some.
     */
    public static final class EscapeLand extends ModernGoal<EntityBoneSerpent> {

        private static final int RANGE = 16;
        private double[] spot, liquid;
        private int age, lastSearch = -100;

        public EscapeLand(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isStranded()) return false;
            // The search reads a few thousand blocks, so it waits a second between tries and keeps what it found.
            if (mob.ticksExisted - lastSearch >= 20) {
                lastSearch = mob.ticksExisted;
                liquid = nearestLiquid();
            }
            spot = liquid == null ? null : pastBank(liquid);
            if (spot == null) {
                Vec3 any = RandomPos.find(mob, navProfile(), 10, 7, RandomPos.Where.LAND);
                if (any != null) spot = new double[] { any.xCoord, any.yCoord, any.zCoord };
            }
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.isStranded() && age < 200;
        }

        @Override
        public void start() {
            age = 0;
            navigation().moveTo(spot[0], spot[1], spot[2], 0.6D);
        }

        @Override
        public void tick() {
            age++;
            // At the bank the path ends short of the liquid: it crawls straight in.
            if (navigation().isDone()) moveControl().setWantedPosition(spot[0], spot[1], spot[2], 0.6D);
        }

        @Override
        public void stop() {
            navigation().stop();
            moveControl().stop();
        }

        /** Two blocks past the liquid's edge from where it lies, so it ends in the liquid rather than at the bank. */
        private double[] pastBank(double[] edge) {
            double dx = edge[0] - mob.posX, dz = edge[2] - mob.posZ, d = Math.max(0.01D, Math.sqrt(dx * dx + dz * dz));
            return new double[] { edge[0] + dx / d * 2, edge[1], edge[2] + dz / d * 2 };
        }

        /** The nearest liquid with open space above it: where its surface is. */
        private double[] nearestLiquid() {
            int x0 = MathHelper.floor_double(mob.posX), y0 = MathHelper.floor_double(mob.posY),
                z0 = MathHelper.floor_double(mob.posZ);
            double[] best = null;
            double bestDistance = Double.MAX_VALUE;
            for (int dx = -RANGE; dx <= RANGE; dx++) {
                for (int dz = -RANGE; dz <= RANGE; dz++) {
                    for (int dy = -4; dy <= 1; dy++) {
                        int x = x0 + dx, y = y0 + dy, z = z0 + dz;
                        if (!mob.worldObj.getBlock(x, y, z)
                            .getMaterial()
                            .isLiquid() || mob.worldObj.getBlock(x, y + 1, z)
                                .getMaterial()
                                .blocksMovement())
                            continue;
                        double distance = dx * dx + dy * dy + dz * dz;
                        if (distance < bestDistance) {
                            bestDistance = distance;
                            best = new double[] { x + 0.5D, y, z + 0.5D };
                        }
                    }
                }
            }
            return best;
        }
    }

    /**
     * Its leap: with prey out of the liquid 1 to 10 blocks off and the way clear, it waits under the surface for one
     * to three seconds, then leaps on an arc through the prey, bites once as it passes and falls back in. It leaps at
     * most every 8 to 16 seconds. A bitten player may be caught and dragged under.
     */
    public static final class Leap extends ModernGoal<EntityBoneSerpent> {

        private EntityLivingBase target;
        private double[] launch;
        private int seenSince = -1, lurk = -1, nextLeap, age;
        private boolean bitten, leftLiquid;
        private double fromX, fromZ;

        public Leap(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            target = mob.getAttackTarget();
            if (!inRange(target)) {
                seenSince = -1;
                return false;
            }
            if (seenSince < 0) seenSince = mob.ticksExisted;
            if (lurk < 0) lurk = 20 + random().nextInt(41);
            if (mob.ticksExisted - seenSince < lurk || mob.ticksExisted < nextLeap || !mob.isSubmerged()) return false;
            double yaw = Math.toDegrees(Math.atan2(target.posZ - mob.posZ, target.posX - mob.posX)) - 90;
            if (Math.abs(MathHelper.wrapAngleTo180_double(yaw - mob.rotationYaw)) > 45) return false;
            launch = aim(target.posX, target.posY + target.height * 0.5D, target.posZ);
            return launch != null;
        }

        private boolean inRange(EntityLivingBase target) {
            if (target == null || !target.isEntityAlive() || !mob.isInLiquid() || EntityBoneSerpent.inLiquid(target))
                return false;
            double dx = target.posX - mob.posX, dz = target.posZ - mob.posZ, dy = target.posY - mob.posY;
            double horizontal = dx * dx + dz * dz;
            // From right below a bank too: its lurking ends there when prey stands at the edge.
            return horizontal >= 1 && horizontal <= 10 * 10 && dy >= -2 && dy <= 6;
        }

        @Override
        public boolean canContinueToUse() {
            return age < 60 && !(leftLiquid && mob.isInLiquid()) && !mob.isStranded();
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            age = 0;
            bitten = leftLiquid = false;
            float yaw = (float) Math.toDegrees(Math.atan2(target.posZ - mob.posZ, target.posX - mob.posX)) - 90;
            fromX = mob.posX;
            fromZ = mob.posZ;
            navigation().stop();
            moveControl().launch(launch[0], launch[1], launch[2], yaw);
            mob.leapt();
        }

        @Override
        public void tick() {
            age++;
            if (!mob.isInLiquid()) leftLiquid = true;
            // Leaping from beside the shore, the bank stops it going forward until it is clear of it: it keeps
            // its forward speed while it climbs, so it comes out over the bank rather than straight up.
            if (mob.motionY > 0 && mob.isCollidedHorizontally) moveControl().launch(launch[0], mob.motionY, launch[2]);
            if (!bitten && target != null && target.isEntityAlive() && inReach(target)) {
                bitten = true;
                mob.attackEntityAsMob(target);
                // Not in the original: it recoils from the strike toward where it leapt from, so it falls back
                // into the liquid, with its catch if it has one, rather than onto the bank.
                double dx = fromX - mob.posX, dz = fromZ - mob.posZ, d = Math.sqrt(dx * dx + dz * dz);
                if (d > 0.01D) {
                    double back = MathHelper.clamp_double(d / 6, 0.1D, 0.6D);
                    moveControl().launch(dx / d * back, Math.min(mob.motionY, 0.2D), dz / d * back);
                    launch[0] = dx / d * back;
                    launch[2] = dz / d * back;
                }
            }
        }

        /** Its jaws reach a little past its body. */
        private boolean inReach(EntityLivingBase target) {
            return mob.boundingBox.expand(0.75D, 0.75D, 0.75D)
                .intersectsWith(target.boundingBox);
        }

        @Override
        public void stop() {
            seenSince = -1;
            lurk = 20 + random().nextInt(41);
            nextLeap = mob.ticksExisted + 160 + random().nextInt(161);
            target = null;
            mob.landed();
        }

        /**
         * A launch that carries its middle through the point on the way down, under 1.7.10's drag and gravity, with
         * nothing solid along the arc, as {motionX, motionY, motionZ}; null if no leap it can make does.
         */
        private double[] aim(double x, double y, double z) {
            double dx = x - mob.posX, dz = z - mob.posZ, distance = Math.sqrt(dx * dx + dz * dz);
            for (double up = 0.9D + random().nextDouble() * 0.2D; up <= 1.6D; up += 0.1D) {
                double speed = speedFor(up, y, distance);
                if (Double.isNaN(speed)) continue;
                if (speed > 0.9D) break;
                double[] launch = { dx / distance * speed, up, dz / distance * speed };
                if (clearArc(launch, y)) return launch;
            }
            return null;
        }

        /** The horizontal speed that brings it to the point on the way down, or NaN if it doesn't rise above it. */
        private double speedFor(double up, double y, double distance) {
            double height = mob.posY + mob.height * 0.5D, vertical = up, carry = 1, reach = 0, apex = height;
            for (int tick = 0; tick < 60; tick++) {
                boolean liquid = liquidAt(mob.posX, height, mob.posZ);
                height += vertical;
                reach += carry;
                apex = Math.max(apex, height);
                vertical = liquid ? vertical * 0.9D : (vertical - 0.08D) * 0.98D;
                carry *= liquid ? 0.9D : 0.91D;
                if (vertical < 0 && height <= y) return apex < y + 0.3D ? Double.NaN : distance / reach;
            }
            return Double.NaN;
        }

        /** Nothing solid at its middle or its top along the arc until it comes down to the point. */
        private boolean clearArc(double[] launch, double y) {
            double px = mob.posX, py = mob.posY + mob.height * 0.5D, pz = mob.posZ;
            double mx = launch[0], my = launch[1], mz = launch[2];
            for (int tick = 0; tick < 60; tick++) {
                boolean liquid = liquidAt(px, py, pz);
                px += mx;
                py += my;
                pz += mz;
                if (solidAt(px, py, pz) || solidAt(px, py + mob.height * 0.5D, pz)) return false;
                my = liquid ? my * 0.9D : (my - 0.08D) * 0.98D;
                mx *= liquid ? 0.9D : 0.91D;
                mz *= liquid ? 0.9D : 0.91D;
                if (my < 0 && py <= y) return true;
            }
            return true;
        }

        private boolean liquidAt(double x, double y, double z) {
            return mob.worldObj
                .getBlock(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z))
                .getMaterial()
                .isLiquid();
        }

        private boolean solidAt(double x, double y, double z) {
            return mob.worldObj
                .getBlock(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z))
                .getMaterial()
                .blocksMovement();
        }
    }

    /** After a leap, and while it holds someone, it dives and swims off under the surface, away from its prey. */
    public static final class Dive extends ModernGoal<EntityBoneSerpent> {

        public Dive(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return mob.isInLiquid() && (mob.isDiving() || mob.isDraggingVictim());
        }

        @Override
        public void start() {
            go();
        }

        @Override
        public void tick() {
            if (navigation().isDone()) go();
        }

        private void go() {
            EntityLivingBase from = mob.getAttackTarget();
            Vec3 spot = from != null
                ? RandomPos.away(mob, navProfile(), 10, 6, RandomPos.Where.ANY, from.posX, from.posZ)
                : RandomPos.find(mob, navProfile(), 10, 6, RandomPos.Where.ANY);
            if (spot != null) navigation().moveTo(spot.xCoord, spot.yCoord, spot.zCoord, 1.3D);
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }

    /**
     * With prey, it swims toward it under the surface, as near as the liquid lets it, and faces it once there. Prey
     * in the liquid with it gets bitten when close.
     */
    public static final class Lurk extends ModernGoal<EntityBoneSerpent> {

        private int repath, biteCooldown;

        public Lurk(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            EntityLivingBase target = mob.getAttackTarget();
            return target != null && target.isEntityAlive() && mob.isInLiquid();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            if (biteCooldown > 0) biteCooldown -= 2;
            if (--repath <= 0) {
                repath = adjustedTickDelay(10);
                // A partial path: for prey on the shore it ends at the nearest liquid deep enough to hide it.
                navigation().moveTo(target, 1.0D);
            }
            if (navigation().isDone()) moveControl().strafe(0, 0, target);
            if (biteCooldown <= 0 && EntityBoneSerpent.inLiquid(target) && mob.getDistanceToEntity(target) < 2.5F) {
                biteCooldown = 20;
                mob.attackEntityAsMob(target);
            }
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }

    /** With nothing to hunt, it swims about now and then, its whole body under the surface. */
    public static final class Wander extends RandomStrollGoal<EntityBoneSerpent> {

        public Wander(String path, NavProfile nav) {
            super(path, nav, 0.6D, 60, false);
        }

        @Override
        public boolean canUse() {
            return mob.isInLiquid() && mob.getAttackTarget() == null && super.canUse();
        }

        @Override
        protected Vec3 getPosition() {
            return RandomPos.find(mob, navProfile(), 12, 6, RandomPos.Where.ANY);
        }
    }

    private BoneSerpentGoals() {}
}
