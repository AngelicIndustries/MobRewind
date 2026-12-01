/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.entity.ai;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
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

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.eventhandler.Event;
import industries.angelic.behavioral.compat.modern.Flag;
import industries.angelic.behavioral.compat.modern.ModernGoal;
import industries.angelic.behavioral.compat.modern.RandomPos;
import industries.angelic.behavioral.entity.nav.NavProfile;
import industries.angelic.mobrewind.api.raccoon.RaccoonLootEvent;
import industries.angelic.mobrewind.api.raccoon.RaccoonRegistry;
import industries.angelic.mobrewind.common.entity.EntityRaccoon;
import industries.angelic.mobrewind.config.MobConfig;

/** The raccoon's own goals on Behavioral. */
public final class RaccoonGoals {

    private static final int[][] DIRECTIONS = { { 0, -1 }, { 0, 1 }, { -1, 0 }, { 1, 0 } };

    /**
     * Alex's Mobs' {@code RaccoonAIWash}: holding food it has been told to wash, it finds water beside land within 16
     * blocks, goes there and washes the food for five seconds, or one for sugar, which dissolves, then eats it. It
     * looks for water for at most a minute and a half.
     */
    public static final class Wash extends ModernGoal<EntityRaccoon> {

        private ChunkCoordinates water;
        private int washTime;

        public Wash(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!RaccoonRegistry.isFood(mob.getHeldItem()) || mob.lookForWaterBeforeEatingTimer <= 0 || mob.isInWater())
                return false;
            water = waterBesideLand();
            return water != null;
        }

        @Override
        public boolean canContinueToUse() {
            return water != null && !mob.isInWater()
                && RaccoonRegistry.isFood(mob.getHeldItem())
                && besideLand(water.posX, water.posY, water.posZ);
        }

        @Override
        public void start() {
            mob.lookForWaterBeforeEatingTimer = 1800;
            washTime = 0;
        }

        @Override
        public void stop() {
            water = null;
            washTime = 0;
            mob.setWashPos(null);
            mob.setWashing(false);
            mob.lookForWaterBeforeEatingTimer = 100;
            navigation().stop();
        }

        @Override
        public void tick() {
            if (water == null) return;
            double distance = mob.getDistanceSq(water.posX + .5, water.posY + .5, water.posZ + .5);
            if (distance > 2 && mob.isWashing()) mob.setWashing(false);
            if (distance <= 1) {
                // Alex's Mobs snaps its body to face the water; it turns to it.
                float yaw = (float) Math.toDegrees(Math.atan2(water.posZ + .5 - mob.posZ, water.posX + .5 - mob.posX))
                    - 90;
                moveControl().face(yaw, 0);
                navigation().stop();
                mob.setWashing(true);
                mob.setWashPos(water);
                mob.lookForWaterBeforeEatingTimer = 0;
                if (washTime % 10 == 0) mob.playSound(
                    "game.neutral.swim",
                    .7F,
                    .5F + mob.getRNG()
                        .nextFloat());
                if (++washTime > 100 || RaccoonRegistry.dissolves(mob.getHeldItem()) && washTime > 20) {
                    stop();
                    mob.consumeHeld(true);
                }
            } else navigation().moveTo(water.posX + .5, water.posY, water.posZ + .5, 1.2D);
        }

        /** The last of 15 random spots within 16 blocks that is water beside dry land, as Alex's Mobs keeps. */
        private ChunkCoordinates waterBesideLand() {
            ChunkCoordinates found = null;
            for (int i = 0; i < 15; i++) {
                int x = MathHelper.floor_double(mob.posX) + random().nextInt(32) - 16;
                int z = MathHelper.floor_double(mob.posZ) + random().nextInt(32) - 16;
                int y = Math.min(254, MathHelper.floor_double(mob.posY) + 3);
                if (!mob.worldObj.blockExists(x, y, z)) continue;
                while (y > 0 && mob.worldObj.isAirBlock(x, y, z)) y--;
                if (besideLand(x, y, z)) found = new ChunkCoordinates(x, y, z);
            }
            return found;
        }

