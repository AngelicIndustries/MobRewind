/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.api.crow.CrowRegistry;
import industries.angelic.mobrewind.common.entity.EntityCrow;
import industries.angelic.mobrewind.config.MobConfig;

/** The crow's own goals on Behavioral. */
public final class CrowGoals {

    /** Its moving goals: on foot by path, in the air straight there, as its navigators do. */
    public abstract static class Move extends ModernGoal<EntityCrow> {

        protected Move(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        protected boolean available() {
            return mob.free() && !mob.isSitting() && !mob.isInLove();
        }

        protected boolean peaceful() {
            return available() && !mob.validVictim(mob.getAttackTarget());
        }

        @Override
        public void start() {
            halt();
        }

        @Override
        public void stop() {
            halt();
        }

        @Override
        public final void tick() {
            tickGoal();
        }

        protected abstract void tickGoal();

        /** Goes there: by path on foot, straight there in the air. */
        protected void go(double x, double y, double z, double speed) {
            mob.noteIntent();
            navigation().moveTo(x, y, z, speed);
        }

        protected void halt() {
            navigation().stop();
            moveControl().stop();
            mob.stopMoving();
        }

        protected boolean noPath() {
            return navigation().isDone() && !moveControl().hasWanted();
        }

        protected void fly(Vec3 pos, double speed) {
            if (pos != null) {
                mob.setFlying(true);
                go(pos.xCoord, pos.yCoord, pos.zCoord, speed);
            }
        }
    }

    /** Sitting, or on a shoulder or riding, it stays put and lands. */
    public static final class Sit extends ModernGoal<EntityCrow> {

        public Sit(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return mob.isSitting() || !mob.free();
        }

        @Override
        public void tick() {
            navigation().stop();
            moveControl().stop();
            mob.stopMoving();
            mob.setFlying(false);
        }
    }

    public static final class Melee extends Move {

        private int circle, max, y;
        private double radius;
        private boolean clockwise;

