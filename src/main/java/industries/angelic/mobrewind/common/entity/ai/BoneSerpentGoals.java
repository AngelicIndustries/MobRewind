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
import industries.angelic.behavioral.compat.modern.goal.TargetGoals;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.common.entity.EntityBoneSerpent;
import industries.angelic.mobrewind.common.entity.EntityStraddleboard;

/**
 * The bone serpent's goals on Behavioral. It stays hidden in lava or water and only breaks the surface to leap at its
 * prey, now and then, so the leap comes as a surprise; on land it is helpless and makes for liquid at once.
 */
public final class BoneSerpentGoals {

    /**
     * Out of liquid, it crawls to the nearest liquid within 16 blocks as fast as it can, or wanders until it finds
     * some. When the path doesn't bring it nearer, or there is none, it crawls straight there; after five seconds
     * without moving it is pushed.
     */
    public static final class EscapeLand extends ModernGoal<EntityBoneSerpent> {

        private static final int RANGE = 16;
        private double[] spot, liquid;
        private int age, lastSearch = -100, stalled;
        private double nearest;
        private boolean direct, pushed;

        public EscapeLand(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.isInLiquid()) return false;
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
            return !mob.isInLiquid() && age < 200;
        }

        @Override
        public void start() {
            age = stalled = 0;
            nearest = Double.MAX_VALUE;
            pushed = false;
            direct = !navigation().moveTo(spot[0], spot[1], spot[2], 0.6D);
        }

        @Override
        public void tick() {
            age++;
            double dx = spot[0] - mob.posX, dz = spot[2] - mob.posZ, distance = dx * dx + dz * dz;
            if (distance < nearest - 0.01D) {
                nearest = distance;
                stalled = 0;
            } else stalled++;
            // At the bank the path ends short of the liquid, and a search may find no way or one it can't follow:
            // it crawls straight in.
            if (!direct && (navigation().isDone() || stalled > 10)) {
                direct = true;
                navigation().stop();
            }
            if (mob.isStuckOnLand()) pushed = true;
            if (pushed && distance > 0.01D) {
                double d = Math.sqrt(distance);
                moveControl().launch(dx / d * 0.15D, mob.motionY, dz / d * 0.15D);
            } else if (direct) {
                // Aimed again from where it lies, past the middle of the liquid and level with it: a walker counts
                // as there within about a block of a wanted position, drop included, and would stop on the bank.
                double[] to = liquid != null ? pastBank(liquid) : spot;
                moveControl().setWantedPosition(to[0], mob.posY, to[2], 0.6D);
            }
        }

        @Override
        public void stop() {
            navigation().stop();
            moveControl().stop();
        }

        /**
         * A block past the middle of the liquid surface within 3 blocks of its edge, away from where it lies, so it
         * ends in the liquid. Not from the edge block itself: lying on the bank with its middle over that block, the
         * way past it can point back onto the bank.
         */
        private double[] pastBank(double[] edge) {
            int ex = MathHelper.floor_double(edge[0]), y = (int) edge[1], ez = MathHelper.floor_double(edge[2]);
            double sumX = 0, sumZ = 0;
            int count = 0;
            for (int x = ex - 3; x <= ex + 3; x++) {
                for (int z = ez - 3; z <= ez + 3; z++) {
                    if (!surface(x, y, z)) continue;
                    sumX += x + 0.5D;
                    sumZ += z + 0.5D;
                    count++;
                }
            }
            if (count == 0) return edge;
            double middleX = sumX / count, middleZ = sumZ / count;
            double dx = middleX - mob.posX, dz = middleZ - mob.posZ, d = Math.max(0.01D, Math.sqrt(dx * dx + dz * dz));
            return new double[] { middleX + dx / d, y, middleZ + dz / d };
        }

