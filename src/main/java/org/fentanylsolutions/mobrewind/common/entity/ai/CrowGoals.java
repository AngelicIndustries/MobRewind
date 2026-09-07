/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.api.crow.CrowRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrow;
import org.fentanylsolutions.mobrewind.config.MobConfig;

/** One MOVE selector; ordinary modern goal ticks are explicitly two world ticks. */
public final class CrowGoals {

    public abstract static class Move extends EntityAIBase {

        protected final EntityCrow bird;
        private int cadence;

        protected Move(EntityCrow b) {
            bird = b;
            setMutexBits(3);
        }

        protected boolean available() {
            return bird.free() && !bird.isSitting() && !bird.isInLove();
        }

        protected boolean peaceful() {
            return available() && !bird.validVictim(bird.getAttackTarget());
        }

        @Override
        public void startExecuting() {
            cadence = 0;
            bird.stopMoving();
        }

        @Override
        public void resetTask() {
            bird.stopMoving();
        }

        @Override
        public final void updateTask() {
            if (cadence++ % 2 == 0) tickGoal();
        }

        protected abstract void tickGoal();

        protected void fly(Vec3 pos, double speed) {
            if (pos != null) {
                bird.setFlying(true);
                bird.moveTo(pos.xCoord, pos.yCoord, pos.zCoord, speed);
            }
        }
    }

    public static final class Sit extends EntityAIBase {

        private final EntityCrow b;

        public Sit(EntityCrow b) {
            this.b = b;
            setMutexBits(7);
        }

        @Override
        public boolean shouldExecute() {
            return b.isSitting() || !b.free();
        }

        @Override
        public void updateTask() {
            b.stopMoving();
            b.setFlying(false);
        }
    }

    public static final class Melee extends Move {

        private int circle, max, y;
        private double radius;
        private boolean clockwise;

        public Melee(EntityCrow b) {
            super(b);
        }

        @Override
        public boolean shouldExecute() {
            return available() && !bird.isChild() && bird.getCommand() != 3 && bird.validVictim(bird.getAttackTarget());
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            restart();
        }

        private void restart() {
            circle = 0;
            max = 20 + bird.getRNG()
                .nextInt(100);
            y = bird.getRNG()
                .nextInt(2);
            radius = 1 + bird.getRNG()
                .nextFloat() * 3;
            clockwise = bird.getRNG()
                .nextBoolean();
        }

