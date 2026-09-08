/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.api.elephant.ElephantRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityElephant;
import org.fentanylsolutions.mobrewind.common.entity.StraddlerLiquids;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

public final class ElephantGoals {

    /** Float with the torso immersed, instead of treating an elephant like a half-block-tall mob. */
    public static final class Swim extends net.minecraft.entity.ai.EntityAISwimming {

        private final EntityElephant elephant;

        public Swim(EntityElephant elephant) {
            super(elephant);
            this.elephant = elephant;
        }

        public static double targetDepth(float height) {
            return height * .7;
        }

        @Override
        public boolean shouldExecute() {
            return elephant.isInWater()
                && StraddlerLiquids.depth(elephant, Material.water) > targetDepth(elephant.height)
                || elephant.handleLavaMovement();
        }
    }

    public static final class VillagerRide extends EntityAIBase {

        private final EntityElephant e;
        private int nextPath;

        public VillagerRide(EntityElephant e) {
            this.e = e;
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            return !e.isSitting() && (e.riddenByEntity instanceof net.minecraft.entity.passive.EntityVillager
                || org.fentanylsolutions.mobrewind.api.elephant.ElephantTraderRegistry.provider(e.riddenByEntity)
                    != null);
        }

        public void updateTask() {
            if (e.ticksExisted < nextPath || !(e.riddenByEntity instanceof net.minecraft.entity.EntityLiving)) return;
            nextPath = e.ticksExisted + 10;
            net.minecraft.pathfinding.PathEntity path = ((net.minecraft.entity.EntityLiving) e.riddenByEntity)
                .getNavigator()
                .getPath();
            if (path == null || path.isFinished()) {
                e.stopMoving();
                return;
            }
            net.minecraft.pathfinding.PathPoint goal = path.getFinalPathPoint();
            if (goal != null) e.getNavigator()
                .tryMoveToXYZ(goal.xCoord + .5, goal.yCoord, goal.zCoord + .5, 1.6);
        }

        public void resetTask() {
            e.stopMoving();
        }
    }

    public static final class Panic extends EntityAIPanic {

        private final EntityElephant e;

        public Panic(EntityElephant e) {
            super(e, 1);
            this.e = e;
        }

        public boolean shouldExecute() {
            return e.riddenByEntity == null && !e.isSitting()
                && (e.panicTicks > 0 || e.isBurning())
                && super.shouldExecute();
        }

        public boolean continueExecuting() {
            return e.riddenByEntity == null && !e.isSitting() && super.continueExecuting();
        }
    }

    public static final class Melee extends EntityAIBase {

        private final EntityElephant e;
        private int pathDelay, attackDelay;

        public Melee(EntityElephant e) {
            this.e = e;
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            return e.available() && e.getAttackTarget() != null
                && e.getAttackTarget()
                    .isEntityAlive();
        }

        public boolean continueExecuting() {
            return !e.isSitting() && e.riddenByEntity == null
                && e.panicTicks == 0
                && e.getAttackTarget() != null
                && e.getAttackTarget()
                    .isEntityAlive();
        }

        public void resetTask() {
            e.stopMoving();
        }

        public void updateTask() {
            EntityLivingBase target = e.getAttackTarget();
            if (target == null) return;
            if (--pathDelay <= 0) {
                pathDelay = 10;
                e.getNavigator()
                    .tryMoveToEntityLiving(target, 1);
            }
            if (--attackDelay <= 0 && e.getDistanceSqToEntity(target) < e.width * e.width * 4 + target.width) {
                attackDelay = 20;
                e.attackEntityAsMob(target);
            }
        }
    }

    public static final class Tempt extends EntityAIBase {

        private final EntityElephant e;
        private EntityPlayer player;
        private int pathDelay;

        public Tempt(EntityElephant e) {
            this.e = e;
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (!e.wantsFood()) return false;
            player = e.worldObj.getClosestPlayerToEntity(e, 10);
            return player != null && ElephantRegistry.isBlossom(player.getCurrentEquippedItem());
        }

