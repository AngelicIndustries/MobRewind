/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.mobrewind.api.shoebill.ShoebillRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityShoebill;

public final class ShoebillGoals {

    public static final class Fish extends EntityAIBase {

        private final EntityShoebill b;
        private ChunkCoordinates water;
        private int nextUpdate, navigate, cooldown;
        public int idleUpdates;

        public Fish(EntityShoebill b) {
            this.b = b;
            setMutexBits(3);
        }

        public boolean active() {
            return water != null;
        }

        public boolean shouldExecute() {
            if (b.ticksExisted < cooldown || !b.calm()
                || b.fishingCooldown != 0
                || b.hasPendingCatch()
                || b.getRNG()
                    .nextInt(20) != 0)
                return false;
            int x = MathHelper.floor_double(b.posX), y = MathHelper.floor_double(b.posY),
                z = MathHelper.floor_double(b.posZ);
            if (b.isInWater()) {
                water = new ChunkCoordinates(x, y, z);
                return true;
            }
            for (int i = 0; i < 15; i++) {
                int tx = x + b.getRNG()
                    .nextInt(32) - 16, tz = z
                        + b.getRNG()
                            .nextInt(32)
                        - 16,
                    ty = y + 3;
                if (!b.worldObj.blockExists(tx, ty, tz)) continue;
                while (ty > 1 && b.worldObj.isAirBlock(tx, ty, tz)) ty--;
                if (shoreWater(tx, ty, tz)) water = new ChunkCoordinates(tx, ty, tz);
            }
            return water != null;
        }

        private boolean shoreWater(int x, int y, int z) {
            if (b.worldObj.getBlock(x, y, z)
                .getMaterial() != Material.water) return false;
            for (int[] d : new int[][] { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } }) {
                int tx = x + d[0], tz = z + d[1];
                if (!b.worldObj.getBlock(tx, y, tz)
                    .getMaterial()
                    .isLiquid()
                    && !b.worldObj.getBlock(tx, y + 1, tz)
                        .getMaterial()
                        .isLiquid())
                    return true;
            }
            return false;
        }

        public boolean continueExecuting() {
            return water != null && b.calm() && b.fishingCooldown == 0 && !b.hasPendingCatch();
        }

        public void startExecuting() {
            idleUpdates = navigate = 0;
            nextUpdate = b.ticksExisted;
        }

        public void resetTask() {
            water = null;
            idleUpdates = navigate = 0;
            b.getNavigator()
                .clearPathEntity();
        }