        public Melee(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean canUse() {
            return available() && !mob.isChild() && mob.getCommand() != 3 && mob.validVictim(mob.getAttackTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            super.start();
            restart();
        }

        private void restart() {
            circle = 0;
            max = 20 + mob.getRNG()
                .nextInt(100);
            y = mob.getRNG()
                .nextInt(2);
            radius = 1 + mob.getRNG()
                .nextFloat() * 3;
            clockwise = mob.getRNG()
                .nextBoolean();
        }

        @Override
        protected void tickGoal() {
            EntityLivingBase target = mob.getAttackTarget();
            if (!mob.validVictim(target)) return;
            if (circle > max) {
                mob.setFlying(true);
                go(target.posX, target.posY + target.getEyeHeight() * .5, target.posZ, 1.3);
                if (mob.getDistanceSqToEntity(target) < 4) {
                    mob.peckVictim(target);
                    restart();
                }
            } else fly(
                orbit(
                    target.posX,
                    target.posY + y + target.getEyeHeight() + .2,
                    target.posZ,
                    radius,
                    circle,
                    clockwise),
                1);
            if (mob.isFlying()) circle++;
        }
    }

    public static final class Follow extends Move {

        private EntityPlayer owner;
        private int circle, max, repath;
        private double radius;
        private boolean clockwise;

        public Follow(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean canUse() {
            EntityLivingBase p = mob.getOwner();
            owner = p instanceof EntityPlayer ? (EntityPlayer) p : null;
            return peaceful() && mob.getCommand() == 1
                && owner != null
                && owner.isEntityAlive()
                && mob.getDistanceSqToEntity(owner) >= 16;
        }

        @Override
        public boolean canContinueToUse() {
            return peaceful() && mob.getCommand() == 1
                && owner != null
                && owner.isEntityAlive()
                && owner.worldObj == mob.worldObj;
        }

        @Override
        public void start() {
            super.start();
            circle = repath = 0;
            max = 20 + mob.getRNG()
                .nextInt(100);
            radius = 1 + mob.getRNG()
                .nextInt(3);
            clockwise = mob.getRNG()
                .nextBoolean();
        }

        @Override
        protected void tickGoal() {
            if (owner == null || mob.getLeashed()) return;
            if (mob.isChild()) {
                if (repath++ % 10 == 0) go(owner.posX, owner.posY, owner.posZ, 1);
                return;
            }
            if (repath++ % 10 == 0 && mob.getDistanceSqToEntity(owner) >= 144) teleportNearOwner();
            if (circle > max) {
                fly(Vec3.createVectorHelper(owner.posX, owner.posY + owner.getEyeHeight() + .2, owner.posZ), .7);
                if (mob.getDistanceSqToEntity(owner) < 4 && mob.attachShoulder(owner)) return;
            } else fly(
                orbit(owner.posX, owner.posY + owner.getEyeHeight() + .2, owner.posZ, radius, circle, clockwise),
                .7);
            if (mob.isFlying()) circle++;
        }

        private void teleportNearOwner() {
            for (int i = 0; i < 10; i++) {
                int dx = mob.getRNG()
                    .nextInt(7) - 3,
                    dz = mob.getRNG()
                        .nextInt(7) - 3;
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                int x = MathHelper.floor_double(owner.posX) + dx, y = MathHelper.floor_double(owner.posY) + mob.getRNG()
                    .nextInt(3) - 1, z = MathHelper.floor_double(owner.posZ) + dz;
                if (mob.worldObj.blockExists(x, y, z) && World.doesBlockHaveSolidTopSurface(mob.worldObj, x, y - 1, z)
                    && clearPosition(mob, x + .5, y, z + .5)) {
                    mob.setPosition(x + .5, y, z + .5);
                    mob.motionX = mob.motionY = mob.motionZ = 0;
                    halt();
                    return;
                }
            }
        }

        @Override
        public void stop() {
            super.stop();
            owner = null;
        }
    }

    public static final class Food extends Move {

        private EntityItem item;
        private int elapsed, repath;

        public Food(String path, NavProfile nav) {
            super(path, nav);
        }

        private boolean valid(EntityItem e) {
            return e != null && !e.isDead
                && e.age > 40
                && e.delayBeforeCanPickup <= 0
                && e.getEntityItem() != null
                && e.getEntityItem().stackSize > 0
                && (mob.isTamed() || CrowRegistry.food(e.getEntityItem()))
                && e.worldObj == mob.worldObj;
        }

        @Override
        public boolean canUse() {
            if (!mob.canSeekFood()) return false;
            item = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityItem.class, mob.boundingBox.expand(16, 16, 16))) {
                EntityItem e = (EntityItem) o;
                double d = mob.getDistanceSqToEntity(e);
                if (valid(e) && d < best) {
                    item = e;
                    best = d;
                }
            }
            return item != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.canSeekFood() && valid(item) && elapsed < 200 && mob.getDistanceSqToEntity(item) < 1024;
        }

        @Override
        public void start() {
            super.start();
            elapsed = repath = 0;
            mob.aiItemFlag = true;
        }

        @Override
        protected void tickGoal() {
            elapsed++;
            if (!valid(item)) return;
            if (mob.takeDroppedItem(item)) {
                item = null;
                return;
            }
            if (mob.getDistanceSqToEntity(item) < 4) mob.peck();
            if (!mob.isChild() && (mob.getDistanceSqToEntity(item) > 64 || mob.isFlying())) {
                double dx = mob.posX - item.posX, dz = mob.posZ - item.posZ;
                Vec3 p = Vec3.createVectorHelper(item.posX, item.posY + (dx * dx + dz * dz < 25 ? .1 : 1.8), item.posZ);
                fly(approach(mob, p), 1);
            } else if (repath++ % 10 == 0) go(item.posX, item.posY, item.posZ, 1);
        }

        @Override
        public void stop() {
            super.stop();
            item = null;
            mob.aiItemFlag = false;
        }
    }

    public static final class Deposit extends Move {

        private EntityItemFrame frame;
        private int delay, elapsed;

        public Deposit(String path, NavProfile nav) {
            super(path, nav);
        }

        private boolean allowed() {
            return peaceful() && mob.getCommand() == 3 && mob.getHeldItem() != null;
        }

        @Override
        public boolean canUse() {
            if (delay > 0) {
                delay--;
                return false;
            }
            if (!allowed()) return false;
            if (mob.worldObj.getTotalWorldTime() % 10 != 0 && mob.getRNG()
                .nextInt(8) != 0) return false;
            frame = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityItemFrame.class, mob.boundingBox.expand(16, 16, 16))) {
                EntityItemFrame f = (EntityItemFrame) o;
                double d = mob.getDistanceSqToEntity(f);
                if (d < best && CrowTransactions.accepts(mob, f)) {
                    frame = f;
                    best = d;
                }
            }
            return frame != null;
        }

        @Override
        public boolean canContinueToUse() {
            return allowed() && frame != null && !frame.isDead && elapsed < 200 && CrowTransactions.accepts(mob, frame);
        }