        @Override
        protected void tickGoal() {
            EntityLivingBase target = bird.getAttackTarget();
            if (!bird.validVictim(target)) return;
            if (circle > max) {
                bird.setFlying(true);
                bird.moveTo(target.posX, target.posY + target.getEyeHeight() * .5, target.posZ, 1.3);
                if (bird.getDistanceSqToEntity(target) < 4) {
                    bird.peckVictim(target);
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
            if (bird.isFlying()) circle++;
        }
    }

    public static final class Follow extends Move {

        private EntityPlayer owner;
        private int circle, max, repath;
        private double radius;
        private boolean clockwise;

        public Follow(EntityCrow b) {
            super(b);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase p = bird.getOwner();
            owner = p instanceof EntityPlayer ? (EntityPlayer) p : null;
            return peaceful() && bird.getCommand() == 1
                && owner != null
                && owner.isEntityAlive()
                && bird.getDistanceSqToEntity(owner) >= 16;
        }

        @Override
        public boolean continueExecuting() {
            return peaceful() && bird.getCommand() == 1
                && owner != null
                && owner.isEntityAlive()
                && owner.worldObj == bird.worldObj;
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            circle = repath = 0;
            max = 20 + bird.getRNG()
                .nextInt(100);
            radius = 1 + bird.getRNG()
                .nextInt(3);
            clockwise = bird.getRNG()
                .nextBoolean();
        }

        @Override
        protected void tickGoal() {
            if (owner == null || bird.getLeashed()) return;
            if (bird.isChild()) {
                if (repath++ % 10 == 0) bird.moveTo(owner.posX, owner.posY, owner.posZ, 1);
                return;
            }
            if (repath++ % 10 == 0 && bird.getDistanceSqToEntity(owner) >= 144) teleportNearOwner();
            if (circle > max) {
                fly(Vec3.createVectorHelper(owner.posX, owner.posY + owner.getEyeHeight() + .2, owner.posZ), .7);
                if (bird.getDistanceSqToEntity(owner) < 4 && bird.attachShoulder(owner)) return;
            } else fly(
                orbit(owner.posX, owner.posY + owner.getEyeHeight() + .2, owner.posZ, radius, circle, clockwise),
                .7);
            if (bird.isFlying()) circle++;
        }

        private void teleportNearOwner() {
            for (int i = 0; i < 10; i++) {
                int dx = bird.getRNG()
                    .nextInt(7) - 3,
                    dz = bird.getRNG()
                        .nextInt(7) - 3;
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                int x = MathHelper.floor_double(owner.posX) + dx,
                    y = MathHelper.floor_double(owner.posY) + bird.getRNG()
                        .nextInt(3) - 1,
                    z = MathHelper.floor_double(owner.posZ) + dz;
                if (bird.worldObj.blockExists(x, y, z) && World.doesBlockHaveSolidTopSurface(bird.worldObj, x, y - 1, z)
                    && clearPosition(bird, x + .5, y, z + .5)) {
                    bird.setPosition(x + .5, y, z + .5);
                    bird.motionX = bird.motionY = bird.motionZ = 0;
                    bird.stopMoving();
                    return;
                }
            }
        }

        @Override
        public void resetTask() {
            super.resetTask();
            owner = null;
        }
    }

    public static final class Food extends Move {

        private EntityItem item;
        private int elapsed, repath;

        public Food(EntityCrow b) {
            super(b);
        }

        private boolean valid(EntityItem e) {
            return e != null && !e.isDead
                && e.age > 40
                && e.delayBeforeCanPickup <= 0
                && e.getEntityItem() != null
                && e.getEntityItem().stackSize > 0
                && (bird.isTamed() || CrowRegistry.food(e.getEntityItem()))
                && e.worldObj == bird.worldObj;
        }

        @Override
        public boolean shouldExecute() {
            if (!bird.canSeekFood()) return false;
            item = null;
            double best = Double.MAX_VALUE;
            for (Object o : bird.worldObj
                .getEntitiesWithinAABB(EntityItem.class, bird.boundingBox.expand(16, 16, 16))) {
                EntityItem e = (EntityItem) o;
                double d = bird.getDistanceSqToEntity(e);
                if (valid(e) && d < best) {
                    item = e;
                    best = d;
                }
            }
            return item != null;
        }

        @Override
        public boolean continueExecuting() {
            return bird.canSeekFood() && valid(item) && elapsed < 200 && bird.getDistanceSqToEntity(item) < 1024;
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            elapsed = repath = 0;
            bird.aiItemFlag = true;
        }

        @Override
        protected void tickGoal() {
            elapsed++;
            if (!valid(item)) return;
            if (bird.takeDroppedItem(item)) {
                item = null;
                return;
            }
            if (bird.getDistanceSqToEntity(item) < 4) bird.peck();
            if (!bird.isChild() && (bird.getDistanceSqToEntity(item) > 64 || bird.isFlying())) {
                double dx = bird.posX - item.posX, dz = bird.posZ - item.posZ;
                Vec3 p = Vec3.createVectorHelper(item.posX, item.posY + (dx * dx + dz * dz < 25 ? .1 : 1.8), item.posZ);
                fly(approach(bird, p), 1);
            } else if (repath++ % 10 == 0) bird.moveTo(item.posX, item.posY, item.posZ, 1);
        }

        @Override
        public void resetTask() {
            super.resetTask();
            item = null;
            bird.aiItemFlag = false;
        }
    }

    public static final class Deposit extends Move {

        private EntityItemFrame frame;
        private int delay, elapsed;

        public Deposit(EntityCrow b) {
            super(b);
        }

        private boolean allowed() {
            return peaceful() && bird.getCommand() == 3 && bird.getHeldItem() != null;
        }

        @Override
        public boolean shouldExecute() {
            if (delay > 0) {
                delay--;
                return false;
            }
            if (!allowed()) return false;
            if (bird.worldObj.getTotalWorldTime() % 10 != 0 && bird.getRNG()
                .nextInt(8) != 0) return false;
            frame = null;
            double best = Double.MAX_VALUE;
            for (Object o : bird.worldObj
                .getEntitiesWithinAABB(EntityItemFrame.class, bird.boundingBox.expand(16, 16, 16))) {
                EntityItemFrame f = (EntityItemFrame) o;
                double d = bird.getDistanceSqToEntity(f);
                if (d < best && CrowTransactions.accepts(bird, f)) {
                    frame = f;
                    best = d;
                }
            }
            return frame != null;
        }

        @Override
        public boolean continueExecuting() {
            return allowed() && frame != null
                && !frame.isDead
                && elapsed < 200
                && CrowTransactions.accepts(bird, frame);
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            elapsed = 0;
            bird.aiItemFrameFlag = true;
        }

        @Override
        protected void tickGoal() {
            elapsed++;
            if (frame == null) return;
            if (bird.getDistanceSqToEntity(frame) < 4 && bird.clearLine(frame.posX, frame.posY, frame.posZ)) {
                CrowTransactions.deposit(bird, frame);
                frame = null;
                delay = 20;
                return;
            }
            if (bird.isChild()) bird.moveTo(frame.posX, frame.posY, frame.posZ, 1);
            else fly(approach(bird, Vec3.createVectorHelper(frame.posX, frame.posY, frame.posZ)), 1);
        }

        @Override
        public void resetTask() {
            super.resetTask();
            frame = null;
            bird.aiItemFrameFlag = false;
            delay = 20;
        }
    }

    public static final class Scatter extends Move {

        private EntityLivingBase threat;
        private Vec3 target;
        private int repath, elapsed;

        public Scatter(EntityCrow b) {
            super(b);
        }

        @Override
        public boolean shouldExecute() {
            if (!peaceful() || bird.isTamed() || bird.isChild()) return false;
            if (bird.worldObj.getTotalWorldTime() % 10 != 0 && bird.getRNG()
                .nextInt(8) != 0) return false;
            threat = null;
            double best = Double.MAX_VALUE;
            for (Object o : bird.worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, bird.boundingBox.expand(2, 2, 2))) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (CrowRegistry.feared(e) && bird.getDistanceSqToEntity(e) < best) {
                    threat = e;
                    best = bird.getDistanceSqToEntity(e);
                }
            }
            return threat != null;
        }