        public boolean continueExecuting() {
            return e.wantsFood() && player != null
                && player.isEntityAlive()
                && e.getDistanceSqToEntity(player) < 100
                && ElephantRegistry.isBlossom(player.getCurrentEquippedItem());
        }

        public void updateTask() {
            if (player == null) return;
            e.getLookHelper()
                .setLookPositionWithEntity(player, 10, 30);
            if (e.getDistanceSqToEntity(player) < 6.25) e.stopMoving();
            else if (--pathDelay <= 0) {
                pathDelay = 10;
                e.getNavigator()
                    .tryMoveToEntityLiving(player, 1);
            }
        }

        public void resetTask() {
            player = null;
            e.stopMoving();
        }
    }

    public static final class Food extends EntityAIBase {

        private final EntityElephant e;
        private EntityItem target;
        private int time, pathDelay;

        public Food(EntityElephant e) {
            this.e = e;
            setMutexBits(3);
        }

        public boolean shouldExecute() {
            if (!e.wantsFood() || e.worldObj.getTotalWorldTime() % 10 != 0 && e.getRNG()
                .nextInt(10) != 0) return false;
            double nearest = Double.MAX_VALUE;
            target = null;
            for (Object o : e.worldObj.getEntitiesWithinAABB(EntityItem.class, e.boundingBox.expand(9, 9, 9))) {
                EntityItem item = (EntityItem) o;
                if (!item.isDead && e.canTargetItem(item.getEntityItem())
                    && e.getEntitySenses()
                        .canSee(item)
                    && e.getDistanceSqToEntity(item) < nearest) {
                    nearest = e.getDistanceSqToEntity(item);
                    target = item;
                }
            }
            return target != null;
        }

        public boolean continueExecuting() {
            return e.wantsFood() && target != null
                && !target.isDead
                && time < 400
                && e.canTargetItem(target.getEntityItem())
                && e.getDistanceSqToEntity(target) < 400;
        }

        public void startExecuting() {
            e.aiItemFlag = true;
            time = pathDelay = 0;
        }

        public void resetTask() {
            e.aiItemFlag = false;
            target = null;
            e.stopMoving();
        }

        public void updateTask() {
            time++;
            if (target == null) return;
            if (e.consumeOffering(target)) {
                resetTask();
                return;
            }
            if (--pathDelay <= 0) {
                pathDelay = 30 + e.getRNG()
                    .nextInt(40);
                e.getNavigator()
                    .tryMoveToXYZ(target.posX, target.posY, target.posZ, 1);
            }
            if (e.onGround && e.getEntitySenses()
                .canSee(target))
                e.getMoveHelper()
                    .setMoveTo(target.posX, target.posY, target.posZ, 1);
        }
    }

    public static final class Caravan extends EntityAIBase {

        private final EntityElephant e;
        private EntityElephant candidate;
        private double speed = .5;
        private int catchup, nextUpdate;

        public Caravan(EntityElephant e) {
            this.e = e;
            setMutexBits(1);
        }

        private boolean free() {
            return e.wantsFood() && !e.aiItemFlag && !e.isTusked();
        }

        public boolean shouldExecute() {
            if (!free() || e.inCaravan()) return false;
            candidate = null;
            double nearest = Double.MAX_VALUE;
            List list = e.worldObj.getEntitiesWithinAABB(EntityElephant.class, e.boundingBox.expand(32, 16, 32));
            for (int stage = 0; stage < 2 && candidate == null; stage++) for (Object o : list) {
                EntityElephant head = (EntityElephant) o;
                if (head == e || !head.isEntityAlive()
                    || head.hasCaravanTrail()
                    || !head.chainHasLeader()
                    || (stage == 0 ? !head.inCaravan() : !head.isTusked() || head.isChild())) continue;
                double distance = e.getDistanceSqToEntity(head);
                if (distance >= 5 && distance < nearest) {
                    nearest = distance;
                    candidate = head;
                }
            }
            return candidate != null;
        }

        public void startExecuting() {
            e.joinCaravan(candidate);
            candidate = null;
            speed = .5;
            catchup = 0;
            nextUpdate = 0;
        }

        public boolean continueExecuting() {
            return free() && e.inCaravan()
                && e.chainHasLeader()
                && e.getCaravanHead()
                    .isEntityAlive();
        }