        private boolean besideLand(int x, int y, int z) {
            if (mob.worldObj.getBlock(x, y, z)
                .getMaterial() != Material.water) return false;
            for (int[] d : DIRECTIONS) {
                int lx = x + d[0], lz = z + d[1];
                if (mob.worldObj.blockExists(lx, y, lz) && !mob.worldObj.getBlock(lx, y, lz)
                    .getMaterial()
                    .isLiquid()
                    && !mob.worldObj.getBlock(lx, y + 1, lz)
                        .getMaterial()
                        .isLiquid())
                    return true;
            }
            return false;
        }
    }

    /**
     * Alex's Mobs' {@code RaccoonAIBeg}: empty-handed, with a player within 32 blocks holding raccoon food, it goes to
     * them and begs once within 3.5 blocks, looking at them. It waits 100 checks before begging again.
     */
    public static final class Beg extends ModernGoal<EntityRaccoon> {

        private final double speed;
        private EntityPlayer player;
        private int delay;

        public Beg(String path, NavProfile nav, double speed) {
            super(path, nav);
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (delay > 0) {
                delay--;
                return false;
            }
            if (!mob.canSeekFood()) return false;
            player = mob.worldObj.getClosestPlayerToEntity(mob, 32);
            return player != null && RaccoonRegistry.isFood(player.getHeldItem());
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void stop() {
            player = null;
            navigation().stop();
            delay = 100;
            mob.setBegging(false);
        }

        @Override
        public void tick() {
            if (player == null) return;
            lookControl().setLookAt(player, 30, 30);
            if (mob.getDistanceSqToEntity(player) < 12) {
                navigation().stop();
                mob.setBegging(true);
            } else navigation().moveTo(player, speed);
        }
    }

    /**
     * Alex's Mobs' {@code AnimalAILootChests}: wild and empty-handed, where raccoons may steal from chests and mobs
     * may grief, it goes to the nearest inventory within the chunks around it holding raccoon food, opens it within
     * about 2 blocks and takes one, if protection allows. It gives up after 20 seconds.
     */
    public static final class Loot extends ModernGoal<EntityRaccoon> {

        private TileEntity tile;
        private boolean opened;
        private int time;

        public Loot(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean allowed() {
            return !mob.isTamed() && mob.canSeekFood()
                && MobConfig.raccoonsStealFromChests
                && mob.worldObj.getGameRules()
                    .getGameRuleBooleanValue("mobGriefing");
        }

        @Override
        public boolean canUse() {
            if (!allowed() || random().nextInt(10) != 0) return false;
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
            return tile != null;
        }

        @Override
        public boolean canContinueToUse() {
            return tile != null && !tile.isInvalid() && allowed() && time < 400 && hasFood((IInventory) tile);
        }

        @Override
        public void start() {
            time = 0;
            opened = false;
            navigation().moveTo(tile.xCoord + .5, tile.yCoord, tile.zCoord + .5, 1.0D);
        }

        @Override
        public void tick() {
            time += 2;
            double distance = mob.getDistanceSq(tile.xCoord + .5, tile.yCoord + .5, tile.zCoord + .5);
            if (distance < 5 && visible(mob, tile)) {
                if (!opened && blockPermission(mob, tile)) {
                    if (tile instanceof TileEntityChest) ((IInventory) tile).openInventory();
                    opened = true;
                }
                if (opened && distance <= 3 && takeInventory(mob, tile)) tile = null;
            } else
                if (navigation().isDone()) navigation().moveTo(tile.xCoord + .5, tile.yCoord, tile.zCoord + .5, 1.0D);
        }

        @Override
        public void stop() {
            if (opened && tile instanceof TileEntityChest && !tile.isInvalid()) ((IInventory) tile).closeInventory();
            tile = null;
            opened = false;
            navigation().stop();
        }
    }

    /**
     * Alex's Mobs' {@code AIStealFromVillagers}: empty-handed and not stealing for a day or more since last time, with
     * no iron golem within 25 blocks, it goes to the nearest villager within 20 with something to trade and over 2
     * health, takes one of what it trades when within 1.7, stands up a moment, then runs off for 3 to 6 seconds. A
     * golem showing up makes it give up.
     */
    public static final class Steal extends ModernGoal<EntityRaccoon> {

        private EntityVillager target;
        private int cooldown, golemCheck, flee;

        public Steal(String path, NavProfile nav) {
            super(path, nav);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (!mob.canSeekFood() || mob.stealCooldown > 0 || !MobConfig.raccoonsStealFromVillagers) return false;
            cooldown = 150;
            target = golemNearby(mob) ? null : nearestVillager();
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && target.isEntityAlive() && mob.free() && mob.getAttackTarget() == null;
        }

        @Override
        public void stop() {
            target = null;
            cooldown = 200 + random().nextInt(200);
            golemCheck = flee = 0;
            navigation().stop();
        }

        @Override
        public void tick() {
            if (target == null) return;
            golemCheck++;
            if (flee > 0) {
                if (navigation().isDone()) {
                    Vec3 away = RandomPos
                        .away(mob, navProfile(), 16, 7, RandomPos.Where.LAND, target.posX, target.posZ);
                    if (away != null) navigation().moveTo(away.xCoord, away.yCoord, away.zCoord, 1.3D);
                }
                if (--flee == 0) target = null;
                return;
            }
            lookControl().setLookAt(target, 30, 30);
            navigation().moveTo(target, 1.0D);
            if (mob.getDistanceToEntity(target) < 1.7F && takeTrade(mob, target)) {
                mob.setStanding(true);
                mob.maxStandTime = 15;
                flee = 60 + random().nextInt(60);
                navigation().stop();
            }
            if (golemCheck % 30 == 0 && random().nextBoolean() && golemNearby(mob)) target = null;
        }

        private EntityVillager nearestVillager() {
            EntityVillager nearest = null;
            double best = 10000;
            for (Object raw : mob.worldObj
                .getEntitiesWithinAABB(EntityVillager.class, mob.boundingBox.expand(20, 20, 20))) {
                EntityVillager villager = (EntityVillager) raw;
                double distance = mob.getDistanceSqToEntity(villager);
                MerchantRecipeList offers = villager.getRecipes(null);
                if (villager.getHealth() > 2 && distance < best && offers != null && !offers.isEmpty()) {
                    nearest = villager;
                    best = distance;
                }
            }
            return nearest;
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