        @Override
        public boolean continueExecuting() {
            return peaceful() && !bird.isTamed()
                && CrowRegistry.feared(threat)
                && bird.getDistanceSqToEntity(threat) <= 400
                && elapsed < 240;
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            target = null;
            repath = elapsed = 0;
        }

        @Override
        protected void tickGoal() {
            elapsed++;
            if (target == null || distance(bird, target) < 3 || repath++ % 30 == 0)
                target = escape(bird, threat.posX, threat.posZ, 12);
            fly(target, 1);
        }
    }

    public static final class Pumpkin extends Move {

        private ChunkCoordinates pumpkin;
        private Vec3 target;
        private int delay = 70, elapsed;

        public Pumpkin(EntityCrow b) {
            super(b);
        }

        @Override
        public boolean shouldExecute() {
            if (!peaceful() || bird.isTamed() || bird.isChild()) return false;
            if (delay-- > 0) return false;
            delay = 70 + bird.getRNG()
                .nextInt(150);
            int x = MathHelper.floor_double(bird.posX), y = MathHelper.floor_double(bird.posY),
                z = MathHelper.floor_double(bird.posZ);
            pumpkin = null;
            double best = Double.MAX_VALUE;
            for (int dx = -20; dx <= 20; dx++) for (int dz = -20; dz <= 20; dz++) for (int dy = -9; dy <= 1; dy++) {
                double d = dx * dx + dy * dy + dz * dz;
                if (d < best && y + dy > 0
                    && bird.worldObj.blockExists(x + dx, y + dy, z + dz)
                    && CrowRegistry.pumpkin(bird.worldObj, x + dx, y + dy, z + dz)) {
                    pumpkin = new ChunkCoordinates(x + dx, y + dy, z + dz);
                    best = d;
                }
            }
            return pumpkin != null;
        }

        @Override
        public boolean continueExecuting() {
            return peaceful() && !bird.isTamed()
                && pumpkin != null
                && elapsed < 240
                && bird.getDistanceSq(pumpkin.posX, pumpkin.posY, pumpkin.posZ) < 256
                && CrowRegistry.pumpkin(bird.worldObj, pumpkin.posX, pumpkin.posY, pumpkin.posZ);
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            elapsed = 0;
            target = null;
            bird.fleePumpkinFlag = 200;
        }

        @Override
        protected void tickGoal() {
            elapsed++;
            bird.fleePumpkinFlag = 200;
            if (target == null || distance(bird, target) < 4)
                target = escape(bird, pumpkin.posX + .5, pumpkin.posZ + .5, 20);
            fly(target, 1);
        }
    }

    public static final class Crops extends Move {

        private ChunkCoordinates crop;
        private int delay, elapsed, circle, pecks, y;
        private double radius;
        private boolean clockwise;

        public Crops(EntityCrow b) {
            super(b);
        }

        private boolean allowed() {
            return peaceful() && !bird.isTamed()
                && !bird.isChild()
                && bird.fleePumpkinFlag == 0
                && !bird.aiItemFlag
                && MobConfig.crowsStealCrops
                && bird.worldObj.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing");
        }