        public void updateTask() {
            if (water == null || b.ticksExisted < nextUpdate) return;
            nextUpdate = b.ticksExisted + 2;
            if (b.worldObj.getBlock(water.posX, water.posY, water.posZ)
                .getMaterial() != Material.water) {
                resetTask();
                return;
            }
            double x = water.posX + .5, y = water.posY + .5, z = water.posZ + .5;
            if (b.getDistanceSq(x, y, z) <= 1) {
                navigate = 0;
                b.getNavigator()
                    .clearPathEntity();
                b.getMoveHelper()
                    .setMoveTo(b.posX, b.posY, b.posZ, 0);
                if (Math.hypot(x - b.posX, z - b.posZ) > .05)
                    b.rotationYaw = ShoebillMoveHelper.intentYaw(b.rotationYaw, x - b.posX, z - b.posZ);
                b.rotationYawHead = b.renderYawOffset = b.rotationYaw;
                idleUpdates++;
                if (idleUpdates > 25) b.setAnimation(EntityShoebill.ANIMATION_FISH);
                if (idleUpdates > 45) {
                    b.finishFishing();
                    resetTask();
                }
            } else {
                navigate++;
                b.getNavigator()
                    .tryMoveToXYZ(x, water.posY, z, 1.2);
                if (navigate > 3600) {
                    cooldown = b.ticksExisted + 100;
                    resetTask();
                }
            }
        }
    }

    public static final class Flee extends EntityAIBase {

        private final EntityShoebill b;
        private Vec3 target;
        private int time, stuck;

        public Flee(EntityShoebill b) {
            this.b = b;
            setMutexBits(1);
        }

        public boolean shouldExecute() {
            return b.isEntityAlive() && (b.isFlying() || b.revengeCooldown > 0 && (b.onGround || b.isInWater()));
        }

        public boolean continueExecuting() {
            return b.isEntityAlive() && b.isFlying();
        }

        public void startExecuting() {
            b.setFlying(true);
            target = null;
            time = stuck = 0;
        }

        public void resetTask() {
            target = null;
            b.setFlying(false);
            b.getNavigator()
                .clearPathEntity();
        }

        public void updateTask() {
            time++;
            if (b.revengeCooldown == 0 && (b.isInWater() || b.onGround && time > 15)) {
                resetTask();
                return;
            }
            if (b.revengeCooldown == 0 && target != null
                && Math.hypot(target.xCoord - b.posX, target.zCoord - b.posZ) < .9
                && b.posY >= target.yCoord
                && b.posY - target.yCoord < 1.2) {
                resetTask();
                return;
            }
            if (b.isCollidedHorizontally) stuck++;
            else stuck = 0;
            if (target != null && (b.getDistanceSq(target.xCoord, target.yCoord, target.zCoord) < 4 || stuck > 15))
                target = null;
            if (target == null) target = findTarget(b.revengeCooldown == 0);
            if (target != null) b.getNavigator()
                .tryMoveToXYZ(target.xCoord, target.yCoord, target.zCoord, 1);
            else if (b.revengeCooldown == 0 || time > 80) {
                resetTask();
            }
        }

        private Vec3 findTarget(boolean landing) {
            for (int attempt = 0; attempt < 12; attempt++) {
                double radius = 9.45 + b.getRNG()
                    .nextInt(24), angle = Math.toRadians(b.renderYawOffset)
                        + (b.getRNG()
                            .nextFloat()
                            * (b.getRNG()
                                .nextBoolean() ? 1 : -1));
                int x = MathHelper.floor_double(b.posX - radius * Math.sin(angle)),
                    z = MathHelper.floor_double(b.posZ + radius * Math.cos(angle));
                if (attempt >= 8) {
                    x = MathHelper.floor_double(b.posX) + (b.getRNG()
                        .nextInt(7) - 3);
                    z = MathHelper.floor_double(b.posZ) + (b.getRNG()
                        .nextInt(7) - 3);
                }
                int floor = ground(x, z);
                if (floor < 1) continue;
                double y = landing ? floor + .02
                    : Math.min(
                        250,
                        b.posY - floor > 8 ? floor + 4
                            + b.getRNG()
                                .nextInt(10)
                            : b.posY + 1
                                + b.getRNG()
                                    .nextInt(6));
                Vec3 point = Vec3.createVectorHelper(x + .5, y, z + .5);
                if (clearFlight(b, point)
                    && (!landing || World.doesBlockHaveSolidTopSurface(b.worldObj, x, floor - 1, z))) return point;
            }
            if (!landing) {
                Vec3 above = Vec3.createVectorHelper(b.posX, b.posY + 2, b.posZ);
                if (clearFlight(b, above)) return above;
            }
            return null;
        }

        private int ground(int x, int z) {
            if (!b.worldObj.blockExists(x, 64, z)) return -1;
            for (int y = Math.min(254, b.worldObj.getHeightValue(x, z) - 1); y >= 1; y--)
                if (b.worldObj.getBlock(x, y, z)
                    .getMaterial() != Material.leaves
                    && (World.doesBlockHaveSolidTopSurface(b.worldObj, x, y, z) || b.worldObj.getBlock(x, y, z)
                        .getMaterial() == Material.water))
                    return y + 1;
            return -1;
        }
    }

    public static boolean clearFlight(EntityShoebill b, Vec3 target) {
        double dx = target.xCoord - b.posX, dy = target.yCoord - b.posY, dz = target.zCoord - b.posZ;
        int steps = Math.max(1, (int) Math.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) * 2));
        if (steps > 160) return false;
        for (int i = 1; i <= steps; i++) {
            AxisAlignedBB box = b.boundingBox
                .getOffsetBoundingBox(dx * i / steps, dy * i / steps + .005, dz * i / steps);
            if (!b.worldObj.checkChunksExist(
                MathHelper.floor_double(box.minX),
                MathHelper.floor_double(box.minY),
                MathHelper.floor_double(box.minZ),
                MathHelper.floor_double(box.maxX),
                MathHelper.floor_double(box.maxY),
                MathHelper.floor_double(box.maxZ))
                || !b.worldObj.func_147461_a(box)
                    .isEmpty())
                return false;
        }
        return true;
    }

    public static final class Melee extends EntityAIBase {

        private final EntityShoebill b;
        private int cooldown, repath;

        public Melee(EntityShoebill b) {
            this.b = b;
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            return !b.isFlying() && b.revengeCooldown == 0
                && b.getAttackTarget() != null
                && b.getAttackTarget()
                    .isEntityAlive();
        }

        public boolean continueExecuting() {
            return shouldExecute();
        }

        public void resetTask() {
            b.getNavigator()
                .clearPathEntity();
        }

        public void updateTask() {
            EntityLivingBase target = b.getAttackTarget();
            b.getLookHelper()
                .setLookPositionWithEntity(target, 30, b.getVerticalFaceSpeed());
            if (--repath <= 0) {
                b.getNavigator()
                    .tryMoveToEntityLiving(target, 1.2);
                repath = 4 + b.getRNG()
                    .nextInt(7);
            }
            if (cooldown > 0) cooldown--;
            if (cooldown == 0 && b.canStrike(target)) {
                b.attackEntityAsMob(target);
                cooldown = 20;
            }
        }
    }

    public static final class Food extends EntityAIBase {

        private final EntityShoebill b;
        private EntityItem food;
        private int search;

        public Food(EntityShoebill b) {
            this.b = b;
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (!b.wantsFood() || b.ticksExisted < search) return false;
            search = b.ticksExisted + 10;
            List<EntityItem> items = b.worldObj.getEntitiesWithinAABB(EntityItem.class, b.boundingBox.expand(9, 9, 9));
            items.sort((a, c) -> Double.compare(b.getDistanceSqToEntity(a), b.getDistanceSqToEntity(c)));
            for (EntityItem item : items)
                if (!item.isDead && b.canTargetItem(item.getEntityItem()) && b.canEntityBeSeen(item)) {
                    food = item;
                    return true;
                }
            return false;
        }

        public boolean continueExecuting() {
            return b.wantsFood() && food != null
                && !food.isDead
                && b.canTargetItem(food.getEntityItem())
                && b.getDistanceSqToEntity(food) < 256
                && b.canEntityBeSeen(food);
        }

        public void resetTask() {
            food = null;
            b.getNavigator()
                .clearPathEntity();
        }

        public void updateTask() {
            if (b.ticksExisted % 10 == 0) b.getNavigator()
                .tryMoveToXYZ(food.posX, food.posY, food.posZ, 1);
            b.getLookHelper()
                .setLookPosition(food.posX, food.posY, food.posZ, 30, 30);
            b.consumeOffering(food);
        }
    }

    public static final class Tempt extends EntityAIBase {

        private final EntityShoebill b;
        private EntityPlayer player;
        private int retry;

        public Tempt(EntityShoebill b) {
            this.b = b;
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (!b.calm() || b.ticksExisted < retry) return false;
            player = b.worldObj.getClosestPlayerToEntity(b, 10);
            return player != null && ShoebillRegistry.isFood(player.getHeldItem());
        }

        public boolean continueExecuting() {
            return b.calm() && player != null
                && player.isEntityAlive()
                && b.getDistanceSqToEntity(player) < 100
                && ShoebillRegistry.isFood(player.getHeldItem());
        }

        public void resetTask() {
            player = null;
            retry = b.ticksExisted + 100;
            b.getNavigator()
                .clearPathEntity();
        }

        public void updateTask() {
            b.getLookHelper()
                .setLookPositionWithEntity(player, 30, 30);
            if (b.getDistanceSqToEntity(player) < 6.25) b.getNavigator()
                .clearPathEntity();
            else b.getNavigator()
                .tryMoveToEntityLiving(player, 1.1);
        }
    }

    public static final class Prey extends EntityAIBase {

        private final EntityShoebill b;
        private EntityLivingBase target;
        private int search;

        public Prey(EntityShoebill b) {
            this.b = b;
            setMutexBits(1);
        }

        public boolean shouldExecute() {
            if (!b.calm() || b.ticksExisted < search) return false;
            search = b.ticksExisted + 3;
            boolean fish = b.getRNG()
                .nextInt(10) == 0,
                reptile = b.getRNG()
                    .nextInt(14) == 0,
                terrapin = b.getRNG()
                    .nextInt(34) == 0;
            if (!fish && !reptile && !terrapin) return false;
            double range = b.getEntityAttribute(SharedMonsterAttributes.followRange)
                .getAttributeValue();
            int best = 4;
            double distance = Double.MAX_VALUE;
            for (Object o : b.worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, b.boundingBox.expand(range, range, range))) {
                EntityLivingBase e = (EntityLivingBase) o;
                int rank = ShoebillRegistry.preyRank(e);
                double d = b.getDistanceSqToEntity(e);
                if (e == b || !e.isEntityAlive()
                    || rank == 0
                    || rank == 1 && !fish
                    || rank == 2 && !reptile
                    || rank == 3 && !terrapin
                    || d > range * range
                    || rank == 2 && Math.abs(e.posY - b.posY) > 4
                    || !b.canEntityBeSeen(e)) continue;
                if (rank < best || rank == best && d < distance) {
                    best = rank;
                    distance = d;
                    target = e;
                }
            }
            return target != null;
        }

        public void startExecuting() {
            b.setAttackTarget(target);
        }

        public boolean continueExecuting() {
            return b.revengeCooldown == 0 && !b.isFlying()
                && target != null
                && target.isEntityAlive()
                && b.getAttackTarget() == target
                && b.getDistanceSqToEntity(target) < 256;
        }

        public void resetTask() {
            if (b.getAttackTarget() == target) b.setAttackTarget(null);
            target = null;
        }
    }

    private ShoebillGoals() {}
}
