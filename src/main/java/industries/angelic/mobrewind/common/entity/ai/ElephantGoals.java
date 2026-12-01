/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.EnumSet;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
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

import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.compat.modern.goal.FloatGoal;
import industries.angelic.behavioral.compat.modern.goal.PanicGoal;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.api.elephant.ElephantRegistry;
import industries.angelic.mobrewind.common.entity.EntityElephant;
import industries.angelic.mobrewind.common.entity.StraddlerLiquids;
import industries.angelic.mobrewind.common.item.ModItems;

public final class ElephantGoals {

    /** Float with the torso immersed, instead of treating an elephant like a half-block-tall mob. */
    public static final class Swim extends FloatGoal<EntityElephant> {

        public Swim(String path, NavProfile nav) {
            super(path, nav);
        }

        public static double targetDepth(float height) {
            return height * .7;
        }

        @Override
        public boolean canUse() {
            return mob.isInWater() && StraddlerLiquids.depth(mob, Material.water) > targetDepth(mob.height)
                || mob.handleLavaMovement();
        }
    }

    public static final class VillagerRide extends ModernGoal<EntityElephant> {

        private int nextPath;

        public VillagerRide(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !mob.isSitting() && (mob.riddenByEntity instanceof net.minecraft.entity.passive.EntityVillager
                || industries.angelic.mobrewind.api.elephant.ElephantTraderRegistry.provider(mob.riddenByEntity)
                    != null);
        }

        @Override
        public void tick() {
            if (mob.ticksExisted < nextPath || !(mob.riddenByEntity instanceof net.minecraft.entity.EntityLiving))
                return;
            nextPath = mob.ticksExisted + 10;
            net.minecraft.pathfinding.PathEntity path = ((net.minecraft.entity.EntityLiving) mob.riddenByEntity)
                .getNavigator()
                .getPath();
            if (path == null || path.isFinished()) {
                navigation().stop();
                return;
            }
            net.minecraft.pathfinding.PathPoint goal = path.getFinalPathPoint();
            if (goal != null) navigation().moveTo(goal.xCoord + .5, goal.yCoord, goal.zCoord + .5, 1.6);
        }

        @Override
        public void stop() {
            navigation().stop();
        }
    }

    public static final class Panic extends PanicGoal<EntityElephant> {

        public Panic(String path, NavProfile nav) {
            super(path, nav, 1);
        }

        @Override
        public boolean canUse() {
            return mob.riddenByEntity == null && !mob.isSitting()
                && (mob.panicTicks > 0 || mob.isBurning())
                && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return mob.riddenByEntity == null && !mob.isSitting() && super.canContinueToUse();
        }
    }

    public static final class Melee extends ModernGoal<EntityElephant> {

        private int pathDelay, attackDelay;

        public Melee(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return mob.available() && mob.getAttackTarget() != null
                && mob.getAttackTarget()
                    .isEntityAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return !mob.isSitting() && mob.riddenByEntity == null
                && mob.panicTicks == 0
                && mob.getAttackTarget() != null
                && mob.getAttackTarget()
                    .isEntityAlive();
        }

        @Override
        public void stop() {
            navigation().stop();
        }

        @Override
        public void tick() {
            EntityLivingBase target = mob.getAttackTarget();
            if (target == null) return;
            if (--pathDelay <= 0) {
                pathDelay = 10;
                navigation().moveTo(target, 1);
            }
            if (--attackDelay <= 0 && mob.getDistanceSqToEntity(target) < mob.width * mob.width * 4 + target.width) {
                attackDelay = 20;
                mob.attackEntityAsMob(target);
            }
        }
    }

    public static final class Tempt extends ModernGoal<EntityElephant> {

        private EntityPlayer player;
        private int pathDelay;

        public Tempt(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.wantsFood()) return false;
            player = mob.worldObj.getClosestPlayerToEntity(mob, 10);
            return player != null && ElephantRegistry.isBlossom(player.getCurrentEquippedItem());
        }

