/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import net.minecraft.block.material.Material;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.api.platypus.PlatypusActionEvent.Kind;
import org.fentanylsolutions.mobrewind.api.platypus.PlatypusRegistry;
import org.fentanylsolutions.mobrewind.common.block.BlockPlatypusEgg;
import org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus;

/** Single movement owner. Ordinary goal work uses the measured two-world-tick cadence. */
public final class PlatypusGoals {

    public static void install(EntityPlatypus p) {
        p.tasks.addTask(0, new Breath(p));
        p.tasks.addTask(1, new Water(p, true));
        p.tasks.addTask(1, new Water(p, false));
        p.tasks.addTask(2, new Mate(p));
        p.tasks.addTask(2, new Lay(p));
        p.tasks.addTask(3, new EntityAIPanic(p, 1.1));
        p.tasks.addTask(3, new Tempt(p, true));
        p.tasks.addTask(4, new Food(p));
        p.tasks.addTask(5, new Tempt(p, false));
        p.tasks.addTask(5, new Dig(p));
        p.tasks.addTask(6, new Wander(p, true));
        p.tasks.addTask(7, new Wander(p, false));
        p.tasks.addTask(8, new EntityAILookIdle(p));
        p.tasks.addTask(9, new EntityAIWatchClosest(p, EntityPlayer.class, 6));
    }

    public static final class Move extends EntityMoveHelper {

        private final EntityPlatypus p;
        private double x, y, z, speed, vertical;
        private boolean moving;

        public Move(EntityPlatypus p) {
            super(p);
            this.p = p;
        }

        @Override
        public void setMoveTo(double x, double y, double z, double speed) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.speed = speed;
            moving = speed > 0;
        }

        @Override
        public boolean isUpdating() {
            return moving;
        }

        @Override
        public double getSpeed() {
            return speed;
        }

        public double verticalInput() {
            return p.isNoAI() ? 0 : vertical;
        }

        public void stop() {
            moving = false;
            vertical = 0;
            p.setAIMoveSpeed(0);
            p.setMoveForward(0);
            p.moveStrafing = 0;
        }