        public void resetTask() {
            e.leaveCaravan();
            e.stopMoving();
            speed = .5;
        }

        public void updateTask() {
            if (e.ticksExisted < nextUpdate || !e.inCaravan()) return;
            nextUpdate = e.ticksExisted + 2;
            EntityElephant head = e.getCaravanHead();
            double dx = head.posX - e.posX, dz = head.posZ - e.posZ, dy = head.posY - e.posY;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance > 26) {
                if (speed <= 1) {
                    speed *= 1.2;
                    catchup = 40;
                } else if (catchup <= 0) {
                    resetTask();
                    return;
                }
            }
            if (catchup > 0) catchup--;
            double fraction = distance < 1E-5 ? 0 : Math.max(0, distance - 4) / distance;
            if (fraction == 0) e.stopMoving();
            else e.getNavigator()
                .tryMoveToXYZ(e.posX + dx * fraction, e.posY + dy * fraction, e.posZ + dz * fraction, speed);
        }
    }

    public static final class AvoidBee extends EntityAIBase {

        private final EntityElephant e;
        private EntityLivingBase bee;
        private Vec3 destination;

        public AvoidBee(EntityElephant e) {
            this.e = e;
            setMutexBits(1);
        }

        public boolean shouldExecute() {
            if (!e.available()) return false;
            bee = null;
            for (Object o : e.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, e.boundingBox.expand(6, 3, 6))) {
                EntityLivingBase b = (EntityLivingBase) o;
                if (b.isEntityAlive() && ElephantRegistry.isBee(b)
                    && e.getEntitySenses()
                        .canSee(b)) {
                    bee = b;
                    break;
                }
            }
            if (bee == null) return false;
            destination = RandomPositionGenerator
                .findRandomTargetBlockAwayFrom(e, 16, 7, Vec3.createVectorHelper(bee.posX, bee.posY, bee.posZ));
            return destination != null && bee.getDistanceSq(destination.xCoord, destination.yCoord, destination.zCoord)
                > e.getDistanceSqToEntity(bee);
        }

        public void startExecuting() {
            e.getNavigator()
                .tryMoveToXYZ(destination.xCoord, destination.yCoord, destination.zCoord, 1);
        }

        public boolean continueExecuting() {
            return e.available() && bee != null
                && bee.isEntityAlive()
                && !e.getNavigator()
                    .noPath();
        }

        public void updateTask() {
            e.getNavigator()
                .setSpeed(e.getDistanceSqToEntity(bee) < 49 ? 1.2 : 1);
        }

        public void resetTask() {
            bee = null;
            destination = null;
            e.stopMoving();
        }
    }

    public static final class Forage extends EntityAIBase {

        private final EntityElephant e;
        private ChunkCoordinates target;
        private int cooldown, pathDelay, time, nextUpdate;
        public int idleUpdates;

        public Forage(EntityElephant e) {
            this.e = e;
            setMutexBits(3);
        }

        private boolean free() {
            return e.wantsFood() && !e.isChild()
                && !e.aiItemFlag
                && e.worldObj.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing");
        }

        public boolean shouldExecute() {
            if (!free() || e.ticksExisted < cooldown) return false;
            cooldown = e.ticksExisted + 100
                + e.getRNG()
                    .nextInt(200);
            int x = MathHelper.floor_double(e.posX), y = MathHelper.floor_double(e.posY),
                z = MathHelper.floor_double(e.posZ);
            target = null;
            for (int radius = 0; radius <= 32 && target == null; radius++)
                for (int dx = -radius; dx <= radius && target == null; dx++)
                    for (int dz = -radius; dz <= radius && target == null; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        for (int dy = -5; dy <= 5; dy++) if (e.worldObj.blockExists(x + dx, y + dy, z + dz)
                            && ElephantRegistry.forageDrop(e.worldObj, x + dx, y + dy, z + dz) != null) {
                                target = new ChunkCoordinates(x + dx, y + dy, z + dz);
                                break;
                            }
                    }
            return target != null;
        }

        public boolean continueExecuting() {
            return free() && target != null
                && time < 600
                && ElephantRegistry.forageDrop(e.worldObj, target.posX, target.posY, target.posZ) != null;
        }

        public void startExecuting() {
            idleUpdates = time = pathDelay = nextUpdate = 0;
        }

        public void resetTask() {
            target = null;
            idleUpdates = 0;
            e.stopMoving();
        }

        public void updateTask() {
            if (target == null || e.ticksExisted < nextUpdate) return;
            // Measured OG MoveToBlockGoal: first idle at1, break at11. This goal runs every wall tick.
            nextUpdate = e.ticksExisted + 1;
            time++;
            double x = target.posX + .5, y = target.posY + .5, z = target.posZ + .5;
            if (Math.hypot(e.posX - x, e.posZ - z) < 4 && Math.abs(e.posY - y) <= 3) {
                e.stopMoving();
                e.rotationYaw = ElephantMoveHelper.intentYaw(e.rotationYaw, x - e.posX, z - e.posZ);
                e.rotationYawHead = e.renderYawOffset = e.rotationYaw;
                if (y > e.posY + 2) {
                    e.setStanding(true);
                    e.maxStandTime = 15;
                }
                if (e.getAnimation() == EntityElephant.NO_ANIMATION)
                    e.setAnimation(EntityElephant.ANIMATION_BREAKLEAVES);
                if (++idleUpdates >= 11) {
                    breakFood(target);
                    resetTask();
                }
            } else if (--pathDelay <= 0) {
                pathDelay = 10;
                e.getNavigator()
                    .tryMoveToXYZ(x, Math.min(e.posY, target.posY), z, .7);
            }
        }

        public boolean breakFood(ChunkCoordinates p) {
            if (!free() || !(e.worldObj instanceof WorldServer)
                || Math.hypot(e.posX - p.posX - .5, e.posZ - p.posZ - .5) >= 4
                || Math.abs(e.posY - p.posY - .5) > 3) return false;
            Block block = e.worldObj.getBlock(p.posX, p.posY, p.posZ);
            int meta = e.worldObj.getBlockMetadata(p.posX, p.posY, p.posZ);
            ItemStack drop = ElephantRegistry.forageDrop(e.worldObj, p.posX, p.posY, p.posZ);
            if (drop == null || e.worldObj.getTileEntity(p.posX, p.posY, p.posZ) != null) return false;
            net.minecraft.util.MovingObjectPosition ray = e.worldObj.rayTraceBlocks(
                Vec3.createVectorHelper(e.posX, e.posY + e.height * .6, e.posZ),
                Vec3.createVectorHelper(p.posX + .5, p.posY + .5, p.posZ + .5));
            if (ray != null && (ray.blockX != p.posX || ray.blockY != p.posY || ray.blockZ != p.posZ)) return false;
            if (MinecraftForge.EVENT_BUS.post(
                new BlockEvent.BreakEvent(
                    p.posX,
                    p.posY,
                    p.posZ,
                    e.worldObj,
                    block,
                    meta,
                    FakePlayerFactory.getMinecraft((WorldServer) e.worldObj))))
                return false;
            if (!free() || e.worldObj.getBlock(p.posX, p.posY, p.posZ) != block
                || e.worldObj.getBlockMetadata(p.posX, p.posY, p.posZ) != meta) return false;
            boolean acacia = ElephantRegistry.isAcacia(e.worldObj, p.posX, p.posY, p.posZ);
            if (!e.worldObj.setBlockToAir(p.posX, p.posY, p.posZ)) return false;
            EntityItem item = new EntityItem(e.worldObj, p.posX + .5, p.posY + .5, p.posZ + .5, drop.copy());
            item.delayBeforeCanPickup = 10;
            if (!e.worldObj.spawnEntityInWorld(item)) {
                e.worldObj.setBlock(p.posX, p.posY, p.posZ, block, meta, 3);
                return false;
            }
            if (acacia && e.getRNG()
                .nextInt(30) == 0) e.queueReturn(new ItemStack(ModItems.ACACIA_BLOSSOM));
            e.trace("FORAGE");
            return true;
        }
    }

    private ElephantGoals() {}
}