        @Override
        public boolean canContinueToUse() {
            return mob.wantsFood() && player != null
                && player.isEntityAlive()
                && mob.getDistanceSqToEntity(player) < 100
                && ElephantRegistry.isBlossom(player.getCurrentEquippedItem());
        }

        @Override
        public void tick() {
            if (player == null) return;
            lookControl().setLookAt(player, 10, 30);
            if (mob.getDistanceSqToEntity(player) < 6.25) navigation().stop();
            else if (--pathDelay <= 0) {
                pathDelay = 10;
                navigation().moveTo(player, 1);
            }
        }

        @Override
        public void stop() {
            player = null;
            navigation().stop();
        }
    }

    public static final class Food extends ModernGoal<EntityElephant> {

        private EntityItem target;
        private int time, pathDelay;

        public Food(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!mob.wantsFood() || mob.worldObj.getTotalWorldTime() % 10 != 0 && random().nextInt(10) != 0)
                return false;
            double nearest = Double.MAX_VALUE;
            target = null;
            for (Object o : mob.worldObj.getEntitiesWithinAABB(EntityItem.class, mob.boundingBox.expand(9, 9, 9))) {
                EntityItem item = (EntityItem) o;
                if (!item.isDead && mob.canTargetItem(item.getEntityItem())
                    && mob.getEntitySenses()
                        .canSee(item)
                    && mob.getDistanceSqToEntity(item) < nearest) {
                    nearest = mob.getDistanceSqToEntity(item);
                    target = item;
                }
            }
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.wantsFood() && target != null
                && !target.isDead
                && time < 400
                && mob.canTargetItem(target.getEntityItem())
                && mob.getDistanceSqToEntity(target) < 400;
        }

        @Override
        public void start() {
            mob.aiItemFlag = true;
            time = pathDelay = 0;
        }

        @Override
        public void stop() {
            mob.aiItemFlag = false;
            target = null;
            navigation().stop();
        }

        @Override
        public void tick() {
            time++;
            if (target == null) return;
            if (mob.consumeOffering(target)) {
                stop();
                return;
            }
            if (--pathDelay <= 0) {
                pathDelay = 30 + random().nextInt(40);
                navigation().moveTo(target.posX, target.posY, target.posZ, 1);
            }
            if (mob.onGround && mob.getEntitySenses()
                .canSee(target)) moveControl().setWantedPosition(target.posX, target.posY, target.posZ, 1);
        }
    }

    public static final class Caravan extends ModernGoal<EntityElephant> {

        private EntityElephant candidate;
        private double speed = .5;
        private int catchup, nextUpdate;

        public Caravan(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean free() {
            return mob.wantsFood() && !mob.aiItemFlag && !mob.isTusked();
        }

        @Override
        public boolean canUse() {
            if (!free() || mob.inCaravan()) return false;
            candidate = null;
            double nearest = Double.MAX_VALUE;
            List list = mob.worldObj.getEntitiesWithinAABB(EntityElephant.class, mob.boundingBox.expand(32, 16, 32));
            for (int stage = 0; stage < 2 && candidate == null; stage++) for (Object o : list) {
                EntityElephant head = (EntityElephant) o;
                if (head == mob || !head.isEntityAlive()
                    || head.hasCaravanTrail()
                    || !head.chainHasLeader()
                    || (stage == 0 ? !head.inCaravan() : !head.isTusked() || head.isChild())) continue;
                double distance = mob.getDistanceSqToEntity(head);
                if (distance >= 5 && distance < nearest) {
                    nearest = distance;
                    candidate = head;
                }
            }
            return candidate != null;
        }

        @Override
        public void start() {
            mob.joinCaravan(candidate);
            candidate = null;
            speed = .5;
            catchup = 0;
            nextUpdate = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return free() && mob.inCaravan()
                && mob.chainHasLeader()
                && mob.getCaravanHead()
                    .isEntityAlive();
        }

        @Override
        public void stop() {
            mob.leaveCaravan();
            navigation().stop();
            speed = .5;
        }

        @Override
        public void tick() {
            if (mob.ticksExisted < nextUpdate || !mob.inCaravan()) return;
            nextUpdate = mob.ticksExisted + 2;
            EntityElephant head = mob.getCaravanHead();
            double dx = head.posX - mob.posX, dz = head.posZ - mob.posZ, dy = head.posY - mob.posY;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance > 26) {
                if (speed <= 1) {
                    speed *= 1.2;
                    catchup = 40;
                } else if (catchup <= 0) {
                    stop();
                    return;
                }
            }
            if (catchup > 0) catchup--;
            double fraction = distance < 1E-5 ? 0 : Math.max(0, distance - 4) / distance;
            if (fraction == 0) navigation().stop();
            else navigation()
                .moveTo(mob.posX + dx * fraction, mob.posY + dy * fraction, mob.posZ + dz * fraction, speed);
        }
    }

    public static final class AvoidBee extends ModernGoal<EntityElephant> {

        private EntityLivingBase bee;
        private Vec3 destination;

        public AvoidBee(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!mob.available()) return false;
            bee = null;
            for (Object o : mob.worldObj
                .getEntitiesWithinAABB(EntityLivingBase.class, mob.boundingBox.expand(6, 3, 6))) {
                EntityLivingBase b = (EntityLivingBase) o;
                if (b.isEntityAlive() && ElephantRegistry.isBee(b)
                    && mob.getEntitySenses()
                        .canSee(b)) {
                    bee = b;
                    break;
                }
            }
            if (bee == null) return false;
            destination = RandomPos.away(mob, navProfile(), 16, 7, RandomPos.Where.LAND, bee.posX, bee.posZ);
            return destination != null && bee.getDistanceSq(destination.xCoord, destination.yCoord, destination.zCoord)
                > mob.getDistanceSqToEntity(bee);
        }

        @Override
        public void start() {
            navigation().moveTo(destination.xCoord, destination.yCoord, destination.zCoord, 1);
        }

        @Override
        public boolean canContinueToUse() {
            return mob.available() && bee != null && bee.isEntityAlive() && !navigation().isDone();
        }

        @Override
        public void tick() {
            navigation().setSpeedModifier(mob.getDistanceSqToEntity(bee) < 49 ? 1.2 : 1);
        }

        @Override
        public void stop() {
            bee = null;
            destination = null;
            navigation().stop();
        }
    }

    public static final class Forage extends ModernGoal<EntityElephant> {

        private ChunkCoordinates target;
        private int cooldown, pathDelay, time, nextUpdate;
        public int idleUpdates;

        public Forage(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean free() {
            return free(mob);
        }

        private static boolean free(EntityElephant mob) {
            return mob.wantsFood() && !mob.isChild()
                && !mob.aiItemFlag
                && mob.worldObj.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing");
        }

        @Override
        public boolean canUse() {
            if (!free() || mob.ticksExisted < cooldown) return false;
            cooldown = mob.ticksExisted + 100 + random().nextInt(200);
            int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
                z = MathHelper.floor_double(mob.posZ);
            target = null;
            for (int radius = 0; radius <= 32 && target == null; radius++)
                for (int dx = -radius; dx <= radius && target == null; dx++)
                    for (int dz = -radius; dz <= radius && target == null; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        for (int dy = -5; dy <= 5; dy++) if (mob.worldObj.blockExists(x + dx, y + dy, z + dz)
                            && ElephantRegistry.forageDrop(mob.worldObj, x + dx, y + dy, z + dz) != null) {
                                target = new ChunkCoordinates(x + dx, y + dy, z + dz);
                                break;
                            }
                    }
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return free() && target != null
                && time < 600
                && ElephantRegistry.forageDrop(mob.worldObj, target.posX, target.posY, target.posZ) != null;
        }

        @Override
        public void start() {
            idleUpdates = time = pathDelay = nextUpdate = 0;
        }

        @Override
        public void stop() {
            target = null;
            idleUpdates = 0;
            navigation().stop();
        }

        @Override
        public void tick() {
            if (target == null || mob.ticksExisted < nextUpdate) return;
            // Measured OG MoveToBlockGoal: first idle at1, break at11. This goal runs every wall tick.
            nextUpdate = mob.ticksExisted + 1;
            time++;
            double x = target.posX + .5, y = target.posY + .5, z = target.posZ + .5;
            if (Math.hypot(mob.posX - x, mob.posZ - z) < 4 && Math.abs(mob.posY - y) <= 3) {
                navigation().stop();
                mob.rotationYaw = ElephantMoveHelper.intentYaw(mob.rotationYaw, x - mob.posX, z - mob.posZ);
                mob.rotationYawHead = mob.renderYawOffset = mob.rotationYaw;
                if (y > mob.posY + 2) {
                    mob.setStanding(true);
                    mob.maxStandTime = 15;
                }
                if (mob.getAnimation() == EntityElephant.NO_ANIMATION)
                    mob.setAnimation(EntityElephant.ANIMATION_BREAKLEAVES);
                if (++idleUpdates >= 11) {
                    breakFood(mob, target);
                    stop();
                }
            } else if (--pathDelay <= 0) {
                pathDelay = 10;
                navigation().moveTo(x, Math.min(mob.posY, target.posY), z, .7);
            }
        }

        /** Breaks the forage block at {@code p} for the elephant within reach of it, as its goal does there. */
        public static boolean breakFood(EntityElephant mob, ChunkCoordinates p) {
            if (!free(mob) || !(mob.worldObj instanceof WorldServer)
                || Math.hypot(mob.posX - p.posX - .5, mob.posZ - p.posZ - .5) >= 4
                || Math.abs(mob.posY - p.posY - .5) > 3) return false;
            Block block = mob.worldObj.getBlock(p.posX, p.posY, p.posZ);
            int meta = mob.worldObj.getBlockMetadata(p.posX, p.posY, p.posZ);
            ItemStack drop = ElephantRegistry.forageDrop(mob.worldObj, p.posX, p.posY, p.posZ);
            if (drop == null || mob.worldObj.getTileEntity(p.posX, p.posY, p.posZ) != null) return false;
            net.minecraft.util.MovingObjectPosition ray = mob.worldObj.rayTraceBlocks(
                Vec3.createVectorHelper(mob.posX, mob.posY + mob.height * .6, mob.posZ),
                Vec3.createVectorHelper(p.posX + .5, p.posY + .5, p.posZ + .5));
            if (ray != null && (ray.blockX != p.posX || ray.blockY != p.posY || ray.blockZ != p.posZ)) return false;
            if (MinecraftForge.EVENT_BUS.post(
                new BlockEvent.BreakEvent(
                    p.posX,
                    p.posY,
                    p.posZ,
                    mob.worldObj,
                    block,
                    meta,
                    FakePlayerFactory.getMinecraft((WorldServer) mob.worldObj))))
                return false;
            if (!free(mob) || mob.worldObj.getBlock(p.posX, p.posY, p.posZ) != block
                || mob.worldObj.getBlockMetadata(p.posX, p.posY, p.posZ) != meta) return false;
            boolean acacia = ElephantRegistry.isAcacia(mob.worldObj, p.posX, p.posY, p.posZ);
            if (!mob.worldObj.setBlockToAir(p.posX, p.posY, p.posZ)) return false;
            EntityItem item = new EntityItem(mob.worldObj, p.posX + .5, p.posY + .5, p.posZ + .5, drop.copy());
            item.delayBeforeCanPickup = 10;
            if (!mob.worldObj.spawnEntityInWorld(item)) {
                mob.worldObj.setBlock(p.posX, p.posY, p.posZ, block, meta, 3);
                return false;
            }
            if (acacia && mob.getRNG()
                .nextInt(30) == 0) mob.queueReturn(new ItemStack(ModItems.ACACIA_BLOSSOM));
            mob.trace("FORAGE");
            return true;
        }
    }

    private ElephantGoals() {}
}
