/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import org.fentanylsolutions.mobrewind.api.raccoon.RaccoonLootEvent;
import org.fentanylsolutions.mobrewind.api.raccoon.RaccoonRegistry;
import org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.eventhandler.Event;

public final class RaccoonGoals {

    private static final int[][] DIRECTIONS = { { 0, -1 }, { 0, 1 }, { -1, 0 }, { 1, 0 } };

    public static final class Wash extends EntityAIBase {

        private final EntityRaccoon mob;
        private ChunkCoordinates water, land;
        private int washTime, elapsed;
        private boolean avoidingWater;
        private net.minecraft.pathfinding.PathEntity approach;

        public Wash(EntityRaccoon mob) {
            this.mob = mob;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!mob.free() || mob.isInLove()
                || mob.isInWater()
                || !RaccoonRegistry.isFood(mob.getHeldItem())
                || mob.lookForWaterBeforeEatingTimer <= 0) return false;
            water = null;
            land = null;
            avoidingWater = mob.getNavigator()
                .getAvoidsWater();
            mob.getNavigator()
                .setAvoidsWater(true);
            for (int i = 0; i < 15; i++) {
                int x = MathHelper.floor_double(mob.posX) + mob.getRNG()
                    .nextInt(32) - 16;
                int z = MathHelper.floor_double(mob.posZ) + mob.getRNG()
                    .nextInt(32) - 16;
                int y = Math.min(254, MathHelper.floor_double(mob.posY) + 3);
                if (!mob.worldObj.blockExists(x, y, z)) continue;
                while (y > 0 && mob.worldObj.isAirBlock(x, y, z)) y--;
                ChunkCoordinates shore = landAt(x, y, z);
                net.minecraft.pathfinding.PathEntity path = shore == null ? null
                    : mob.getNavigator()
                        .getPathToXYZ(
                            shore.posX + .5,
                            mob.worldObj.getBlock(shore.posX, shore.posY, shore.posZ)
                                .getMaterial()
                                .blocksMovement() ? shore.posY + 1 : shore.posY,
                            shore.posZ + .5);
                net.minecraft.pathfinding.PathPoint end = path == null ? null : path.getFinalPathPoint();
                if (end != null && Math.abs(end.xCoord - shore.posX) <= 1 && Math.abs(end.zCoord - shore.posZ) <= 1) {
                    water = new ChunkCoordinates(x, y, z);
                    land = shore;
                    approach = path;
                }
            }
            if (water == null) mob.getNavigator()
                .setAvoidsWater(avoidingWater);
            return water != null;
        }

        private ChunkCoordinates landAt(int x, int y, int z) {
            if (mob.worldObj.getBlock(x, y, z)
                .getMaterial() != Material.water) return null;
            for (int[] d : DIRECTIONS) {
                int lx = x + d[0], lz = z + d[1];
                if (!mob.worldObj.blockExists(lx, y, lz)) continue;
                if (!mob.worldObj.getBlock(lx, y, lz)
                    .getMaterial()
                    .isLiquid()
                    && !mob.worldObj.getBlock(lx, y + 1, lz)
                        .getMaterial()
                        .isLiquid())
                    return new ChunkCoordinates(lx, y, lz);
            }
            return null;
        }

        @Override
        public void startExecuting() {
            mob.lookForWaterBeforeEatingTimer = 1800;
            washTime = elapsed = 0;
            mob.getNavigator()
                .setPath(approach, 1.2);
            mob.trace("WASH_APPROACH water=" + water + " land=" + land);
        }

        @Override
        public boolean continueExecuting() {
            return water != null && land != null
                && !mob.isSitting()
                && !mob.isInLove()
                && !mob.isInWater()
                && RaccoonRegistry.isFood(mob.getHeldItem())
                && elapsed < 1800
                && landAt(water.posX, water.posY, water.posZ) != null;
        }

        @Override
        public void resetTask() {
            water = land = null;
            washTime = elapsed = 0;
            mob.setWashPos(null);
            mob.setWashing(false);
            mob.lookForWaterBeforeEatingTimer = 100;
            mob.stopMoving();
            mob.getNavigator()
                .setAvoidsWater(avoidingWater);
            approach = null;
        }