        /** Liquid with open space above it. */
        private boolean surface(int x, int y, int z) {
            return mob.worldObj.getBlock(x, y, z)
                .getMaterial()
                .isLiquid()
                && !mob.worldObj.getBlock(x, y + 1, z)
                    .getMaterial()
                    .blocksMovement();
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
                        if (!surface(x, y, z)) continue;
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
                if (clearArc(mob, launch, y)) return launch;
            }
            return null;
        }

        /** The horizontal speed that brings it to the point on the way down, or NaN if it doesn't rise above it. */
        private double speedFor(double up, double y, double distance) {
            double height = mob.posY + mob.height * 0.5D, vertical = up, carry = 1, reach = 0, apex = height;
            for (int tick = 0; tick < 60; tick++) {
                boolean liquid = liquidAt(mob, mob.posX, height, mob.posZ);
                height += vertical;
                reach += carry;
                apex = Math.max(apex, height);
                vertical = liquid ? vertical * 0.9D : (vertical - 0.08D) * 0.98D;
                carry *= liquid ? 0.9D : 0.91D;
                if (vertical < 0 && height <= y) return apex < y + 0.3D ? Double.NaN : distance / reach;
            }
            return Double.NaN;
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

    /**
     * Alex's Mobs' escort of a friend: with no prey and a ridden serpent-friend straddleboard within 100 blocks, it
     * swims after the board under the surface, holds still within 5 blocks of it, and breaks the surface beside it
     * every 5 to 20 seconds.
     */
    public static final class Escort extends ModernGoal<EntityBoneSerpent> {

        private EntityStraddleboard board;
        private int repath, nextBreach, breachAge;
        private boolean breaching, leftLiquid;

        public Escort(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.isInLiquid() || mob.getAttackTarget() != null) return false;
            board = mob.getFriendlyBoard();
            return board != null;
        }

        @Override
        public boolean canContinueToUse() {
            return breaching || canUse();
        }

        @Override
        public boolean isInterruptable() {
            return !breaching;
        }

        @Override
        public void start() {
            repath = 0;
            nextBreach = mob.ticksExisted + 100 + random().nextInt(300);
        }

        @Override
        public void tick() {
            if (breaching) {
                breachAge++;
                if (!mob.isInLiquid()) leftLiquid = true;
                if (leftLiquid && mob.isInLiquid() || mob.isStranded() || breachAge > 60) endBreach();
                return;
            }
            double dx = board.posX - mob.posX, dz = board.posZ - mob.posZ;
            if (dx * dx + dz * dz < 5 * 5) navigation().stop();
            else if (--repath <= 0 || navigation().isDone()) {
                repath = adjustedTickDelay(20);
                // A partial path: the board floats on the surface, it keeps under it.
                navigation().moveTo(board, 0.8D);
            }
            if (mob.ticksExisted >= nextBreach && mob.isSubmerged()) breach();
        }

        /** A breach just under the surface, along its swim, if nothing is in the way. */
        private void breach() {
            nextBreach = mob.ticksExisted + 100 + random().nextInt(300);
            if (!liquidAt(mob, mob.posX, mob.boundingBox.maxY + 0.1D, mob.posZ)
                || liquidAt(mob, mob.posX, mob.boundingBox.maxY + 2.1D, mob.posZ)) return;
            double horizontal = Math.sqrt(mob.motionX * mob.motionX + mob.motionZ * mob.motionZ), dirX, dirZ;
            if (horizontal > 1.0E-5D) {
                dirX = mob.motionX / horizontal;
                dirZ = mob.motionZ / horizontal;
            } else {
                double yaw = Math.toRadians(mob.rotationYaw);
                dirX = -Math.sin(yaw);
                dirZ = Math.cos(yaw);
            }
            double[] launch = { dirX * 0.55D, 0.8D + random().nextDouble() * 0.35D, dirZ * 0.55D };
            if (!clearArc(mob, launch, mob.posY + mob.height * 0.5D)) return;
            navigation().stop();
            moveControl().launch(launch[0], launch[1], launch[2]);
            mob.breached();
            breaching = true;
            leftLiquid = false;
            breachAge = 0;
        }

        private void endBreach() {
            breaching = false;
            mob.fellBack();
        }

        @Override
        public void stop() {
            if (breaching) endBreach();
            board = null;
            navigation().stop();
        }
    }

    /** Vanilla's hurt-by target, except that a serpent friend who hits it is forgiven. */
    public static final class HurtBy extends TargetGoals.HurtBy<EntityBoneSerpent> {

        public HurtBy(String path, NavProfile nav) {
            super(path, nav, true);
        }

        @Override
        public boolean canUse() {
            return super.canUse() && !EntityBoneSerpent.isSerpentFriend(mob.getAITarget());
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

    /** Nothing solid at its middle or its top along a leap's arc until it comes down to {@code y}. */
    private static boolean clearArc(EntityBoneSerpent mob, double[] launch, double y) {
        double px = mob.posX, py = mob.posY + mob.height * 0.5D, pz = mob.posZ;
        double mx = launch[0], my = launch[1], mz = launch[2];
        for (int tick = 0; tick < 60; tick++) {
            boolean liquid = liquidAt(mob, px, py, pz);
            px += mx;
            py += my;
            pz += mz;
            if (solidAt(mob, px, py, pz) || solidAt(mob, px, py + mob.height * 0.5D, pz)) return false;
            my = liquid ? my * 0.9D : (my - 0.08D) * 0.98D;
            mx *= liquid ? 0.9D : 0.91D;
            mz *= liquid ? 0.9D : 0.91D;
            if (my < 0 && py <= y) return true;
        }
        return true;
    }

    private static boolean liquidAt(EntityBoneSerpent mob, double x, double y, double z) {
        return mob.worldObj.getBlock(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z))
            .getMaterial()
            .isLiquid();
    }

    private static boolean solidAt(EntityBoneSerpent mob, double x, double y, double z) {
        return mob.worldObj.getBlock(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z))
            .getMaterial()
            .blocksMovement();
    }

    private BoneSerpentGoals() {}
}
