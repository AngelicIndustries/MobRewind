package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.cachalot.CachalotActionEvent;
import org.fentanylsolutions.mobrewind.api.cachalot.CachalotActionEvent.Kind;
import org.fentanylsolutions.mobrewind.common.item.ItemEcholocator;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Real server transactions plus an unsteered 800-tick pursuit/breathing/parent/breeding fixture. */
public final class CachalotQaCommand extends CommandBase {

    private final List<Entity> owned = new ArrayList<>();
    private final List<QaChunkLease> leases = new ArrayList<>();
    private WorldServer world;
    private FakePlayer player;
    private int x, z, passed, failed, ticks, echoes, mutation, joinMode;
    private int beachPermissions, whaleJoins;
    private boolean active, live, returned, charged, surfaced, slept, bred;
    private Kind veto;
    private EntityLivingBase vetoHurt;
    private EntityCachalotWhale hunter, breather, sleeper, parentA, parentB, juvenile;
    private EntitySquid prey;
    private float lastYaw, maxYaw, maxPitch;
    private double maxSpeed;

    @Override
    public String getCommandName() {
        return "mobrewind_cachalotqa";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_cachalotqa <start|status|cleanup>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        String mode = args.length == 0 ? "status" : args[0];
        if (mode.equals("start")) {
            if (active) throw new CommandException("Finish active fixture first");
            world = MinecraftServer.getServer()
                .worldServerForDimension(0);
            x = world.getSpawnPoint().posX - 7600;
            z = world.getSpawnPoint().posZ - 7600;
            passed = failed = ticks = echoes = mutation = joinMode = 0;
            maxYaw = maxPitch = 0;
            maxSpeed = 0;
            returned = charged = surfaced = slept = bred = false;
            active = true;
            try {
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    QaChunkLease lease = new QaChunkLease();
                    leases.add(lease);
                    lease.around(world, x + dx * 64, z + dz * 64);
                }
                world.setWorldTime(6000);
                for (int dx = -42; dx <= 42; dx++)
                    for (int dz = -42; dz <= 42; dz++) for (int y = 139; y <= 175; y++) world.setBlock(
                        x + dx,
                        y,
                        z + dz,
                        y == 139 || Math.abs(dx) == 42 || Math.abs(dz) == 42 ? Blocks.stone
                            : y <= 158 ? Blocks.water : Blocks.air,
                        0,
                        2);
                player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "CachalotQa"));
                player.playerNetServerHandler = new NetHandlerPlayServer(
                    MinecraftServer.getServer(),
                    new NetworkManager(false),
                    player);
                player.setPosition(x + 1, 145, z);
                world.playerEntities.add(player);
                immediate();
                for (Entity e : owned) e.setDead();
                owned.clear();
                world.playerEntities.remove(player);
                setupLive();
            } catch (Throwable t) {
                error(t);
            }
        } else if (mode.equals("cleanup")) finish();
        sender.addChatMessage(
            new ChatComponentText("CachalotQA active=" + active + " passed=" + passed + " failed=" + failed));
    }

    private <T extends Entity> T add(T e, double dx, double y, double dz) {
        e.setPosition(x + dx, y, z + dz);
        if (e instanceof EntityLiving) ((EntityLiving) e).func_110163_bv();
        if (!world.spawnEntityInWorld(e)) throw new IllegalStateException("fixture rejected");
        owned.add(e);
        return e;
    }

    private EntityCachalotWhale whale(double dx, double y, double dz) {
        EntityCachalotWhale w = add(new EntityCachalotWhale(world), dx, y, dz);
        w.onEntityUpdate();
        w.updateParts();
        return w;
    }

    private EntityCow cow(double dx, double dz) {
        EntityCow c = add(new EntityCow(world) {

            @Override
            protected void updateAITasks() {}

            @Override
            public void moveEntityWithHeading(float a, float b) {}
        }, dx, 145, dz);
        c.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(500);
        c.setHealth(500);
        c.onEntityUpdate();
        return c;
    }

    private static Object get(Object p, String n) throws Exception {
        java.lang.reflect.Field f = p.getClass()
            .getDeclaredField(n);
        f.setAccessible(true);
        return f.get(p);
    }

    private static void set(Object p, String n, Object v) throws Exception {
        java.lang.reflect.Field f = p.getClass()
            .getDeclaredField(n);
        f.setAccessible(true);
        f.set(p, v);
    }

    private static void invoke(Object p, String n) throws Exception {
        java.lang.reflect.Method m = p.getClass()
            .getDeclaredMethod(n);
        m.setAccessible(true);
        m.invoke(p);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < .0001;
    }

    @SubscribeEvent
    public void permission(CachalotActionEvent e) {
        if (!active) return;
        if (e.kind == Kind.BEACH_SPAWN) {
            beachPermissions++;
            owned.add(e.actor);
        }
        if (e.kind == veto) e.setCanceled(true);
        if (mutation == 2 && e.kind == Kind.BREAK_BLOCK) {
            mutation = 0;
            ((EntityCachalotWhale) e.actor).setCharging(false);
        }
        if (mutation == 3 && e.kind == Kind.LOCATE) {
            mutation = 0;
            player.getHeldItem()
                .getTagCompound()
                .setBoolean("Changed", true);
        }
        if (mutation == 1 && e.kind == Kind.FEED) {
            mutation = 0;
            player.getHeldItem()
                .setTagCompound(new NBTTagCompound());
            player.getHeldItem()
                .getTagCompound()
                .setBoolean("changed", true);
        }
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (active && e.entityLiving == vetoHurt) e.setCanceled(true);
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (!active) return;
        if (e.entity instanceof EntityCachalotWhale) whaleJoins++;
        if (!live && e.entity instanceof EntityCachalotWhale
            && ((EntityCachalotWhale) e.entity).isChild()
            && Math.abs(e.entity.posX - x) < 50
            && Math.abs(e.entity.posZ - z) < 50
            && !owned.contains(e.entity)) owned.add(e.entity);
        if (joinMode == 1 && e.entity instanceof EntityItem || joinMode == 2 && e.entity instanceof EntityCachalotEcho
            || joinMode == 3 && e.entity instanceof EntityCachalotWhale) e.setCanceled(true);
        if (live && e.entity instanceof EntityCachalotEcho) {
            echoes++;
            returned |= ((EntityCachalotEcho) e.entity).isReturning();
        }
        if (live && e.entity instanceof EntityCachalotWhale
            && ((EntityCachalotWhale) e.entity).isChild()
            && e.entity != juvenile) {
            bred = true;
            owned.add(e.entity);
        }
    }

    private void immediate() throws Exception {
        EntityCachalotWhale p = whale(0, 145, 0);
        check(
            "stats",
            p.getMaxHealth() == 160 && p.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getAttributeValue() == 30
                && near(
                    p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue(),
                    1.2F)
                && p.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                    .getAttributeValue() == 1,
            "160/30/1.2/1");
        check("adult_box", p.width == 9 && p.height == 4, "9x4");
        check(
            "water_spawn_cap",
            p.isCreatureType(net.minecraft.entity.EnumCreatureType.waterCreature, true)
                && !p.isCreatureType(net.minecraft.entity.EnumCreatureType.creature, true),
            "native water cap, not farm animals");
        check(
            "parts",
            p.whaleParts.length == 6 && p.headPart.width == 3 && p.headPart.height == 3.5 && p.tail3Part.height == .7F,
            "six native parts");
        p.setGrowingAge(-24000);
        p.updateParts();
        check("baby_box", p.width == 4.5 && p.height == 2 && p.headPart.width == 1.5, "half");
        p.setGrowingAge(0);
        p.updateParts();
        p.setAlbino(true);
        check(
            "albino",
            p.getMaxHealth() == 230 && p.getHealth() == 230
                && p.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getAttributeValue() == 45,
            "230/45");
        p.setHealth(101);
        p.setAlbino(true);
        check("albino_idempotent", p.getHealth() == 101 && p.getMaxHealth() == 230, "no free heal/reset");
        NBTTagCompound saved = new NBTTagCompound();
        p.writeToNBT(saved);
        EntityCachalotWhale loaded = new EntityCachalotWhale(world);
        loaded.readFromNBT(saved);
        check(
            "albino_saved_health",
            loaded.isAlbino() && loaded.getHealth() == 101 && loaded.getMaxHealth() == 230,
            "OG overwrites with230");
        p.setAlbino(false);
        p.setHealth(100);
        p.setNoAI(true);
        p.ticksExisted = 200;
        p.onLivingUpdate();
        check("self_heal", p.getHealth() == 102, "2/200 evenNoAI");
        p.setNoAI(false);
        p.setAir(500);
        p.onEntityUpdate();
        check("underwater_air", p.getAir() == 499, "one tick air=" + p.getAir());
        world.setWorldTime(19000);
        check("sleep_day1", p.sleepTime(), "19000");
        world.setWorldTime(43000);
        check("sleep_day2", p.sleepTime(), "modulo correction");
        world.setWorldTime(18000);
        check("sleep_boundary", !p.sleepTime(), "exclusive");
        world.setWorldTime(6000);
        check(
            "wheat_breed",
            p.isBreedingItem(new ItemStack(Items.wheat)) && !p.isBreedingItem(new ItemStack(Items.fish)),
            "inherited OG wheat");
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, new ItemStack(Items.wheat, 8));
        veto = Kind.FEED;
        check("feed_veto", !p.interact(player) && player.getHeldItem().stackSize == 8 && !p.isInLove(), "no payment");
        veto = null;
        mutation = 1;
        check(
            "feed_mutation",
            !p.interact(player) && player.getHeldItem().stackSize == 8 && !p.isInLove(),
            "deep NBT freshness");
        check("wheat_payment", p.interact(player) && p.isInLove() && player.getHeldItem().stackSize == 7, "one wheat");
        p.resetInLove();
        p.setNoAI(true);
        check("noai_feed", !p.interact(player) && player.getHeldItem().stackSize == 7, "no new payments");
        p.setNoAI(false);
        p.setGrowingAge(-24000);
        check("baby_feed", p.interact(player) && p.getGrowingAge() == -21600, "modern 10percent growth");
        p.setGrowingAge(0);
        EntityCachalotWhale partner = whale(2, 145, 0);
        p.func_146082_f(player);
        partner.func_146082_f(player);
        veto = Kind.BREED;
        check("breed_veto", !p.breedWith(partner) && p.isInLove() && partner.isInLove(), "protected actual birth");
        veto = null;
        joinMode = 3;
        check(
            "breed_join_veto",
            !p.breedWith(partner) && p.getGrowingAge() == 0
                && partner.getGrowingAge() == 0
                && p.isInLove()
                && partner.isInLove(),
            "cooldown/love rollback");
        joinMode = 0;
        p.setAlbino(true);
        boolean born = p.breedWith(partner);
        check(
            "birth",
            born && p.getGrowingAge() == 6000 && partner.getGrowingAge() == 6000 && !p.isInLove(),
            "accepted=" + born
                + " ages="
                + p.getGrowingAge()
                + ","
                + partner.getGrowingAge()
                + " distance="
                + p.getDistanceSqToEntity(partner));
        p.setGrowingAge(0);
        partner.setDead();
        p.setAlbino(false);
        p.setPosition(x, 145, z);
        p.updateParts();
        EntityCow victim = cow(0, 6);
        p.setAttackTarget(victim);
        p.setCharging(true);
        p.chargeProgress = 6;
        check(
            "charge30",
            p.chargeHit(victim) && victim.getHealth() == 470 && p.getChargeCooldown() == 100,
            "accepted exact hit");
        p.setAlbino(true);
        victim.hurtResistantTime = 0;
        p.setCharging(true);
        p.chargeProgress = 6;
        check("charge45", p.chargeHit(victim) && victim.getHealth() == 425, "albino");
        vetoHurt = victim;
        victim.func_146082_f(player);
        victim.hurtResistantTime = 0;
        victim.motionX = .02;
        victim.motionY = .03;
        victim.motionZ = .04;
        p.setCharging(true);
        p.chargeProgress = 6;
        int count = p.getPendingCount();
        check(
            "damage_veto",
            !p.chargeHit(victim) && victim.getHealth() == 425
                && near(victim.motionX, .02)
                && near(victim.motionY, .03)
                && near(victim.motionZ, .04)
                && victim.hurtResistantTime == 0
                && p.getPendingCount() == count,
            "no impulse/hurtlock/tooth");
        check("rejected_hit_love", victim.isInLove(), "canceled damage does not consume paid breeding state");
        victim.resetInLove();
        vetoHurt = null;
        veto = Kind.HIT;
        p.setCharging(true);
        check("hit_permission", !p.chargeHit(victim) && victim.getHealth() == 425, "species permission");
        veto = null;
        p.setNoAI(true);
        check("noai_hit", !p.chargeHit(victim), "brain disabled");
        p.setNoAI(false);
        check(
            "part_damage",
            p.headPart.attackEntityFrom(DamageSource.causeMobDamage(victim), 1),
            "native damage route");
        check("part_ids", world.getEntityByID(p.headPart.getEntityId()) == p.headPart, "native WorldServer ID map");
        p.setAttackTarget(victim);
        int epoch = p.getEchoEpoch();
        check("wrong_epoch", !p.receiveEcho(victim.getUniqueID(), epoch + 1), "stale target generation");
        check("wrong_target", !p.receiveEcho(UUID.randomUUID(), epoch), "target UUID");
        check("echo_accept", p.receiveEcho(victim.getUniqueID(), epoch) && p.hasReceivedEcho(), "bound acknowledgment");
        EntityCachalotWhale stranger = whale(20, 145, 20);
        EntityCachalotEcho echo = add(new EntityCachalotEcho(world, p, victim, epoch), 0, 145, 10);
        echo.setReturning(true);
        check("foreign_whale_echo", !echo.impact(stranger), "source incorrectly accepts");
        check("own_whale_echo", echo.impact(p) && echo.isDead, "actual owner");
        EntityCachalotEcho stale = new EntityCachalotEcho(world, p, victim, epoch);
        p.setAttackTarget(null);
        check("retarget_echo", !stale.impact(victim), "old outgoing echo cannot authorize new target");
        EntityCachalotEcho normal = add(new EntityCachalotEcho(world, p, victim, p.getEchoEpoch()), 0, 170, 0);
        normal.onUpdate();
        check("echo_dry", normal.isDead, "water requirement");
        EntityCachalotEcho visual = add(new EntityCachalotEcho(world, player, true, true), 0, 170, 0);
        visual.setThrowableHeading(1, 0, 0, .4F, 0);
        visual.onUpdate();
        check(
            "player_echo",
            !visual.isDead && visual.isPlayerLaunched()
                && visual.isGreen()
                && visual.isFasterAnimation()
                && near(visual.motionX, .396),
            ".4*.99 noclip");
        NBTTagCompound enbt = new NBTTagCompound();
        visual.writeToNBT(enbt);
        EntityCachalotEcho el = new EntityCachalotEcho(world);
        el.readFromNBT(enbt);
        check(
            "echo_nbt_flags",
            el.isPlayerLaunched() && el.isGreen() && el.isFasterAnimation() && el.getEchoAge() == visual.getEchoAge(),
            "all behavior flags persisted");
        for (int i = 0; i < 100; i++) visual.onUpdate();
        check("echo_lifetime", visual.isDead, "bounded100");
        p.setAttackTarget(null);
        p.setBeached(true);
        p.setNoAI(true);
        check("beached_current", p.isPushedByWater(), "water can rescue");
        p.setNoAI(false);
        p.setBeached(false);
        set(p, "lastAggressor", null);
        set(p, "hasRewardedPlayer", false);
        set(p, "rewardPlayer", player.getUniqueID());
        joinMode = 1;
        invoke(p, "brain");
        invoke(p, "deliverPending");
        check(
            "reward_outbox",
            p.hasRewardedPlayer() && p.getPendingCount() > 0,
            "accepted reward obligation survives canceled join");
        int pending = p.getPendingCount();
        NBTTagCompound reward = new NBTTagCompound();
        p.writeToNBT(reward);
        EntityCachalotWhale recovery = new EntityCachalotWhale(world);
        recovery.readFromNBT(reward);
        check(
            "reward_saved",
            recovery.hasRewardedPlayer() && recovery.getPendingCount() == pending,
            "paid output durable");
        joinMode = 0;
        p.setNoAI(true);
        invoke(p, "deliverPending");
        check("reward_retry_noai", p.getPendingCount() == pending - 1, "outstanding payment allowed withNoAI");
        p.setNoAI(false);
        p.setBeached(false);
        world.setBlock(x, 145, z, Blocks.ice, 0, 2);
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "false");
        p.breakBlocks();
        check("ice_grief_veto", world.getBlock(x, 145, z) == Blocks.ice, "gamerule");
        world.getGameRules()
            .setOrCreateGameRule("mobGriefing", "true");
        veto = Kind.BREAK_BLOCK;
        p.breakBlocks();
        check("block_permission", world.getBlock(x, 145, z) == Blocks.ice, "species claim hook");
        veto = null;
        p.breakBlocks();
        check("ice_above127", world.getBlock(x, 145, z) == Blocks.water, "actual worldheight and ice replacement");
        set(p, "blockBreakCounter", 0);
        world.setBlock(x, 145, z, Blocks.planks, 0, 2);
        p.setCharging(false);
        p.breakBlocks();
        check("idle_wood_intact", world.getBlock(x, 145, z) == Blocks.planks, "onlychargewood");
        p.setAttackTarget(victim);
        p.setCharging(true);
        p.breakBlocks();
        check("charge_wood", world.isAirBlock(x, 145, z), "chargewood permission+config");
        world.setBlock(x, 145, z, Blocks.water, 0, 2);
        // EFR converts vanilla boats on EntityJoinWorld; exercise native contract separately, then real EFR boats.
        EntityBoat boat = new EntityBoat(world);
        boat.setPosition(x, 145, z + 5);
        victim.mountEntity(boat);
        List<ItemStack> drops = new ArrayList<>();
        veto = Kind.BREAK_BOAT;
        check(
            "boat_veto",
            !CachalotBoatDestruction.breakBoat(p, victim, drops) && !boat.isDead && drops.isEmpty(),
            "exact boat protected");
        veto = null;
        check(
            "boat_once",
            CachalotBoatDestruction.breakBoat(p, victim, drops) && boat.isDead
                && victim.ridingEntity == null
                && drops.size() == 2
                && drops.get(0).stackSize == 3
                && drops.get(1).stackSize == 2,
            "3planks+2sticks no boat duplicate");
        ganymedes01.etfuturum.entities.EntityNewBoat efr = add(
            new ganymedes01.etfuturum.entities.EntityNewBoat(world),
            0,
            145,
            5);
        victim.mountEntity(efr);
        drops.clear();
        check(
            "efr_boat",
            CachalotBoatDestruction.breakBoat(p, victim, drops) && efr.isDead
                && victim.ridingEntity == null
                && drops.size() == 2,
            "exact installed provider");
        BeachedCachalotSpawner.Data state = new BeachedCachalotSpawner.Data("qa");
        state.initialized = true;
        state.delay = 1200;
        state.chance = 35;
        state.timer = 19;
        state.lastWhale = UUID.randomUUID()
            .toString();
        NBTTagCompound n = new NBTTagCompound();
        state.writeToNBT(n);
        BeachedCachalotSpawner.Data savedState = new BeachedCachalotSpawner.Data("qa2");
        savedState.readFromNBT(n);
        check(
            "storm_schedule_nbt",
            savedState.delay == 1200 && savedState.chance == 35
                && savedState.timer == 19
                && savedState.lastWhale.equals(state.lastWhale),
            "keys match");
        check(
            "fuel12800",
            net.minecraft.tileentity.TileEntityFurnace.getItemBurnTime(new ItemStack(ModItems.AMBERGRIS)) == 12800,
            "actual native hook64items");
        check(
            "locator_uses",
            ModItems.ECHOLOCATOR.getMaxDamage() == 100 && ModItems.ENDOLOCATOR.getMaxDamage() == 25,
            "100/25");
        player.setPosition(x, 170, z);
        world.setBlock(x + 5, 170, z, Blocks.end_portal_frame, 0, 2);
        ItemEcholocator.invalidatePortalCache();
        long began = System.nanoTime();
        ChunkPosition portal = ItemEcholocator.nearestPortal(world, x, 170, z, 128);
        check(
            "end_portal_index",
            portal != null && portal.chunkPosX == x + 5 && portal.chunkPosY == 170,
            "loadedsectioncache timeMs=" + (System.nanoTime() - began) / 1000000.0);
        ItemStack locator = new ItemStack(ModItems.ENDOLOCATOR);
        player.inventory.setInventorySlotContents(0, locator);
        joinMode = 2;
        ModItems.ENDOLOCATOR.onItemRightClick(locator, world, player);
        check("locator_join_veto", locator.getItemDamage() == 0, "no charge on canceled echo spawn");
        joinMode = 0;
        player.getEntityData()
            .setLong("MobRewindEndolocatorReady", 0);
        ModItems.ENDOLOCATOR.onItemRightClick(locator, world, player);
        check("locator_damage", locator.getItemDamage() == 1, "one accepted use");
        ModItems.ENDOLOCATOR.onItemRightClick(locator, world, player);
        check("locator_cooldown", locator.getItemDamage() == 1, "five ticks");
        player.getEntityData()
            .setLong("MobRewindEndolocatorReady", 0);
        player.capabilities.isCreativeMode = true;
        ModItems.ENDOLOCATOR.onItemRightClick(locator, world, player);
        check("creative_locator", locator.getItemDamage() == 1, "creative no wear");
        player.capabilities.isCreativeMode = false;
        check(
            "baby_orca_prey",
            org.fentanylsolutions.mobrewind.api.orca.OrcaPreyRegistry.isPrey(juvenileFixture())
                && !org.fentanylsolutions.mobrewind.api.orca.OrcaPreyRegistry.isPrey(p),
            "only young whales");
        additional(p, victim);
    }

    private void additional(EntityCachalotWhale p, EntityCow victim) throws Exception {
        ganymedes01.etfuturum.entities.EntityNewBoatWithChest chest = add(
            new ganymedes01.etfuturum.entities.EntityNewBoatWithChest(world),
            0,
            145,
            5);
        ItemStack cargo = new ItemStack(Items.diamond, 7);
        cargo.setStackDisplayName("Cachalot QA cargo");
        chest.setInventorySlotContents(4, cargo);
        victim.mountEntity(chest);
        List<ItemStack> drops = new ArrayList<>();
        veto = Kind.BREAK_BOAT;
        check(
            "chest_boat_veto",
            !CachalotBoatDestruction.breakBoat(p, victim, drops) && chest.getStackInSlot(4) == cargo && drops.isEmpty(),
            "cargo untouched");
        veto = null;
        check(
            "chest_boat_contents_once",
            CachalotBoatDestruction.breakBoat(p, victim, drops) && chest.isDead
                && chest.getStackInSlot(4) == null
                && drops.size() == 4
                && ItemStack.areItemStacksEqual(drops.get(2), cargo)
                && drops.get(3)
                    .getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.chest),
            "NBT cargo plus single chest in outbox");
        check(
            "chest_boat_no_repeat",
            !CachalotBoatDestruction.breakBoat(p, victim, drops) && drops.size() == 4,
            "already destroyed");
        ganymedes01.etfuturum.entities.EntityNewBoat boat = add(
            new ganymedes01.etfuturum.entities.EntityNewBoat(world),
            0,
            145,
            5);
        ganymedes01.etfuturum.entities.EntityNewBoatSeat seat = add(
            new ganymedes01.etfuturum.entities.EntityNewBoatSeat(world, boat),
            0,
            145,
            5);
        boat.setSeat(seat);
        EntityCow driver = cow(0, 5);
        driver.mountEntity(boat);
        victim.mountEntity(seat);
        drops.clear();
        check(
            "efr_second_passenger",
            CachalotBoatDestruction.breakBoat(p, victim, drops) && boat.isDead
                && victim.ridingEntity == null
                && driver.ridingEntity == null
                && drops.size() == 2,
            "seat resolves exact parent and both riders dismount");
        p.setPosition(x, 145, z);
        p.setAttackTarget(victim);
        p.setCharging(true);
        set(p, "blockBreakCounter", 0);
        world.setBlock(x, 145, z, Blocks.planks, 0, 2);
        mutation = 2;
        p.breakBlocks();
        check(
            "block_charge_mutation",
            world.getBlock(x, 145, z) == Blocks.planks,
            "listener stopped charge before wood destruction");
        world.setBlock(x, 145, z, Blocks.water, 0, 2);
        // A real enclosed, dark air cell exercises the cache instead of random-search luck.
        int cx = x + 25, cy = 166, cz = z + 25;
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++)
            for (int c = -1; c <= 1; c++) world.setBlock(cx + a, cy + b, cz + c, Blocks.stone, 0, 2);
        world.setBlock(cx, cy, cz, Blocks.air, 0, 2);
        world.setLightValue(net.minecraft.world.EnumSkyBlock.Sky, cx, cy, cz, 0);
        world.setLightValue(net.minecraft.world.EnumSkyBlock.Block, cx, cy, cz, 0);
        ItemStack cave = new ItemStack(ModItems.ECHOLOCATOR);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("ValidCavePos", true);
        tag.setInteger("CaveDimension", world.provider.dimensionId);
        tag.setInteger("CaveX", cx);
        tag.setInteger("CaveY", cy);
        tag.setInteger("CaveZ", cz);
        cave.setTagCompound(tag);
        player.inventory.setInventorySlotContents(0, cave);
        ChunkPosition found = ((ItemEcholocator) ModItems.ECHOLOCATOR).find(world, player, cave);
        check(
            "cave_cache_valid_air",
            found != null && found.chunkPosX == cx && found.chunkPosY == cy && found.chunkPosZ == cz,
            "retains valid dark air; source inverted this test");
        mutation = 3;
        ModItems.ECHOLOCATOR.onItemRightClick(cave, world, player);
        check("locator_nbt_mutation", cave.getItemDamage() == 0 && tag.getBoolean("Changed"), "deep hand freshness");
        player.getEntityData()
            .setLong("MobRewindEcholocatorReady", 0);
        ModItems.ECHOLOCATOR.onItemRightClick(cave, world, player);
        check(
            "normal_locator_use",
            cave.getItemDamage() == 1 && cave.getTagCompound()
                .getInteger("CaveY") == cy,
            "accepted normal echo and cache payment");
        world.setBlock(cx, cy, cz, Blocks.stone, 0, 2);
        found = ((ItemEcholocator) ModItems.ECHOLOCATOR).find(world, player, cave);
        check(
            "cave_cache_obstructed",
            found == null || found.chunkPosX != cx || found.chunkPosY != cy || found.chunkPosZ != cz,
            "does not retain blocked destination");
        // Exercise the real beach-spawn transaction independently of its random weather schedule.
        for (int a = -5; a <= 5; a++) for (int c = -5; c <= 5; c++) for (int b = 139; b <= 174; b++)
            world.setBlock(cx + a, b, cz + c, b == 139 ? Blocks.sand : Blocks.air, 0, 2);
        BeachedCachalotSpawner.Data data = new BeachedCachalotSpawner.Data("qa_beach");
        data.chance = 75;
        // The earlier wrong-receiver echo whale occupies this corner. Remove that owned fixture
        // before testing a new spawn, and witness the callback so a precondition rejection cannot pass.
        net.minecraft.util.AxisAlignedBB area = net.minecraft.util.AxisAlignedBB
            .getBoundingBox(cx - 5, 140, cz - 5, cx + 6, 147, cz + 6);
        for (Entity e : owned) if (e.boundingBox.intersectsWith(area)) e.setDead();
        int permissionsBefore = beachPermissions, joinsBefore = whaleJoins;
        boolean spawning = world.getGameRules()
            .getGameRuleBooleanValue("doMobSpawning");
        world.getGameRules()
            .setOrCreateGameRule("doMobSpawning", "true");
        veto = Kind.BEACH_SPAWN;
        check(
            "beach_permission",
            !BeachedCachalotSpawner.attempt(world, player, cx, 140, cz, data) && data.chance == 75
                && data.lastWhale.isEmpty()
                && beachPermissions == permissionsBefore + 1,
            "denied spawn leaves bookkeeping untouched");
        veto = null;
        joinMode = 3;
        check(
            "beach_join_veto",
            !BeachedCachalotSpawner.attempt(world, player, cx, 140, cz, data) && data.chance == 75
                && data.lastWhale.isEmpty()
                && whaleJoins == joinsBefore + 1,
            "join denial is not success");
        joinMode = 0;
        world.setBlock(cx + 3, 144, cz, Blocks.stone, 0, 2);
        check(
            "beach_full_body_clearance",
            !BeachedCachalotSpawner.attempt(world, player, cx, 140, cz, data),
            "side obstacle, not just spawn-column test");
        world.setBlock(cx + 3, 144, cz, Blocks.air, 0, 2);
        net.minecraft.util.AxisAlignedBB spawnBox = net.minecraft.util.AxisAlignedBB
            .getBoundingBox(cx - 4, 140.01, cz - 4, cx + 5, 146.5, cz + 5);
        MobRewind.LOG.info(
            "[CachalotQA] BEACH geometry blocks=" + world.func_147461_a(spawnBox)
                + " liquid="
                + world.isAnyLiquid(spawnBox)
                + " entities="
                + world.getEntitiesWithinAABBExcludingEntity(null, spawnBox)
                + " clearEntities="
                + world.checkNoEntityCollision(spawnBox)
                + " support="
                + world.getBlock(cx, 139, cz)
                + " loaded="
                + world.checkChunksExist(cx - 5, 139, cz - 5, cx + 5, 147, cz + 5)
                + " gamerule="
                + world.getGameRules()
                    .getGameRuleBooleanValue("doMobSpawning")
                + " player="
                + player.isEntityAlive());
        check(
            "beach_accepted",
            BeachedCachalotSpawner.attempt(world, player, cx, 140, cz, data) && !data.lastWhale.isEmpty()
                && data.chance == org.fentanylsolutions.mobrewind.config.MobConfig.beachedCachalotWhaleSpawnChance,
            "accepted real whale and UUID");
        EntityCachalotWhale spawned = null;
        for (Entity e : owned) if (e.getUniqueID()
            .toString()
            .equals(data.lastWhale)) spawned = (EntityCachalotWhale) e;
        check(
            "beach_spawn_state",
            spawned != null && spawned.isBeached()
                && spawned.isDespawnBeach()
                && spawned.getGrowingAge() == 0
                && near(spawned.posY, 142.5),
            "adult, home/despawn source placement");
        world.getGameRules()
            .setOrCreateGameRule("doMobSpawning", Boolean.toString(spawning));
        for (int a = -5; a <= 5; a++) for (int c = -5; c <= 5; c++) for (int b = 139; b <= 174; b++)
            world.setBlock(cx + a, b, cz + c, b == 139 ? Blocks.stone : b <= 158 ? Blocks.water : Blocks.air, 0, 2);
    }

    private EntityCachalotWhale juvenileFixture() {
        EntityCachalotWhale child = new EntityCachalotWhale(world);
        child.setGrowingAge(-24000);
        return child;
    }

    private void setupLive() {
        hunter = whale(-22, 145, -22);
        hunter.rotationYaw = hunter.prevRotationYaw = 170;
        hunter.setTrace(true);
        prey = add(new EntitySquid(world) {

            @Override
            public void onLivingUpdate() {
                motionX = motionY = motionZ = 0;
            }
        }, -22, 145, 15);
        prey.getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(1000);
        prey.setHealth(1000);
        hunter.setAttackTarget(prey);
        breather = whale(24, 150, -24);
        breather.setAir(100);
        sleeper = whale(24, 142, 24);
        parentA = whale(-5, 145, 25);
        parentB = whale(-3, 145, 25);
        parentA.func_146082_f(player);
        parentB.func_146082_f(player);
        juvenile = whale(17, 145, 12);
        juvenile.setGrowingAge(-24000);
        live = true;
        lastYaw = hunter.rotationYaw;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (!active || !live || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            charged |= hunter.isCharging();
            surfaced |= breather.getAir() > 3000;
            slept |= sleeper.isSleeping();
            maxYaw = Math.max(maxYaw, Math.abs(MathHelper.wrapAngleTo180_float(hunter.rotationYaw - lastYaw)));
            lastYaw = hunter.rotationYaw;
            maxPitch = Math.max(maxPitch, Math.abs(hunter.rotationPitch));
            maxSpeed = Math.max(
                maxSpeed,
                Math.sqrt(
                    hunter.motionX * hunter.motionX + hunter.motionY * hunter.motionY
                        + hunter.motionZ * hunter.motionZ));
            if (ticks == 500) {
                world.setWorldTime(43000);
                sleeper.setAttackTarget(null);
            }
            if (ticks % 40 == 0) MobRewind.LOG.info(
                "[CachalotQA] BREED tick=" + ticks
                    + " distance="
                    + parentA.getDistanceSqToEntity(parentB)
                    + " ages="
                    + parentA.getGrowingAge()
                    + ","
                    + parentB.getGrowingAge()
                    + " love="
                    + parentA.isInLove()
                    + ","
                    + parentB.isInLove()
                    + " targets="
                    + parentA.getAttackTarget()
                    + ","
                    + parentB.getAttackTarget()
                    + " beached="
                    + parentA.isBeached()
                    + ","
                    + parentB.isBeached()
                    + " times="
                    + get(parentA, "breedTime")
                    + ","
                    + get(parentB, "breedTime")
                    + " mates="
                    + get(parentA, "mate")
                    + ","
                    + get(parentB, "mate"));
            if (ticks % 40 == 0) MobRewind.LOG.info(
                "[CachalotQA] LIVE tick=" + ticks
                    + " preyHP="
                    + prey.getHealth()
                    + " echoes="
                    + echoes
                    + " returned="
                    + returned
                    + " yaw="
                    + maxYaw
                    + " pitch="
                    + maxPitch
                    + " speed="
                    + maxSpeed
                    + " breath="
                    + breather.getAir()
                    + " bred="
                    + bred
                    + " sleep="
                    + slept);
            if (ticks >= 800) {
                check("live_echo", echoes > 0 && returned, "outgoing+return actuals=" + echoes);
                check("live_charge", charged, "autonomous");
                check("live_hunt", prey.getHealth() < 1000, "HP=" + prey.getHealth());
                check("live_breathe", surfaced, "air=" + breather.getAir());
                check("live_breed", bred, "actual protected birth");
                check("live_sleep_day2", slept, "43000");
                check("live_yaw", maxYaw <= 6.001, "max=" + maxYaw);
                check("live_pitch", maxPitch <= 45.001, "max=" + maxPitch);
                check("live_speed", maxSpeed < 1.85 && Double.isFinite(maxSpeed), "max=" + maxSpeed);
                check(
                    "live_survival",
                    hunter.isEntityAlive() && breather.isEntityAlive() && hunter.getHealth() == 160,
                    "no shore/falldamage");
                finish();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void check(String name, boolean ok, String detail) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[CachalotQA] " + (ok ? "PASS" : "FAIL") + " " + name + " " + detail);
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[CachalotQA] ERROR", t);
        finish();
    }

    private void finish() {
        active = live = false;
        veto = null;
        vetoHurt = null;
        joinMode = mutation = 0;
        MobRewind.LOG.info("[CachalotQA] SUMMARY passed=" + passed + " failed=" + failed);
        for (Entity e : new ArrayList<>(owned)) e.setDead();
        owned.clear();
        if (world != null && player != null) world.playerEntities.remove(player);
        for (QaChunkLease lease : leases) lease.close();
        leases.clear();
    }
}