        @Override
        public void updateTask() {
            elapsed++;
            if ((mob.ticksExisted & 1) != 0 || water == null) return;
            double distance = mob.getDistanceSq(water.posX + .5, water.posY + .5, water.posZ + .5);
            if (distance > 2) mob.setWashing(false);
            if (distance <= 1) {
                mob.stopMoving();
                mob.setWashPos(water);
                mob.setWashing(true);
                mob.lockWashYaw();
                mob.lookForWaterBeforeEatingTimer = 0;
                if (washTime == 0) mob.trace("WASH_START");
                if (washTime % 10 == 0) mob.playSound(
                    "game.neutral.swim",
                    .7F,
                    .5F + mob.getRNG()
                        .nextFloat());
                if (++washTime > 100 || RaccoonRegistry.dissolves(mob.getHeldItem()) && washTime > 20) {
                    resetTask();
                    mob.consumeHeld(true);
                }
            } else {
                // Navigate to the supported shore, then approach the edge; never path into the water voxel.
                double x = land.posX + .5 + (water.posX - land.posX) * .2;
                double z = land.posZ + .5 + (water.posZ - land.posZ) * .2;
                double y = mob.worldObj.getBlock(land.posX, land.posY, land.posZ)
                    .getMaterial()
                    .blocksMovement() ? land.posY + 1 : land.posY;
                if (supportedApproach(mob, x, y, z)) {
                    mob.getNavigator()
                        .clearPathEntity();
                    mob.getMoveHelper()
                        .setMoveTo(x, y, z, 1.2);
                } else if (mob.getNavigator()
                    .noPath() && elapsed % 20 == 0) {
                        net.minecraft.pathfinding.PathEntity retry = mob.getNavigator()
                            .getPathToXYZ(land.posX + .5, y, land.posZ + .5);
                        mob.getNavigator()
                            .setPath(retry, 1.2);
                    }
                if (elapsed % 40 == 0) {
                    net.minecraft.pathfinding.PathEntity path = mob.getNavigator()
                        .getPath();
                    mob.trace(
                        "WASH_ROUTE direct=" + supportedApproach(mob, x, y, z)
                            + " path="
                            + (path == null ? "null"
                                : path.getCurrentPathIndex() + "/"
                                    + path.getCurrentPathLength()
                                    + " end="
                                    + path.getFinalPathPoint()));
                }
            }
        }