        @Override
        public void start() {
            super.start();
            elapsed = 0;
            mob.aiItemFrameFlag = true;
        }

        @Override
        protected void tickGoal() {
            elapsed++;
            if (frame == null) return;
            if (mob.getDistanceSqToEntity(frame) < 4 && mob.clearLine(frame.posX, frame.posY, frame.posZ)) {
                CrowTransactions.deposit(mob, frame);
                frame = null;
                delay = 20;
                return;
            }
            if (mob.isChild()) go(frame.posX, frame.posY, frame.posZ, 1);
            else fly(approach(mob, Vec3.createVectorHelper(frame.posX, frame.posY, frame.posZ)), 1);
        }

        @Override
        public void stop() {
            super.stop();
            frame = null;
            mob.aiItemFrameFlag = false;
            delay = 20;
        }
    }

    public static final class Scatter extends Move {

        private EntityLivingBase threat;
        private Vec3 target;
        private int repath, elapsed;

        public Scatter(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean canUse() {
            if (!peaceful() || mob.isTamed() || mob.isChild()) return false;
            if (mob.worldObj.getTotalWorldTime() % 10 != 0 && mob.getRNG()
                .nextInt(8) != 0) return false;
            threat = null;
            double best = Double.MAX_VALUE;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, mob.boundingBox.expand(2, 2, 2))) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (CrowRegistry.feared(e) && mob.getDistanceSqToEntity(e) < best) {
                    threat = e;
                    best = mob.getDistanceSqToEntity(e);
                }
            }
            return threat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return peaceful() && !mob.isTamed()
                && CrowRegistry.feared(threat)
                && mob.getDistanceSqToEntity(threat) <= 400
                && elapsed < 240;
        }

        @Override
        public void start() {
            super.start();
            target = null;
            repath = elapsed = 0;
        }

        @Override
        protected void tickGoal() {
            elapsed++;
            if (target == null || distance(mob, target) < 3 || repath++ % 30 == 0)
                target = escape(mob, threat.posX, threat.posZ, 12);
            fly(target, 1);
        }
    }

    public static final class Pumpkin extends Move {

        private ChunkCoordinates pumpkin;
        private Vec3 target;
        private int delay = 70, elapsed;

        public Pumpkin(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean canUse() {
            if (!peaceful() || mob.isTamed() || mob.isChild()) return false;
            if (delay-- > 0) return false;
            delay = 70 + mob.getRNG()
                .nextInt(150);
            int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
                z = MathHelper.floor_double(mob.posZ);
            pumpkin = null;
            double best = Double.MAX_VALUE;
            for (int dx = -20; dx <= 20; dx++) for (int dz = -20; dz <= 20; dz++) for (int dy = -9; dy <= 1; dy++) {
                double d = dx * dx + dy * dy + dz * dz;
                if (d < best && y + dy > 0
                    && mob.worldObj.blockExists(x + dx, y + dy, z + dz)
                    && CrowRegistry.pumpkin(mob.worldObj, x + dx, y + dy, z + dz)) {
                    pumpkin = new ChunkCoordinates(x + dx, y + dy, z + dz);
                    best = d;
                }
            }
            return pumpkin != null;
        }

        @Override
        public boolean canContinueToUse() {
            return peaceful() && !mob.isTamed()
                && pumpkin != null
                && elapsed < 240
                && mob.getDistanceSq(pumpkin.posX, pumpkin.posY, pumpkin.posZ) < 256
                && CrowRegistry.pumpkin(mob.worldObj, pumpkin.posX, pumpkin.posY, pumpkin.posZ);
        }

        @Override
        public void start() {
            super.start();
            elapsed = 0;
            target = null;
            mob.fleePumpkinFlag = 200;
        }

        @Override
        protected void tickGoal() {
            elapsed++;
            mob.fleePumpkinFlag = 200;
            if (target == null || distance(mob, target) < 4)
                target = escape(mob, pumpkin.posX + .5, pumpkin.posZ + .5, 20);
            fly(target, 1);
        }
    }

    public static final class Crops extends Move {

        private ChunkCoordinates crop;
        private int delay, elapsed, circle, pecks, y;
        private double radius;
        private boolean clockwise;

        public Crops(String path, NavProfile nav) {
            super(path, nav);
        }

        private boolean allowed() {
            return peaceful() && !mob.isTamed()
                && !mob.isChild()
                && mob.fleePumpkinFlag == 0
                && !mob.aiItemFlag
                && MobConfig.crowsStealCrops
                && mob.worldObj.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing");
        }

        @Override
        public boolean canUse() {
            if (!allowed()) return false;
            if (delay-- > 0) return false;
            delay = 200 + mob.getRNG()
                .nextInt(200);
            int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
                z = MathHelper.floor_double(mob.posZ);
            crop = null;
            double best = Double.MAX_VALUE;
            for (int dx = -32; dx <= 32; dx++) for (int dz = -32; dz <= 32; dz++) for (int dy = -8; dy <= 8; dy++) {
                double d = dx * dx + dy * dy + dz * dz;
                if (d < best && y + dy > 0
                    && mob.worldObj.blockExists(x + dx, y + dy, z + dz)
                    && CrowRegistry.crop(mob.worldObj, x + dx, y + dy, z + dz) != null) {
                    crop = new ChunkCoordinates(x + dx, y + dy, z + dz);
                    best = d;
                }
            }
            return crop != null;
        }

        @Override
        public boolean canContinueToUse() {
            return allowed() && crop != null
                && elapsed < 900
                && mob.worldObj.blockExists(crop.posX, crop.posY, crop.posZ)
                && CrowRegistry.crop(mob.worldObj, crop.posX, crop.posY, crop.posZ) != null;
        }

        @Override
        public void start() {
            super.start();
            elapsed = circle = pecks = 0;
            y = 1 + mob.getRNG()
                .nextInt(3);
            radius = 1 + mob.getRNG()
                .nextInt(3);
            clockwise = mob.getRNG()
                .nextBoolean();
            mob.trace("CROP_CIRCLE");
        }

        @Override
        protected void tickGoal() {
            if (crop == null) return;
            elapsed++;
            if (circle++ <= 200) {
                fly(orbit(crop.posX + .5, crop.posY + 2 + y + .5, crop.posZ + .5, radius, circle - 1, clockwise), .7);
                return;
            }
            Vec3 p = Vec3.createVectorHelper(crop.posX + .5, crop.posY + .05, crop.posZ + .5);
            if (distance(mob, p) > .64) {
                fly(approach(mob, p), 1);
                return;
            }
            halt();
            if (mob.onGround) mob.setFlying(false);
            mob.peck();
            if (pecks++ >= 5) {
                CrowTransactions.peckCrop(mob, crop);
                crop = null;
                delay = 600;
            }
        }

        @Override
        public void stop() {
            super.stop();
            crop = null;
            delay = Math.max(delay, 100);
        }
    }

    public static final class Idle extends Move {

        private Vec3 target;
        private boolean flight, landing;
        private int elapsed;

        public Idle(String path, NavProfile nav) {
            super(path, nav);
        }

        @Override
        public boolean canUse() {
            if (!peaceful() || mob.getCommand() == 1 || mob.aiItemFlag || mob.aiItemFrameFlag) return false;
            if (!mob.isFlying() && mob.getRNG()
                .nextInt(30) != 0) return false;
            flight = !mob.isChild() && (mob.onGround ? mob.getRNG()
                .nextBoolean()
                : mob.getRNG()
                    .nextInt(5) > 0 && mob.getTimeFlying() < 200);
            landing = false;
            target = null;
            ChunkCoordinates home = mob.getPerchPos();
            if (mob.getCommand() == 3 && !mob.isChild() && home != null) {
                flight = true;
                target = orbit(
                    home.posX,
                    home.posY + 2,
                    home.posZ,
                    4 + mob.getRNG()
                        .nextInt(2),
                    mob.ticksExisted,
                    false);
            } else if (flight) {
                if (mob.getTimeFlying() < 50) target = randomFlight(mob);
                else {
                    target = grounding(mob, mob.posX, mob.posZ);
                    landing = target != null;
                    if (target == null) target = randomFlight(mob);
                }
            } else if (mob.isFlying()) {
                flight = true;
                landing = true;
                target = grounding(mob, mob.posX, mob.posZ);
            } else target = RandomPositionGenerator.findRandomTarget(mob, 10, 7);
            return target != null && (!flight || clearPosition(mob, target.xCoord, target.yCoord, target.zCoord));
        }

        @Override
        public boolean canContinueToUse() {
            return peaceful() && mob.getCommand() != 1
                && elapsed < 240
                && target != null
                && (flight ? distance(mob, target) > (landing ? .16 : 2) : !noPath());
        }

        @Override
        public void start() {
            super.start();
            elapsed = 0;
            if (flight) fly(target, 1);
            else go(target.xCoord, target.yCoord, target.zCoord, 1);
        }

        @Override
        protected void tickGoal() {
            elapsed++;
            if (flight) {
                fly(target, 1);
                if (landing && distance(mob, target) < .64) {
                    mob.setFlying(false);
                    target = null;
                }
            } else if (elapsed % 10 == 0) go(target.xCoord, target.yCoord, target.zCoord, 1);
        }

        @Override
        public void stop() {
            super.stop();
            if (landing && mob.onGround) mob.setFlying(false);
        }
    }

    private static Vec3 orbit(double x, double y, double z, double radius, int tick, boolean clockwise) {
        double a = Math.toRadians(8) * (clockwise ? -tick : tick);
        return Vec3.createVectorHelper(x + radius * Math.sin(a), y, z + radius * Math.cos(a));
    }

    private static double distance(EntityCrow b, Vec3 p) {
        return b.getDistanceSq(p.xCoord, p.yCoord, p.zCoord);
    }

    public static boolean clearPosition(EntityCrow b, double x, double y, double z) {
        if (y < 1 || y > 254
            || !b.worldObj
                .blockExists(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z)))
            return false;
        AxisAlignedBB box = b.boundingBox.copy()
            .offset(x - b.posX, y - b.posY, z - b.posZ);
        return !b.worldObj.isAnyLiquid(box) && b.worldObj.getCollidingBoundingBoxes(b, box)
            .isEmpty();
    }

    public static Vec3 grounding(EntityCrow b, double x, double z) {
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
        for (int y = MathHelper.clamp_int(MathHelper.floor_double(b.posY), 1, 253); y > 0; y--) {
            if (!b.worldObj.blockExists(bx, y, bz)) return null;
            AxisAlignedBB block = b.worldObj.getBlock(bx, y, bz)
                .getCollisionBoundingBoxFromPool(b.worldObj, bx, y, bz);
            if (block != null && block.maxY <= b.posY + .1 && clearPosition(b, bx + .5, block.maxY + .05, bz + .5))
                return Vec3.createVectorHelper(bx + .5, block.maxY + .05, bz + .5);
            if (b.worldObj.getBlock(bx, y, bz)
                .getMaterial()
                .isLiquid()) return null;
        }
        return null;
    }

    private static Vec3 randomFlight(EntityCrow b) {
        for (int i = 0; i < 12; i++) {
            double radius = 9.45 + b.getRNG()
                .nextInt(24), a = Math.toRadians(b.renderYawOffset)
                    + b.getRNG()
                        .nextFloat() * 2
                    - 1;
            double x = b.posX - radius * Math.sin(a), z = b.posZ + radius * Math.cos(a);
            Vec3 ground = grounding(b, x, z);
            double y = ground == null ? b.posY + 1
                + b.getRNG()
                    .nextInt(4)
                : ground.yCoord + (b.posY - ground.yCoord > 8 ? 4 + b.getRNG()
                    .nextInt(10)
                    : 1 + b.getRNG()
                        .nextInt(6));
            if (clearPosition(b, x, y, z) && b.clearLine(x, y + b.getEyeHeight(), z))
                return Vec3.createVectorHelper(x, y, z);
        }
        return null;
    }

    private static Vec3 escape(EntityCrow b, double threatX, double threatZ, double radius) {
        double a = Math.atan2(b.posZ - threatZ, b.posX - threatX);
        for (int i = 0; i < 12; i++) {
            double turn = a + (b.getRNG()
                .nextDouble() - .5) * 1.5, x = b.posX + Math.cos(turn) * radius, z = b.posZ + Math.sin(turn) * radius,
                y = b.posY + 2
                    + b.getRNG()
                        .nextInt(5);
            if (clearPosition(b, x, y, z) && b.clearLine(x, y + b.getEyeHeight(), z))
                return Vec3.createVectorHelper(x, y, z);
        }
        return null;
    }

    private static Vec3 approach(EntityCrow b, Vec3 target) {
        if (b.clearLine(target.xCoord, target.yCoord + b.getEyeHeight(), target.zCoord)) return target;
        // A bounded detour above the target; never continually increment the mob's current altitude.
        for (int up = 1; up <= 4; up++) {
            Vec3 p = Vec3.createVectorHelper(target.xCoord, target.yCoord + up, target.zCoord);
            if (clearPosition(b, p.xCoord, p.yCoord, p.zCoord)
                && b.clearLine(p.xCoord, p.yCoord + b.getEyeHeight(), p.zCoord)) return p;
        }
        return null;
    }

    private CrowGoals() {}
}