        @Override
        public void onUpdateMoveHelper() {
            float previousSpeed = p.getAIMoveSpeed();
            vertical = 0;
            p.setAIMoveSpeed(0);
            p.setMoveForward(0);
            p.moveStrafing = 0;
            if (!moving || p.isNoAI() || p.isDigging()) {
                moving = false;
                return;
            }
            double dx = x - p.posX, dy = y - p.posY, dz = z - p.posZ, horizontal = Math.hypot(dx, dz),
                distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance < .2) {
                moving = false;
                return;
            }
            float error = 0;
            if (horizontal > .1) {
                float target = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90;
                error = MathHelper.wrapAngleTo180_float(target - p.rotationYaw);
                p.rotationYaw += MathHelper.clamp_float(error, -10, 10);
            }
            p.renderYawOffset = p.rotationYaw;
            float base = (float) (speed * p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getAttributeValue());
            if (p.isInWater()) {
                float movement = base * 1.2F * 3, acceleration = movement * .02F;
                float pitch = (float) -Math.toDegrees(Math.atan2(dy, horizontal));
                pitch = MathHelper.clamp_float(pitch, -85, 85);
                p.rotationPitch += MathHelper
                    .clamp_float(MathHelper.wrapAngleTo180_float(pitch - p.rotationPitch), -5, 5);
                float align = (float) (Math.max(0, Math.cos(Math.toRadians(error))) * Math.min(1, distance / 1.5));
                p.setAIMoveSpeed(acceleration);
                p.setMoveForward(
                    horizontal < .1 ? 0 : (float) Math.cos(Math.toRadians(p.rotationPitch)) * movement * align);
                // Upstream uses the PREVIOUS speed for its direct vertical correction, then travel's Y input.
                if (dy > 0 && p.isCollidedHorizontally) p.motionY = Math.max(p.motionY, .08);
                else p.motionY += MathHelper.clamp_double(previousSpeed * dy * .6 * 1.6, -.08, .08);
                vertical = -Math.sin(Math.toRadians(p.rotationPitch)) * movement
                    * acceleration
                    * .98
                    * Math.min(1, distance);
            } else {
                p.rotationPitch = 0;
                p.setAIMoveSpeed(base);
                p.setMoveForward(Math.abs(error) < 45 ? base : 0);
                if (dy > .6 && p.onGround && Math.abs(error) < 45) p.getJumpHelper()
                    .setJumping();
            }
        }
    }

    private abstract static class Goal extends EntityAIBase {

        protected final EntityPlatypus p;
        private int worked = -1;

        Goal(EntityPlatypus p) {
            this.p = p;
            setMutexBits(3);
        }

        @Override
        public final void updateTask() {
            if (p.ticksExisted != worked && (p.ticksExisted & 1) == 0) {
                worked = p.ticksExisted;
                tick();
            }
        }

        protected abstract void tick();

        @Override
        public void resetTask() {
            p.getNavigator()
                .clearPathEntity();
        }

        protected boolean water(int x, int y, int z) {
            return p.worldObj.blockExists(x, y, z) && p.worldObj.getBlock(x, y, z)
                .getMaterial() == Material.water;
        }

        protected boolean clear(int x, int y, int z) {
            return ((SealPathNavigator) p.getNavigator()).clearWater(x, y, z);
        }

        protected boolean move(Vec3 v, double speed) {
            return v != null && p.getNavigator()
                .tryMoveToXYZ(v.xCoord, v.yCoord, v.zCoord, speed);
        }
    }

    public static final class Breath extends Goal {

        private Vec3 target;

        public Breath(EntityPlatypus p) {
            super(p);
        }

        @Override
        public boolean shouldExecute() {
            return !p.isNoAI() && p.getAir() < 140;
        }

        @Override
        public boolean continueExecuting() {
            return shouldExecute();
        }

        @Override
        public void startExecuting() {
            p.setDigging(false);
            target = null;
            int cx = MathHelper.floor_double(p.posX), cy = MathHelper.floor_double(p.posY),
                cz = MathHelper.floor_double(p.posZ);
            for (int y = cy; y <= Math.min(254, cy + 16) && target == null; y++)
                for (int x = cx - 1; x <= cx + 1 && target == null; x++)
                    for (int z = cz - 1; z <= cz + 1 && target == null; z++)
                        if (p.worldObj.blockExists(x, y, z) && p.worldObj.isAirBlock(x, y, z) && water(x, y - 1, z))
                            target = Vec3.createVectorHelper(x + .5, y - .15, z + .5);
        }

        @Override
        protected void tick() {
            if (target != null) p.getMoveHelper()
                .setMoveTo(target.xCoord, target.yCoord, target.zCoord, 1);
            else if (p.isInWater()) p.motionY = Math.min(.08, p.motionY + .02);
        }
    }

    public static final class Water extends Goal {

        private final boolean enter;
        private Vec3 target;

        public Water(EntityPlatypus p, boolean enter) {
            super(p);
            this.enter = enter;
        }

        @Override
        public boolean shouldExecute() {
            if (p.isNoAI() || p.isInLove() && !p.hasEgg()
                || p.isInWater() == enter
                || (enter ? !p.shouldEnterWater() : !p.shouldLeaveWater())
                || p.getRNG()
                    .nextInt(30) != 0)
                return false;
            target = null;
            int cx = MathHelper.floor_double(p.posX), cy = MathHelper.floor_double(p.posY),
                cz = MathHelper.floor_double(p.posZ);
            if (enter) {
                for (int i = 0; i < 15; i++) {
                    int x = cx + p.getRNG()
                        .nextInt(10) - 5, z = cz
                            + p.getRNG()
                                .nextInt(10)
                            - 5,
                        y = cy + 3;
                    for (int scan = 0; scan < 32 && y > 1
                        && p.worldObj.blockExists(x, y, z)
                        && p.worldObj.isAirBlock(x, y, z); scan++) y--;
                    if (water(x, y, z) && clear(x, y, z)) target = Vec3.createVectorHelper(x + .5, y, z + .5);
                }
            } else {
                for (int i = 0; i < 48 && target == null; i++) {
                    int x = cx + p.getRNG()
                        .nextInt(47) - 23, z = cz
                            + p.getRNG()
                                .nextInt(47)
                            - 23;
                    for (int y = Math.min(254, cy + 7); y >= Math.max(1, cy - 7); y--)
                        if (!water(x, y, z) && p.worldObj.blockExists(x, y, z)
                            && p.worldObj.isAirBlock(x, y, z)
                            && World.doesBlockHaveSolidTopSurface(p.worldObj, x, y - 1, z)
                            && clear(x, y, z)) {
                                target = Vec3.createVectorHelper(x + .5, y, z + .5);
                                break;
                            }
                }
            }
            return target != null;
        }

        @Override
        public void startExecuting() {
            move(target, 1);
        }

        @Override
        public boolean continueExecuting() {
            return !p.isNoAI() && !p.getNavigator()
                .noPath() && p.isInWater() != enter && (enter ? p.shouldEnterWater() : p.shouldLeaveWater());
        }

        @Override
        protected void tick() {
            move(target, 1);
        }
    }

    public static final class Tempt extends Goal {

        private final boolean charge;
        private EntityPlayer player;
        private int retry;

        public Tempt(EntityPlatypus p, boolean charge) {
            super(p);
            this.charge = charge;
        }

        private boolean food(EntityPlayer player) {
            return charge ? PlatypusRegistry.isChargeable(player.getHeldItem())
                : PlatypusRegistry.isFood(player.getHeldItem());
        }

        @Override
        public boolean shouldExecute() {
            if (p.isNoAI() || p.isSensing() || p.isInLove() || p.hasEgg() || p.ticksExisted < retry) return false;
            player = null;
            double nearest = 100;
            for (Object o : p.worldObj.playerEntities) {
                EntityPlayer candidate = (EntityPlayer) o;
                double d = p.getDistanceSqToEntity(candidate);
                if (candidate.isEntityAlive() && d < nearest && food(candidate)) {
                    player = candidate;
                    nearest = d;
                }
            }
            return player != null;
        }

        @Override
        public boolean continueExecuting() {
            return !p.isNoAI() && !p.isSensing()
                && !p.isInLove()
                && !p.hasEgg()
                && player != null
                && player.isEntityAlive()
                && p.getDistanceSqToEntity(player) < 100
                && food(player);
        }

        @Override
        public void startExecuting() {
            p.setSensingVisual(charge);
        }

        @Override
        public void resetTask() {
            super.resetTask();
            p.setSensingVisual(false);
            player = null;
            retry = p.ticksExisted + 100;
        }

        @Override
        protected void tick() {
            p.getLookHelper()
                .setLookPositionWithEntity(player, 30, 10);
            if (p.getDistanceSqToEntity(player) < 6.25) p.getNavigator()
                .clearPathEntity();
            else p.getNavigator()
                .tryMoveToEntityLiving(player, charge ? 1 : 1.1);
        }
    }

    public static final class Mate extends Goal {

        private EntityPlatypus other;
        private int began, retry;
        private boolean committing;

        public Mate(EntityPlatypus p) {
            super(p);
        }

        private boolean ready(EntityPlatypus value) {
            return value != null && !value.isDead
                && !value.isNoAI()
                && !value.hasEgg()
                && value.isInLove()
                && value.getGrowingAge() == 0;
        }

        @Override
        public boolean shouldExecute() {
            if (!ready(p) || p.ticksExisted < retry) return false;
            other = null;
            double nearest = 64;
            for (Object o : p.worldObj.getEntitiesWithinAABB(EntityPlatypus.class, p.boundingBox.expand(8, 8, 8))) {
                EntityPlatypus q = (EntityPlatypus) o;
                double d = p.getDistanceSqToEntity(q);
                if (q != p && ready(q) && d < nearest) {
                    nearest = d;
                    other = q;
                }
            }
            return other != null;
        }

        @Override
        public void startExecuting() {
            began = p.ticksExisted;
        }

        @Override
        public boolean continueExecuting() {
            return ready(p) && ready(other) && p.ticksExisted - began < 600;
        }

        @Override
        protected void tick() {
            p.getLookHelper()
                .setLookPositionWithEntity(other, 10, 10);
            p.getNavigator()
                .tryMoveToEntityLiving(other, 1);
            if (!committing && p.ticksExisted - began >= 60
                && p.getDistanceSqToEntity(other) < 9
                && p.getEntitySenses()
                    .canSee(other)) {
                committing = true;
                try {
                    if (!p.allowed(
                        Kind.MATE,
                        other,
                        MathHelper.floor_double(p.posX),
                        MathHelper.floor_double(p.posY),
                        MathHelper.floor_double(p.posZ),
                        null) || !ready(p) || !ready(other)) {
                        began = p.ticksExisted;
                        return;
                    }
                    p.setHasEgg(true);
                    EntityPlayer breeder = p.func_146083_cb() == null ? other.func_146083_cb() : p.func_146083_cb();
                    if (breeder != null) breeder.triggerAchievement(net.minecraft.stats.StatList.field_151186_x);
                    p.resetInLove();
                    other.resetInLove();
                    p.setGrowingAge(6000);
                    other.setGrowingAge(6000);
                    p.getNavigator()
                        .clearPathEntity();
                    other.getNavigator()
                        .clearPathEntity();
                    if (p.worldObj.getGameRules()
                        .getGameRuleBooleanValue("doMobLoot"))
                        p.worldObj.spawnEntityInWorld(
                            new EntityXPOrb(
                                p.worldObj,
                                p.posX,
                                p.posY,
                                p.posZ,
                                p.getRNG()
                                    .nextInt(7) + 1));
                    p.trace("MATE");
                } finally {
                    committing = false;
                }
            }
        }

        @Override
        public void resetTask() {
            super.resetTask();
            other = null;
            retry = p.ticksExisted + 20;
        }
    }

    public static final class Lay extends Goal {

        private int x, y, z, retry;
        private boolean found;

        public Lay(EntityPlatypus p) {
            super(p);
        }

        @Override
        public boolean shouldExecute() {
            if (p.isNoAI() || !p.hasEgg() || p.isInWater() || p.ticksExisted < retry) return false;
            retry = p.ticksExisted + 40;
            found = false;
            int cx = MathHelper.floor_double(p.posX), cy = MathHelper.floor_double(p.posY),
                cz = MathHelper.floor_double(p.posZ);
            // Nearest loaded candidate first; bounded volume, and full-body path validity before choosing.
            for (int radius = 0; radius <= 16 && !found; radius++) for (int dx = -radius; dx <= radius && !found; dx++)
                for (int dz = -radius; dz <= radius && !found; dz++)
                    if (Math.abs(dx) == radius || Math.abs(dz) == radius) for (int dy = -3; dy <= 3 && !found; dy++) {
                        int tx = cx + dx, ty = cy + dy, tz = cz + dz;
                        if (p.worldObj.blockExists(tx, ty, tz) && p.worldObj.isAirBlock(tx, ty, tz)
                            && PlatypusRegistry.isEggHabitat(p.worldObj, tx, ty - 1, tz)
                            && clear(tx, ty, tz)) {
                            PathEntity path = p.getNavigator()
                                .getPathToXYZ(tx + .5, ty, tz + .5);
                            if (path != null) {
                                x = tx;
                                y = ty;
                                z = tz;
                                found = p.getNavigator()
                                    .setPath(path, 1);
                            }
                        }
                    }
            return found;
        }

        @Override
        public boolean continueExecuting() {
            return !p.isNoAI() && p.hasEgg()
                && found
                && p.worldObj.isAirBlock(x, y, z)
                && PlatypusRegistry.isEggHabitat(p.worldObj, x, y - 1, z);
        }

        @Override
        protected void tick() {
            if (p.isInWater()) return;
            if (p.getDistanceSq(x + .5, y, z + .5) < (p.width + .5) * (p.width + .5)) {
                if (BlockPlatypusEgg.lay(
                    p,
                    x,
                    y,
                    z,
                    1 + p.getRNG()
                        .nextInt(3))) {
                    p.setHasEgg(false);
                    p.setDigging(false);
                    p.func_146082_f(null);
                    found = false;
                    p.trace("LAY");
                } else {
                    found = false;
                    retry = p.ticksExisted + 40;
                }
            } else if (p.getNavigator()
                .noPath()
                && !p.getNavigator()
                    .tryMoveToXYZ(x + .5, y, z + .5, 1))
                found = false;
        }
    }

    public static final class Food extends Goal {

        private EntityItem target;
        private int retry;

        public Food(EntityPlatypus p) {
            super(p);
        }

        @Override
        public boolean shouldExecute() {
            if (p.isNoAI() || p.isSensing() || p.isInLove() || p.hasEgg() || p.ticksExisted < retry) return false;
            retry = p.ticksExisted + 40;
            target = null;
            double nearest = 225;
            for (Object o : p.worldObj.getEntitiesWithinAABB(EntityItem.class, p.boundingBox.expand(15, 15, 15))) {
                EntityItem item = (EntityItem) o;
                double d = p.getDistanceSqToEntity(item);
                if (!item.isDead && d < nearest
                    && PlatypusRegistry.isFood(item.getEntityItem())
                    && p.getEntitySenses()
                        .canSee(item)) {
                    target = item;
                    nearest = d;
                }
            }
            return target != null;
        }

        @Override
        public boolean continueExecuting() {
            return target != null && !target.isDead
                && !p.isNoAI()
                && !p.isSensing()
                && !p.isInLove()
                && !p.hasEgg()
                && PlatypusRegistry.isFood(target.getEntityItem())
                && p.getDistanceSqToEntity(target) < 225;
        }

        @Override
        protected void tick() {
            if (p.getDistanceSqToEntity(target) < 2) {
                p.getNavigator()
                    .clearPathEntity();
                p.eatDropped(target);
                target = null;
            } else p.getNavigator()
                .tryMoveToEntityLiving(target, 1);
        }
    }

    public static final class Dig extends Goal {

        private int x, y, z, retry, started;
        private boolean found;

        public Dig(EntityPlatypus p) {
            super(p);
        }

        private boolean valid() {
            return p.worldObj.blockExists(x, y, z) && PlatypusRegistry.isDiggable(p.worldObj, x, y, z)
                && water(x, y + 1, z);
        }

        @Override
        public boolean shouldExecute() {
            if (p.isNoAI() || !p.isSensing()
                || p.hasEgg()
                || p.isInLove()
                || p.getAITarget() != null
                || p.ticksExisted < retry) return false;
            retry = p.ticksExisted + 40
                + p.getRNG()
                    .nextInt(40);
            found = false;
            int cx = MathHelper.floor_double(p.posX), cy = MathHelper.floor_double(p.posY),
                cz = MathHelper.floor_double(p.posZ);
            for (int i = 0; i < 15 && !found; i++) {
                int tx = cx + p.getRNG()
                    .nextInt(15) - 7, tz = cz
                        + p.getRNG()
                            .nextInt(15)
                        - 7,
                    ty = cy + (p.isInWater() ? 0 : 3);
                for (int scan = 0; scan < 64 && ty > 1
                    && p.worldObj.blockExists(tx, ty, tz)
                    && (water(tx, ty, tz) || p.worldObj.isAirBlock(tx, ty, tz)); scan++) ty--;
                if (PlatypusRegistry.isDiggable(p.worldObj, tx, ty, tz) && water(tx, ty + 1, tz)
                    && clear(tx, ty + 1, tz)) {
                    PathEntity path = p.getNavigator()
                        .getPathToXYZ(tx + .5, ty + 1, tz + .5);
                    if (path != null) {
                        x = tx;
                        y = ty;
                        z = tz;
                        found = p.getNavigator()
                            .setPath(path, 1);
                    }
                }
            }
            return found;
        }

        @Override
        public void startExecuting() {
            started = p.ticksExisted;
        }

        @Override
        public boolean continueExecuting() {
            return found && !p.isNoAI()
                && p.isSensing()
                && !p.hasEgg()
                && !p.isInLove()
                && p.getAITarget() == null
                && valid()
                && p.ticksExisted - started < 2400;
        }

        @Override
        protected void tick() {
            double d = p.getDistanceSq(x + .5, y + 1.5, z + .5);
            if (d < 2 && p.isInWater()
                && p.worldObj.rayTraceBlocks(
                    Vec3.createVectorHelper(p.posX, p.posY + .1, p.posZ),
                    Vec3.createVectorHelper(x + .5, y + 1.05, z + .5)) == null) {
                p.getNavigator()
                    .clearPathEntity();
                p.motionY -= .01;
                p.advanceDig(x, y, z);
            } else {
                p.setDigging(false);
                if (p.getNavigator()
                    .noPath()
                    && !p.getNavigator()
                        .tryMoveToXYZ(x + .5, y + 1, z + .5, 1))
                    found = false;
            }
        }

        @Override
        public void resetTask() {
            super.resetTask();
            p.setDigging(false);
            found = false;
            retry = p.ticksExisted + 40;
        }
    }

    public static final class Wander extends Goal {

        private final boolean wet;
        private Vec3 target;

        public Wander(EntityPlatypus p, boolean wet) {
            super(p);
            this.wet = wet;
        }

        @Override
        public boolean shouldExecute() {
            if (p.isNoAI() || p.isInWater() != wet
                || p.isSensing()
                || p.hasEgg()
                || p.isInLove()
                || p.getRNG()
                    .nextInt(wet ? 30 : 60) != 0)
                return false;
            int cx = MathHelper.floor_double(p.posX), cy = MathHelper.floor_double(p.posY),
                cz = MathHelper.floor_double(p.posZ);
            target = null;
            for (int i = 0; i < 10 && target == null; i++) {
                int x = cx + p.getRNG()
                    .nextInt(21) - 10, y = cy
                        + p.getRNG()
                            .nextInt(15)
                        - 7,
                    z = cz + p.getRNG()
                        .nextInt(21) - 10;
                if (water(x, y, z) == wet && clear(x, y, z)) target = Vec3.createVectorHelper(x + .5, y, z + .5);
            }
            return target != null;
        }

        @Override
        public void startExecuting() {
            move(target, 1);
        }

        @Override
        public boolean continueExecuting() {
            return !p.isNoAI() && !p.isSensing()
                && !p.hasEgg()
                && !p.isInLove()
                && !p.getNavigator()
                    .noPath();
        }

        @Override
        protected void tick() {}
    }

    private PlatypusGoals() {}
}