        public int getWashTime() {
            return washTime;
        }
    }

    /** Short, level shoreline recovery; a clear ray alone must never authorize crossing a pool or ledge. */
    private static boolean supportedApproach(EntityRaccoon mob, double x, double y, double z) {
        double dx = x - mob.posX, dy = y - mob.posY, dz = z - mob.posZ, length = Math.hypot(dx, dz);
        if (length > 6 || Math.abs(dy) > .1
            || !mob.onGround
            || !mob.worldObj.getCollidingBoundingBoxes(mob, mob.boundingBox.addCoord(dx, dy, dz))
                .isEmpty())
            return false;
        int steps = Math.max(1, (int) Math.ceil(length * 4));
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            int bx = MathHelper.floor_double(mob.posX + dx * t), by = MathHelper.floor_double(mob.posY + dy * t - .01),
                bz = MathHelper.floor_double(mob.posZ + dz * t);
            if (!mob.worldObj.blockExists(bx, by, bz) || !mob.worldObj.getBlock(bx, by, bz)
                .getMaterial()
                .blocksMovement()) return false;
        }
        return true;
    }

    public static final class Beg extends EntityAIBase {

        private final EntityRaccoon mob;
        private EntityPlayer player;
        private int cooldown;

        public Beg(EntityRaccoon mob) {
            this.mob = mob;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (cooldown > 0) {
                cooldown = Math.max(0, cooldown - 3);
                return false;
            }
            if (!mob.canSeekFood()) return false;
            player = mob.worldObj.getClosestPlayerToEntity(mob, 32);
            return valid();
        }

        private boolean valid() {
            return player != null && player.isEntityAlive()
                && mob.canSeekFood()
                && mob.getDistanceSqToEntity(player) <= 1024
                && RaccoonRegistry.isFood(player.getHeldItem())
                && mob.getEntitySenses()
                    .canSee(player);
        }

        @Override
        public boolean continueExecuting() {
            return valid();
        }

        @Override
        public void updateTask() {
            mob.getLookHelper()
                .setLookPositionWithEntity(player, 30, 30);
            if (mob.getDistanceSqToEntity(player) < 12) {
                mob.stopMoving();
                mob.setBegging(true);
            } else {
                mob.setBegging(false);
                if (!mob.getNavigator()
                    .tryMoveToEntityLiving(player, .65)) mob.stopMoving();
            }
        }

        @Override
        public void resetTask() {
            player = null;
            mob.stopMoving();
            mob.setBegging(false);
            cooldown = 200;
        }
    }

    public static final class Food extends EntityAIBase {

        private final EntityRaccoon mob;
        private EntityItem item;
        private int search, time;

        public Food(EntityRaccoon mob) {
            this.mob = mob;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (!mob.canSeekFood() || ++search % 4 != 0) return false;
            item = null;
            double best = 256;
            for (Object raw : mob.worldObj.getEntitiesWithinAABB(EntityItem.class, mob.boundingBox.expand(16, 4, 16))) {
                EntityItem candidate = (EntityItem) raw;
                double distance = mob.getDistanceSqToEntity(candidate);
                if (distance < best && !candidate.isDead
                    && candidate.delayBeforeCanPickup <= 0
                    && RaccoonRegistry.isFood(candidate.getEntityItem())
                    && mob.getEntitySenses()
                        .canSee(candidate)) {
                    item = candidate;
                    best = distance;
                }
            }
            time = 0;
            return item != null;
        }

        @Override
        public boolean continueExecuting() {
            return mob.canSeekFood() && item != null
                && !item.isDead
                && time < 200
                && RaccoonRegistry.isFood(item.getEntityItem());
        }

        @Override
        public void updateTask() {
            time++;
            mob.getLookHelper()
                .setLookPositionWithEntity(item, 30, 30);
            if (mob.takeDroppedItem(item)) {
                item = null;
                mob.stopMoving();
            } else if (time % 10 == 1 && !mob.getNavigator()
                .tryMoveToXYZ(item.posX, item.posY, item.posZ, 1)) mob.stopMoving();
        }

        @Override
        public void resetTask() {
            item = null;
            mob.stopMoving();
        }
    }

    public static final class Loot extends EntityAIBase {

        private final EntityRaccoon mob;
        private TileEntity tile;
        private boolean opened;
        private int search, time;

        public Loot(EntityRaccoon mob) {
            this.mob = mob;
            setMutexBits(3);
        }

        private boolean allowed() {
            return !mob.isTamed() && mob.canSeekFood()
                && MobConfig.raccoonsStealFromChests
                && mob.worldObj.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing");
        }

        @Override
        public boolean shouldExecute() {
            if (!allowed() || ++search % 20 != 0) return false;
            tile = null;
            double best = 256;
            int cx = MathHelper.floor_double(mob.posX) >> 4, cz = MathHelper.floor_double(mob.posZ) >> 4;
            for (int x = cx - 1; x <= cx + 1; x++) for (int z = cz - 1; z <= cz + 1; z++) {
                if (!mob.worldObj.getChunkProvider()
                    .chunkExists(x, z)) continue;
                Chunk chunk = mob.worldObj.getChunkFromChunkCoords(x, z);
                for (Object raw : chunk.chunkTileEntityMap.values()) {
                    TileEntity t = (TileEntity) raw;
                    double distance = mob.getDistanceSq(t.xCoord + .5, t.yCoord + .5, t.zCoord + .5);
                    if (distance < best && t instanceof IInventory && !t.isInvalid() && hasFood((IInventory) t)) {
                        tile = t;
                        best = distance;
                    }
                }
            }
            time = 0;
            return tile != null;
        }

        @Override
        public boolean continueExecuting() {
            return tile != null && !tile.isInvalid() && allowed() && time < 400 && hasFood((IInventory) tile);
        }

        @Override
        public void updateTask() {
            time++;
            double distance = mob.getDistanceSq(tile.xCoord + .5, tile.yCoord + .5, tile.zCoord + .5);
            if (distance < 5 && visible(mob, tile)) {
                if (!opened && blockPermission(mob, tile)) {
                    if (tile instanceof TileEntityChest) ((IInventory) tile).openInventory();
                    opened = true;
                }
                if (opened && distance <= 3) {
                    takeInventory(mob, tile);
                    resetTask();
                }
            } else if (time % 10 == 1 && !mob.getNavigator()
                .tryMoveToXYZ(tile.xCoord + .5, tile.yCoord, tile.zCoord + .5, 1)) mob.stopMoving();
        }

        @Override
        public void resetTask() {
            if (opened && tile instanceof TileEntityChest && !tile.isInvalid()) ((IInventory) tile).closeInventory();
            tile = null;
            opened = false;
            mob.stopMoving();
        }
    }

    public static boolean takeInventory(EntityRaccoon mob, TileEntity tile) {
        if (mob.worldObj.isRemote || mob.isTamed()
            || !mob.canSeekFood()
            || !MobConfig.raccoonsStealFromChests
            || !mob.worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing")
            || !(tile instanceof IInventory)
            || tile.isInvalid()
            || mob.worldObj.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) != tile
            || mob.getDistanceSq(tile.xCoord + .5, tile.yCoord + .5, tile.zCoord + .5) > 3
            || !visible(mob, tile)
            || !blockPermission(mob, tile)) return false;
        IInventory inventory = (IInventory) tile;
        int selected = -1, eligible = 0;
        for (int i = 0; i < inventory.getSizeInventory(); i++)
            if (RaccoonRegistry.isFood(inventory.getStackInSlot(i)) && mob.getRNG()
                .nextInt(++eligible) == 0) selected = i;
        if (selected < 0) return false;
        ItemStack before = inventory.getStackInSlot(selected)
            .copy();
        if (MinecraftForge.EVENT_BUS.post(
            new RaccoonLootEvent(
                mob,
                inventory,
                new ChunkCoordinates(tile.xCoord, tile.yCoord, tile.zCoord),
                null,
                selected,
                before)))
            return false;
        if (tile.isInvalid() || mob.worldObj.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) != tile
            || !ItemStack.areItemStacksEqual(before, inventory.getStackInSlot(selected))
            || mob.getHeldItem() != null) return false;
        ItemStack removed = inventory.decrStackSize(selected, 1);
        if (removed == null) return false;
        inventory.markDirty();
        mob.giveFood(removed, null, 10);
        mob.trace("CHEST");
        return true;
    }

    private static boolean hasFood(IInventory inventory) {
        for (int i = 0; i < inventory.getSizeInventory(); i++)
            if (RaccoonRegistry.isFood(inventory.getStackInSlot(i))) return true;
        return false;
    }

    private static boolean visible(EntityRaccoon mob, TileEntity tile) {
        MovingObjectPosition hit = mob.worldObj.rayTraceBlocks(
            Vec3.createVectorHelper(mob.posX, mob.posY + mob.getEyeHeight(), mob.posZ),
            Vec3.createVectorHelper(tile.xCoord + .5, tile.yCoord + .5, tile.zCoord + .5));
        return hit == null || hit.blockX == tile.xCoord && hit.blockY == tile.yCoord && hit.blockZ == tile.zCoord;
    }

    private static FakePlayer actor(EntityRaccoon mob) {
        FakePlayer fake = FakePlayerFactory.get(
            (WorldServer) mob.worldObj,
            new GameProfile(UUID.fromString("1d17ecba-1ad4-4534-a316-900f2331f584"), "[MobRewindRaccoon]"));
        fake.setPosition(mob.posX, mob.posY, mob.posZ);
        return fake;
    }

    private static boolean blockPermission(EntityRaccoon mob, TileEntity tile) {
        if (!(mob.worldObj instanceof WorldServer)) return false;
        PlayerInteractEvent event = new PlayerInteractEvent(
            actor(mob),
            PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
            tile.xCoord,
            tile.yCoord,
            tile.zCoord,
            1,
            mob.worldObj);
        return !MinecraftForge.EVENT_BUS.post(event) && event.useBlock != Event.Result.DENY;
    }

    public static final class Steal extends EntityAIBase {

        private final EntityRaccoon mob;
        private EntityVillager target;
        private int cooldown, time, flee;

        public Steal(EntityRaccoon mob) {
            this.mob = mob;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            if (cooldown > 0) {
                cooldown = Math.max(0, cooldown - 3);
                return false;
            }
            if (!mob.canSeekFood() || mob.stealCooldown > 0 || !MobConfig.raccoonsStealFromVillagers) return false;
            cooldown = 300;
            target = null;
            if (golemNearby(mob)) return false;
            double best = 400;
            for (Object raw : mob.worldObj
                .getEntitiesWithinAABB(EntityVillager.class, mob.boundingBox.expand(20, 20, 20))) {
                EntityVillager candidate = (EntityVillager) raw;
                double distance = mob.getDistanceSqToEntity(candidate);
                MerchantRecipeList offers = candidate.getRecipes(null);
                if (candidate.getHealth() > 2 && distance < best && offers != null && !offers.isEmpty()) {
                    target = candidate;
                    best = distance;
                }
            }
            time = flee = 0;
            return target != null;
        }

        @Override
        public boolean continueExecuting() {
            return target != null && target.isEntityAlive()
                && mob.free()
                && !mob.isInLove()
                && mob.getAttackTarget() == null
                && time < 600
                && (flee > 0 || mob.getHeldItem() == null);
        }

        @Override
        public void updateTask() {
            if ((mob.ticksExisted & 1) != 0) return;
            time++;
            if (flee > 0) {
                if (--flee == 0) {
                    resetTask();
                    return;
                }
                if (mob.getNavigator()
                    .noPath()) {
                    Vec3 away = RandomPositionGenerator.findRandomTargetBlockAwayFrom(
                        mob,
                        16,
                        7,
                        Vec3.createVectorHelper(target.posX, target.posY, target.posZ));
                    if (away != null) mob.getNavigator()
                        .tryMoveToXYZ(away.xCoord, away.yCoord, away.zCoord, 1.3);
                }
            } else {
                if (time % 30 == 0 && mob.getRNG()
                    .nextBoolean() && golemNearby(mob)) {
                    resetTask();
                    return;
                }
                mob.getLookHelper()
                    .setLookPositionWithEntity(target, 30, 30);
                if (!mob.getNavigator()
                    .tryMoveToEntityLiving(target, 1)) mob.stopMoving();
                if (mob.getDistanceToEntity(target) < 1.7 && takeTrade(mob, target)) {
                    mob.setStanding(true);
                    mob.maxStandTime = 15;
                    flee = 60 + mob.getRNG()
                        .nextInt(60);
                    mob.stopMoving();
                }
            }
        }

        @Override
        public void resetTask() {
            target = null;
            time = flee = 0;
            cooldown = 400 + mob.getRNG()
                .nextInt(400);
            mob.stopMoving();
        }
    }

    public static boolean golemNearby(EntityRaccoon mob) {
        for (Object raw : mob.worldObj
            .getEntitiesWithinAABB(EntityIronGolem.class, mob.boundingBox.expand(25, 25, 25))) {
            Entity e = (Entity) raw;
            if (e.isEntityAlive() && mob.getDistanceSqToEntity(e) <= 400) return true;
        }
        return false;
    }

    public static boolean takeTrade(EntityRaccoon mob, EntityVillager villager) {
        if (mob.worldObj.isRemote || !mob.canSeekFood()
            || mob.stealCooldown > 0
            || !MobConfig.raccoonsStealFromVillagers
            || !villager.isEntityAlive()
            || villager.getHealth() <= 2
            || mob.getDistanceToEntity(villager) >= 1.7
            || !mob.getEntitySenses()
                .canSee(villager)
            || golemNearby(mob)) return false;
        if (MinecraftForge.EVENT_BUS.post(new EntityInteractEvent(actor(mob), villager))) return false;
        MerchantRecipeList offers = villager.getRecipes(null);
        if (offers == null) return false;
        List<MerchantRecipe> eligible = new ArrayList<>();
        for (Object raw : offers) {
            MerchantRecipe recipe = (MerchantRecipe) raw;
            if (!recipe.isRecipeDisabled() && tradeItem(recipe) != null && tradeItem(recipe).stackSize > 0)
                eligible.add(recipe);
        }
        if (eligible.isEmpty()) return false;
        MerchantRecipe recipe = eligible.get(
            mob.getRNG()
                .nextInt(eligible.size()));
        ItemStack before = tradeItem(recipe).copy();
        if (MinecraftForge.EVENT_BUS
            .post(new RaccoonLootEvent(mob, null, null, villager, offers.indexOf(recipe), before))) return false;
        if (!villager.isEntityAlive() || villager.getRecipes(null) != offers
            || !offers.contains(recipe)
            || recipe.isRecipeDisabled()
            || !ItemStack.areItemStacksEqual(before, tradeItem(recipe))
            || mob.getHeldItem() != null) return false;
        recipe.incrementToolUses();
        mob.giveFood(
            before,
            null,
            120 + mob.getRNG()
                .nextInt(60));
        mob.stealCooldown = 24000 + mob.getRNG()
            .nextInt(48000);
        mob.trace("TRADE");
        return true;
    }

    private static ItemStack tradeItem(MerchantRecipe recipe) {
        ItemStack result = recipe.getItemToSell();
        return result != null && result.getItem() == Items.emerald ? recipe.getItemToBuy() : result;
    }

    private RaccoonGoals() {}
}