        @Override
        public boolean shouldExecute() {
            if (!allowed()) return false;
            if (delay-- > 0) return false;
            delay = 200 + bird.getRNG()
                .nextInt(200);
            int x = MathHelper.floor_double(bird.posX), y = MathHelper.floor_double(bird.posY),
                z = MathHelper.floor_double(bird.posZ);
            crop = null;
            double best = Double.MAX_VALUE;
            for (int dx = -32; dx <= 32; dx++) for (int dz = -32; dz <= 32; dz++) for (int dy = -8; dy <= 8; dy++) {
                double d = dx * dx + dy * dy + dz * dz;
                if (d < best && y + dy > 0
                    && bird.worldObj.blockExists(x + dx, y + dy, z + dz)
                    && CrowRegistry.crop(bird.worldObj, x + dx, y + dy, z + dz) != null) {
                    crop = new ChunkCoordinates(x + dx, y + dy, z + dz);
                    best = d;
                }
            }
            return crop != null;
        }

        @Override
        public boolean continueExecuting() {
            return allowed() && crop != null
                && elapsed < 900
                && bird.worldObj.blockExists(crop.posX, crop.posY, crop.posZ)
                && CrowRegistry.crop(bird.worldObj, crop.posX, crop.posY, crop.posZ) != null;
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            elapsed = circle = pecks = 0;
            y = 1 + bird.getRNG()
                .nextInt(3);
            radius = 1 + bird.getRNG()
                .nextInt(3);
            clockwise = bird.getRNG()
                .nextBoolean();
            bird.trace("CROP_CIRCLE");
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
            if (distance(bird, p) > .64) {
                fly(approach(bird, p), 1);
                return;
            }
            bird.stopMoving();
            if (bird.onGround) bird.setFlying(false);
            bird.peck();
            if (pecks++ >= 5) {
                CrowTransactions.peckCrop(bird, crop);
                crop = null;
                delay = 600;
            }
        }

        @Override
        public void resetTask() {
            super.resetTask();
            crop = null;
            delay = Math.max(delay, 100);
        }
    }

    public static final class Idle extends Move {

        private Vec3 target;
        private boolean flight, landing;
        private int elapsed;

        public Idle(EntityCrow b) {
            super(b);
        }

        @Override
        public boolean shouldExecute() {
            if (!peaceful() || bird.getCommand() == 1 || bird.aiItemFlag || bird.aiItemFrameFlag) return false;
            if (!bird.isFlying() && bird.getRNG()
                .nextInt(30) != 0) return false;
            flight = !bird.isChild() && (bird.onGround ? bird.getRNG()
                .nextBoolean()
                : bird.getRNG()
                    .nextInt(5) > 0 && bird.getTimeFlying() < 200);
            landing = false;
            target = null;
            ChunkCoordinates home = bird.getPerchPos();
            if (bird.getCommand() == 3 && !bird.isChild() && home != null) {
                flight = true;
                target = orbit(
                    home.posX,
                    home.posY + 2,
                    home.posZ,
                    4 + bird.getRNG()
                        .nextInt(2),
                    bird.ticksExisted,
                    false);
            } else if (flight) {
                if (bird.getTimeFlying() < 50) target = randomFlight(bird);
                else {
                    target = grounding(bird, bird.posX, bird.posZ);
                    landing = target != null;
                    if (target == null) target = randomFlight(bird);
                }
            } else if (bird.isFlying()) {
                flight = true;
                landing = true;
                target = grounding(bird, bird.posX, bird.posZ);
            } else target = RandomPositionGenerator.findRandomTarget(bird, 10, 7);
            return target != null && (!flight || clearPosition(bird, target.xCoord, target.yCoord, target.zCoord));
        }

        @Override
        public boolean continueExecuting() {
            return peaceful() && bird.getCommand() != 1
                && elapsed < 240
                && target != null
                && (flight ? distance(bird, target) > (landing ? .16 : 2)
                    : !bird.getNavigator()
                        .noPath());
        }

        @Override
        public void startExecuting() {
            super.startExecuting();
            elapsed = 0;
            if (flight) fly(target, 1);
            else bird.moveTo(target.xCoord, target.yCoord, target.zCoord, 1);
        }

        @Override
        protected void tickGoal() {
            elapsed++;
            if (flight) {
                fly(target, 1);
                if (landing && distance(bird, target) < .64) {
                    bird.setFlying(false);
                    target = null;
                }
            } else if (elapsed % 10 == 0) bird.moveTo(target.xCoord, target.yCoord, target.zCoord, 1);
        }

        @Override
        public void resetTask() {
            super.resetTask();
            if (landing && bird.onGround) bird.setFlying(false);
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
        // A bounded detour above the target; never continually increment the bird's current altitude.
        for (int up = 1; up <= 4; up++) {
            Vec3 p = Vec3.createVectorHelper(target.xCoord, target.yCoord + up, target.zCoord);
            if (clearPosition(b, p.xCoord, p.yCoord, p.zCoord)
                && b.clearLine(p.xCoord, p.yCoord + b.getEyeHeight(), p.zCoord)) return p;
        }
        return null;
    }

    private CrowGoals() {}
}
