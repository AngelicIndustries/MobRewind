package industries.angelic.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.elephant.ElephantOfferingEvent;
import industries.angelic.mobrewind.common.entity.ai.ElephantGoals;
import industries.angelic.mobrewind.common.item.ModItems;

/** Explicit debug-only, leased arena with real server ticks and transaction vetoes. */
public final class ElephantQaCommand extends CommandBase {

    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private WorldServer world;
    private FakePlayer player;
    private int x, z, ticks, passed, failed, chargeAt = -1;
    private boolean active, cancelItems, cancelFood, cancelDamage, cancelBlock, ate, chargeEnded, joined, foraged;
    private EntityElephant eater, charger, collector, leader, follower, forager;
    private EntityItem food;
    private EntityElephant mateA, mateB;
    private boolean bred, cancelTame;
    private float lastYaw, maxYaw;
    private double maxSpeed, initialDistance;

    public String getCommandName() {
        return "mobrewind_elephantqa";
    }

    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_elephantqa <start|status|cleanup>";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
    }

    public void processCommand(ICommandSender sender, String[] args) {
        String action = args.length == 0 ? "status" : args[0];
        if (action.equals("start")) {
            if (active) throw new CommandException("QA already running");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = ((world.getSpawnPoint().posX + 5000) >> 4) * 16 + 8;
            z = ((world.getSpawnPoint().posZ + 5000) >> 4) * 16 + 8;
            ticks = passed = failed = 0;
            chargeAt = -1;
            ate = chargeEnded = joined = foraged = false;
            maxYaw = 0;
            maxSpeed = 0;
            active = true;
            try {
                lease.around(world, x, z);
                // Follow32 target/path queries extend48 from the current position. Outer chunks need loading, not
                // ticking.
                for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++)
                    world.theChunkProviderServer.loadChunk((x >> 4) + dx, (z >> 4) + dz);
                for (int dx = -35; dx <= 35; dx++) for (int dz = -35; dz <= 35; dz++) for (int y = 179; y <= 190; y++)
                    world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.stone : Blocks.air, 0, 2);
                cleanup();
                player = new FakePlayer(
                    world,
                    new GameProfile(UUID.fromString("b1b4d7fa-97de-4e9b-9e2b-311d736037eb"), "ElephantQaPlayer"));
                player.setPosition(x + .5, 180, z + .5);
                player.playerNetServerHandler = new net.minecraft.network.NetHandlerPlayServer(
                    MinecraftServer.getServer(),
                    new net.minecraft.network.NetworkManager(false),
                    player);
                immediate();
                cleanup();
                eater = elephant(-20, -20, true);
                eater.setHealth(20);
                eater.setCurrentItemOrArmor(0, new ItemStack(Items.apple));
                charger = elephant(20, 20, true);
                charger.setTusked(true);
                charger.setTamed(true);
                charger.func_152115_b(
                    player.getUniqueID()
                        .toString());
                hand(null);
                charger.interact(player);
                hand(new ItemStack(Items.wheat, 2));
                check(
                    "charge_trigger",
                    charger.triggerCharge(player) && player.getHeldItem().stackSize == 1,
                    "valid mounted wheat");
                collector = elephant(-12, 0, false);
                collector.getRNG()
                    .setSeed(17);
                food = drop(collector, new ItemStack(Items.apple, 2));
                food.setPosition(x - 3, 180, z);
                for (int dz = -3; dz <= 3; dz++) world.setBlock(x - 9, 180, z + dz, Blocks.stone, 0, 2);
                lastYaw = collector.rotationYaw;
                leader = elephant(-10, 20, true);
                leader.setTusked(true);
                follower = elephant(-23, 20, false);
                follower.getRNG()
                    .setSeed(11);
                initialDistance = follower.getDistanceToEntity(leader);
                forager = elephant(17, -20, false);
                forager.getRNG()
                    .setSeed(19);
                mateA = elephant(18, -7, false);
                mateB = elephant(23, -7, false);
                mateA.setTamed(true);
                mateB.setTamed(true);
                hand(new ItemStack(ModItems.ACACIA_BLOSSOM));
                mateA.interact(player);
                hand(new ItemStack(ModItems.ACACIA_BLOSSOM));
                mateB.interact(player);
                bred = false;
                world.setBlock(x + 19, 182, z - 20, Blocks.leaves2, 4, 2);
                check(
                    "loaded_queries",
                    world.checkChunksExist(x - 70, 150, z - 70, x + 70, 220, z + 70),
                    "follow32+16");
            } catch (Throwable error) {
                fail(error);
            }
        } else if (action.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("[ElephantQA] active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private EntityElephant elephant(double dx, double dz, boolean frozen) {
        EntityElephant e = new EntityElephant(world);
        e.setPosition(x + dx, 180, z + dz);
        e.func_110163_bv();
        e.setCustomNameTag("ElephantTraceQA");
        if (frozen) RattlesnakeQaCommand.freeze(e);
        check("spawn", world.spawnEntityInWorld(e), "real elephant");
        owned.add(e);
        return e;
    }

    private EntityItem drop(Entity e, ItemStack stack) {
        EntityItem item = new EntityItem(world, e.posX, e.posY, e.posZ, stack);
        world.spawnEntityInWorld(item);
        owned.add(item);
        return item;
    }

    private void hand(ItemStack s) {
        player.inventory.setInventorySlotContents(player.inventory.currentItem, s);
    }

    private void immediate() {
        EntityElephant e = elephant(0, 0, true);
        check(
            "attributes",
            e.getMaxHealth() == 85 && e.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getAttributeValue() == 10
                && e.getEntityAttribute(SharedMonsterAttributes.followRange)
                    .getAttributeValue() == 32
                && e.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getAttributeValue() == (double) .9F,
            "source85/10/32/.9F");
        check("dimensions", close(e.width, 3.1) && close(e.height, 3.5), "normal");
        e.setTusked(true);
        check(
            "tusked",
            e.getMaxHealth() == 110 && e.getHealth() == 110 && close(e.width, 3.7) && close(e.height, 3.75),
            "transition");
        e.setHealth(12);
        e.setTusked(true);
        check(
            "idempotent_tusks",
            e.getMaxHealth() == 110 && e.getHealth() == 12
                && e.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue() == 15,
            "fix source bug");
        NBTTagCompound saved = new NBTTagCompound();
        e.writeToNBT(saved);
        EntityElephant copy = new EntityElephant(world);
        copy.readFromNBT(saved);
        check("reload_health", copy.getHealth() == 12 && copy.isTusked() && copy.getMaxHealth() == 110, "no full heal");
        e.setGrowingAge(-24000);
        e.setScaleForAge(true);
        check("baby_size", close(e.width, 1.55) && close(e.height, 1.75), "baby base collider");
        e.setGrowingAge(0);
        e.setScaleForAge(false);
        check(
            "wither_immune",
            !e.isPotionApplicable(new PotionEffect(Potion.wither.id, 100))
                && e.isPotionApplicable(new PotionEffect(Potion.poison.id, 100)),
            "effect only");
        check("wild_no_breed", !e.isBreedingItem(new ItemStack(ModItems.ACACIA_BLOSSOM)), "tame first");
        e.setTamed(true);
        e.func_152115_b(
            player.getUniqueID()
                .toString());
        hand(new ItemStack(ModItems.ACACIA_BLOSSOM, 3));
        e.interact(player);
        check(
            "breed_consumes_once",
            e.isInLove() && player.getHeldItem().stackSize == 2 && e.getHeldItem() == null,
            "no simultaneous meal");
        e.resetInLove();
        player.capabilities.isCreativeMode = true;
        hand(new ItemStack(Items.apple, 2));
        e.interact(player);
        check(
            "creative_food_free",
            player.getHeldItem().stackSize == 2 && e.getHeldItem().stackSize == 1,
            "single held meal");
        e.setCurrentItemOrArmor(0, null);
        player.capabilities.isCreativeMode = false;
        hand(new ItemStack(Blocks.chest));
        e.interact(player);
        check("chest_add", e.isChested() && player.getHeldItem() == null && e.getSizeInventory() == 54, "six rows");
        e.setInventorySlotContents(0, new ItemStack(Items.apple, 3));
        e.setInventorySlotContents(53, new ItemStack(Items.diamond, 2));
        saved = new NBTTagCompound();
        e.writeToNBT(saved);
        copy.readFromNBT(saved);
        check(
            "inventory_roundtrip",
            copy.getStackInSlot(0).stackSize == 3 && copy.getStackInSlot(53).stackSize == 2,
            "first/last slots");
        NBTTagCompound bad = new NBTTagCompound();
        new ItemStack(Items.diamond, 64).writeToNBT(bad);
        bad.setByte("Slot", (byte) 255);
        saved.getTagList("Items", 10)
            .appendTag(bad);
        copy.readFromNBT(saved);
        check(
            "malformed_slot_safe",
            copy.getStackInSlot(255) == null && copy.getStackInSlot(53).stackSize == 2,
            "bounds checked");
        player.setPosition(e.posX, e.posY, e.posZ);
        check("inventory_near", e.isUseableByPlayer(player), "within8");
        player.setPosition(e.posX + 20, e.posY, e.posZ);
        check("inventory_far", !e.isUseableByPlayer(player), "distance guard");
        player.setPosition(e.posX, e.posY, e.posZ);
        cancelItems = true;
        hand(new ItemStack(Items.shears));
        e.interact(player);
        cancelItems = false;
        saved = new NBTTagCompound();
        e.writeToNBT(saved);
        check(
            "chest_remove_pending",
            !e.isChested() && e.getStackInSlot(0) == null
                && e.getStackInSlot(53) == null
                && saved.getTagList("PendingReturns", 10)
                    .tagCount() == 3,
            "veto retains all returns");
        copy.readFromNBT(saved);
        NBTTagCompound again = new NBTTagCompound();
        copy.writeToNBT(again);
        check(
            "pending_reload",
            again.getTagList("PendingReturns", 10)
                .tagCount() == 3,
            "no loss on save");
        hand(new ItemStack(Blocks.carpet, 2, 11));
        e.interact(player);
        check("carpet", e.getCarpetColor() == 11 && player.getHeldItem().stackSize == 1, "blue");
        hand(new ItemStack(Items.shears));
        e.interact(player);
        check("carpet_remove", e.getCarpetColor() == -1, "shears");
        EntityElephant eater = elephant(-12, 0, true);
        EntityItem food = drop(eater, new ItemStack(Items.apple, 2));
        cancelFood = true;
        check(
            "food_veto",
            !eater.consumeOffering(food) && food.getEntityItem().stackSize == 2 && eater.getHeldItem() == null,
            "atomic");
        cancelFood = false;
        check(
            "food_one",
            eater.consumeOffering(food) && food.getEntityItem().stackSize == 1 && eater.getHeldItem().stackSize == 1,
            "one pickup");
        check(
            "food_busy",
            !eater.consumeOffering(food) && food.getEntityItem().stackSize == 1,
            "pending meal cannot be replaced");
        eater.setHealth(20);
        eater.setAnimation(EntityElephant.ANIMATION_EAT);
        eater.setAnimationTick(17);
        eater.onLivingUpdate();
        check("eat17", eater.getHealth() == 30 && eater.getHeldItem() == null, "heal10 consumes meal");
        EntityCow cow = new EntityCow(world);
        cow.setPosition(e.posX + 3, e.posY, e.posZ);
        cow.setHealth(10);
        world.spawnEntityInWorld(cow);
        owned.add(cow);
        e.chargeCooldown = 400;
        e.setAttackTarget(cow);
        e.setAnimation(e.NO_ANIMATION);
        e.attackEntityAsMob(cow);
        e.setAnimation(EntityElephant.ANIMATION_FLING);
        e.setAnimationTick(14);
        e.onLivingUpdate();
        check("no_early_fling", cow.getHealth() == 10, "before15");
        cancelDamage = true;
        double vx = cow.motionX, vy = cow.motionY, vz = cow.motionZ;
        e.onLivingUpdate();
        cancelDamage = false;
        check(
            "veto_fling",
            cow.getHealth() == 10 && cow.motionX == vx && cow.motionY == vy && cow.motionZ == vz,
            "no canceled launch");
        cow.hurtResistantTime = 0;
        cow.setHealth(10);
        e.setAnimationTick(15);
        e.onLivingUpdate();
        check("fling_damage", cow.getHealth() <= 0, "tusked15 damage");
        e.setAttackTarget(null);
        e.setAnimation(e.NO_ANIMATION);
        EntityElephant forager = elephant(20, -20, true);
        ChunkCoordinates leaves = new ChunkCoordinates(x + 22, 182, z - 20);
        world.setBlock(leaves.posX, leaves.posY, leaves.posZ, Blocks.leaves2, 4, 2);
        cancelBlock = true;
        check(
            "forage_protection",
            !ElephantGoals.Forage.breakFood(forager, leaves)
                && world.getBlock(leaves.posX, leaves.posY, leaves.posZ) == Blocks.leaves2,
            "BreakEvent");
        cancelBlock = false;
        cancelItems = true;
        check(
            "forage_spawn_veto",
            !ElephantGoals.Forage.breakFood(forager, leaves)
                && world.getBlock(leaves.posX, leaves.posY, leaves.posZ) == Blocks.leaves2,
            "rollback");
        cancelItems = false;
        check(
            "forage_success",
            ElephantGoals.Forage.breakFood(forager, leaves) && world.isAirBlock(leaves.posX, leaves.posY, leaves.posZ),
            "whole acacia leaf");
        EntityElephant head = elephant(0, 20, true), tail = elephant(8, 20, true);
        head.setTusked(true);
        check(
            "caravan_link",
            tail.joinCaravan(head) && head.hasCaravanTrail() && tail.chainHasLeader(),
            "bidirectional");
        check("caravan_cycle", !head.joinCaravan(tail), "tusked/cycle rejection");
        head.setDead();
        check("caravan_death", !tail.inCaravan(), "cleanup");
        e.motionX = e.motionY = e.motionZ = 0;
        e.onGround = true;
        e.knockBack(player, 1, -1, 0);
        check("deterministic_resistance", close(e.motionX, .4 * (1 - (double) .9F)), "widened modern .9 resistance");
        extended();
    }

    private void extended() {
        EntityElephant wild = elephant(-20, -20, true);
        cancelTame = true;
        feedBlossoms(wild, 24);
        cancelTame = false;
        check("tame_veto", !wild.isTamed(), "meals consumed but ownership vetoed");
        feedBlossoms(wild, 32);
        check("normal_tame", wild.isTamed() && wild.isOwner(player), "delayed blossom 1/3");
        EntityElephant bull = elephant(-10, -20, true);
        bull.setTusked(true);
        feedBlossoms(bull, 32);
        check("adult_bull_not_tameable", !bull.isTamed(), "source adult restriction");
        bull.setGrowingAge(-24000);
        feedBlossoms(bull, 32);
        check("baby_bull_tameable", bull.isTamed() && bull.isOwner(player), "baby exception");
        EntityElephant pending = elephant(0, -20, true);
        hand(new ItemStack(ModItems.ACACIA_BLOSSOM, 2));
        pending.interact(player);
        NBTTagCompound n = new NBTTagCompound();
        pending.writeToNBT(n);
        check(
            "meal_owner_saved",
            n.getString("BlossomThrower")
                .equals(
                    player.getUniqueID()
                        .toString()),
            "delayed ownership survives reload");
        EntityElephant loaded = new EntityElephant(world);
        loaded.readFromNBT(n);
        NBTTagCompound n2 = new NBTTagCompound();
        loaded.writeToNBT(n2);
        check(
            "meal_reload",
            loaded.getHeldItem() != null && n2.getString("BlossomThrower")
                .equals(n.getString("BlossomThrower")),
            "one saved blossom");
        EntityElephant trader = elephant(10, -20, true);
        trader.setTrader(true);
        trader.setChested(true);
        trader.addTraderLoot(new java.util.Random(19));
        n = new NBTTagCompound();
        trader.writeToNBT(n);
        int count = inventoryCount(trader), unresolved = n.getTagList("PendingTraderLoot", 10)
            .tagCount();
        check(
            "trader_loot",
            count + unresolved >= 2 && count + unresolved <= 28,
            "native rewards plus reserved missing identities");
        boolean singles = true;
        for (int slot = 0; slot < 54; slot++)
            if (trader.getStackInSlot(slot) != null) singles &= trader.getStackInSlot(slot).stackSize == 1;
        check("trader_fill_singles", singles, "source splits count-two rolls among54 slots");
        trader.addTraderLoot(new java.util.Random(100));
        n2 = new NBTTagCompound();
        trader.writeToNBT(n2);
        check(
            "trader_no_reroll",
            count == inventoryCount(trader) && unresolved == n2.getTagList("PendingTraderLoot", 10)
                .tagCount(),
            "initialized once");
        loaded.readFromNBT(n);
        n2 = new NBTTagCompound();
        loaded.writeToNBT(n2);
        check(
            "trader_pending_reload",
            unresolved == n2.getTagList("PendingTraderLoot", 10)
                .tagCount(),
            "exact missing keys");
        net.minecraft.entity.passive.EntityVillager villager = new net.minecraft.entity.passive.EntityVillager(world);
        check(
            "no_trader_surrogate",
            industries.angelic.mobrewind.api.elephant.ElephantTraderRegistry.provider(villager) == null
                && industries.angelic.mobrewind.api.elephant.ElephantTraderRegistry.onFreshTraderSpawn(villager)
                    == null,
            "ordinary villager not Wandering Trader");
        trader.despawnDelay = 1;
        trader.onLivingUpdate();
        check("trader_timeout", trader.isDead && inventoryCount(trader) == 0, "discard owned encounter loot");
        EntityElephant tameTrader = elephant(20, -20, true);
        tameTrader.setTrader(true);
        tameTrader.setTamed(true);
        tameTrader.despawnDelay = 1;
        tameTrader.onLivingUpdate();
        check(
            "tamed_trader_persists",
            !tameTrader.isDead && tameTrader.despawnDelay == 1,
            "never despawn tamed elephant");
        EntityElephant charge = elephant(20, 20, true);
        charge.setTusked(true);
        charge.setTamed(true);
        charge.func_152115_b(
            player.getUniqueID()
                .toString());
        hand(null);
        charge.interact(player);
        player.capabilities.isCreativeMode = true;
        hand(new ItemStack(Items.wheat, 2));
        check(
            "creative_charge",
            charge.triggerCharge(player) && player.getHeldItem().stackSize == 2,
            "free creative wheat");
        check("duplicate_charge_rejected", !charge.triggerCharge(player), "same tick packet cannot consume/restart");
        player.mountEntity(null);
        player.capabilities.isCreativeMode = false;
        check("unmounted_charge_rejected", !charge.triggerCharge(player), "server mount validation");
        EntityElephant dead = elephant(-20, 20, true);
        dead.setChested(true);
        dead.setCarpetColor(14);
        dead.setInventorySlotContents(0, new ItemStack(Items.diamond, 2));
        dead.setInventorySlotContents(53, new ItemStack(Items.apple, 3));
        dead.captureDrops = true;
        dead.dropEquipment(true, 0);
        int drops = dead.capturedDrops.size();
        dead.dropEquipment(true, 0);
        check(
            "death_inventory_once",
            drops == 4 && dead.capturedDrops.size() == 4 && inventoryCount(dead) == 0,
            "chest/carpet/first/last once");
        dead.captureDrops = false;
        dead.capturedDrops.clear();
    }

    private void feedBlossoms(EntityElephant e, int attempts) {
        for (int i = 0; i < attempts && !e.isTamed(); i++) {
            e.setAnimation(e.NO_ANIMATION);
            hand(new ItemStack(ModItems.ACACIA_BLOSSOM));
            e.interact(player);
            e.setAnimation(EntityElephant.ANIMATION_EAT);
            e.setAnimationTick(17);
            e.onLivingUpdate();
        }
    }

    private static int inventoryCount(EntityElephant e) {
        int n = 0;
        for (int i = 0; i < 54; i++) if (e.getStackInSlot(i) != null) n += e.getStackInSlot(i).stackSize;
        return n;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (!active || event.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            if (!bred && ticks % 20 == 0) for (Object o : world.getEntitiesWithinAABB(EntityElephant.class, arena())) {
                EntityElephant child = (EntityElephant) o;
                if (child.isChild()) {
                    bred = true;
                    owned.add(child);
                }
            }
            if (!ate && eater.getHeldItem() == null) {
                ate = true;
                check("live_eat", eater.getHealth() == 30 && eater.getAnimationTick() == 18, "frame17 once");
            }
            if (charger.isCharging() && chargeAt < 0) {
                chargeAt = ticks;
                check("live_charge_start", charger.getAnimationTick() == 21, "frame20");
            }
            if (chargeAt >= 0 && !charger.isCharging() && !chargeEnded) {
                chargeEnded = true;
                check(
                    "live_charge_duration",
                    ticks - chargeAt == 51 && charger.chargeCooldown == 200,
                    "source51 worldticks");
                player.mountEntity(null);
            }
            joined |= follower.inCaravan();
            foraged |= world.isAirBlock(x + 19, 182, z - 20);
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(collector.rotationYaw - lastYaw)));
            lastYaw = collector.rotationYaw;
            maxSpeed = Math.max(
                maxSpeed,
                Math.sqrt(
                    collector.motionX * collector.motionX + collector.motionY * collector.motionY
                        + collector.motionZ * collector.motionZ));
            if (ticks % 100 == 0) MobRewind.LOG.info(
                "[ElephantQA] TRACE ticks={} food={} caravan={} gap={} forage={} yaw={} speed={}",
                ticks,
                food.isDead,
                joined,
                follower.getDistanceToEntity(leader),
                foraged,
                maxYaw,
                maxSpeed);
            if (ticks == 300) {
                check(
                    "caravan_full_ai",
                    joined && follower.getDistanceToEntity(leader) < initialDistance - 4,
                    "approach real tusked leader");
                check("forage_full_ai", foraged, "find approach break");
            }
            if (ticks >= 650) {
                check(
                    "breeding_full_ai",
                    bred && mateA.getGrowingAge() > 0 && mateB.getGrowingAge() > 0,
                    "approach/love/baby/cooldown");
                check("food_full_ai", food.isDead, "two whole approach/meal cycles");
                check("bounded_turning", maxYaw <= 12.01 && maxSpeed < 1.5, "yaw=" + maxYaw + " speed=" + maxSpeed);
                check("live_timing_done", ate && chargeEnded, "source timelines");
                finish();
            }
        } catch (Throwable error) {
            fail(error);
        }
    }

    @SubscribeEvent
    public void food(ElephantOfferingEvent e) {
        if (active && cancelFood) e.setCanceled(true);
    }

    @SubscribeEvent
    public void tame(industries.angelic.mobrewind.api.elephant.ElephantTameEvent e) {
        if (active && cancelTame) e.setCanceled(true);
    }

    @SubscribeEvent
    public void damage(LivingHurtEvent e) {
        if (active && cancelDamage && e.source.getEntity() instanceof EntityElephant) e.setCanceled(true);
    }

    @SubscribeEvent
    public void items(EntityJoinWorldEvent e) {
        if (active && cancelItems && e.entity instanceof EntityItem && arena().intersectsWith(e.entity.boundingBox))
            e.setCanceled(true);
    }

    @SubscribeEvent
    public void block(BlockEvent.BreakEvent e) {
        if (active && cancelBlock && Math.abs(e.x - x) <= 35 && Math.abs(e.z - z) <= 35) e.setCanceled(true);
    }

    private AxisAlignedBB arena() {
        return AxisAlignedBB.getBoundingBox(x - 40, 170, z - 40, x + 40, 220, z + 40);
    }

    private void cleanup() {
        if (player != null && player.ridingEntity != null) {
            if (player.playerNetServerHandler == null) {
                player.ridingEntity.riddenByEntity = null;
                player.ridingEntity = null;
            } else player.mountEntity(null);
        }
        for (Entity e : owned) e.setDead();
        owned.clear();
        if (world != null) for (Object o : world.getEntitiesWithinAABB(EntityElephant.class, arena())) {
            EntityElephant e = (EntityElephant) o;
            if ("ElephantTraceQA".equals(e.getCustomNameTag())) e.setDead();
        }
        if (world != null)
            for (Object o : world.getEntitiesWithinAABB(EntityItem.class, arena())) ((Entity) o).setDead();
    }

    private void finish() {
        active = cancelFood = cancelItems = cancelDamage = cancelBlock = false;
        cleanup();
        lease.close();
        MobRewind.LOG.info("[ElephantQA] SUMMARY passed={} failed={}", passed, failed);
    }

    private void fail(Throwable error) {
        failed++;
        MobRewind.LOG.error("[ElephantQA] EXCEPTION", error);
        finish();
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[ElephantQA] {} {} {}", ok ? "PASS" : "FAIL", name, detail);
    }

    private static boolean close(double a, double b) {
        return Math.abs(a - b) < 1E-5;
    }
}
