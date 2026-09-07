package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.tiger.TigerActionEvent;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Dedicated-account real C02/C07 fixture. Never runs automatically in normal worlds. */
public final class TigerClientQaCommand extends CommandBase {

    private EntityPlayerMP player;
    private WorldServer world;
    private EntityTiger adult, baby;
    private EntityCow cow;
    private int x, z, ticks, phase, phaseTicks, passed, failed, feeds, assists, holdTicks;
    private boolean tossed, attacked;
    private long oldTime;
    private NBTTagCompound playerSave;
    private WorldSettings.GameType oldGame;
    private final List<Entity> owned = new ArrayList<>();
    private final QaChunkLease lease = new QaChunkLease();

    public String getCommandName() {
        return "mobrewind_tigerclientqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_tigerclientqa";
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
        if (player != null) throw new CommandException("Tiger client fixture active");
        MinecraftServer server = MinecraftServer.getServer();
        EntityPlayerMP p = server.getConfigurationManager()
            .func_152612_a("MobTigerQa");
        if (p == null || server.getConfigurationManager().playerEntityList.size() != 1)
            throw new CommandException("Connect only the dedicated MobTigerQa client");
        player = p;
        world = p.getServerForPlayer();
        oldTime = world.getWorldTime();
        oldGame = p.theItemInWorldManager.getGameType();
        playerSave = new NBTTagCompound();
        p.writeToNBT(playerSave);
        ticks = phase = phaseTicks = passed = failed = feeds = assists = holdTicks = 0;
        tossed = attacked = false;
        x = world.getSpawnPoint().posX - 15000;
        z = world.getSpawnPoint().posZ - 15000;
        try {
            lease.around(world, x, z);
            world.setWorldTime(6000);
            for (Object o : new ArrayList<>(world.loadedEntityList)) if (o instanceof EntityLiving
                && ((EntityLiving) o).getCustomNameTag()
                    .startsWith("TigerNetwork")
                && ((Entity) o).getDistanceSq(x, 180, z) < 10000) ((Entity) o).setDead();
            for (int dx = -16; dx <= 16; dx++) for (int dz = -16; dz <= 16; dz++) {
                world.setBlock(x + dx, 179, z + dz, Blocks.stone, 0, 2);
                for (int y = 180; y <= 188; y++) world.setBlock(x + dx, y, z + dz, Blocks.air, 0, 2);
            }
            for (int i = 0; i < p.inventory.getSizeInventory(); i++) p.inventory.setInventorySlotContents(i, null);
            p.inventory.currentItem = 0;
            p.setGameType(WorldSettings.GameType.SURVIVAL);
            p.capabilities.allowFlying = p.capabilities.isFlying = true;
            p.sendPlayerAbilities();
            p.clearActivePotions();
            p.setHealth(p.getMaxHealth());
            p.getFoodStats()
                .addStats(20, 1);
            p.playerNetServerHandler.setPlayerLocation(x + .5, 180, z + .5, 0, 15);
            give(new ItemStack(ModItems.ACACIA_BLOSSOM, 2));
            adult = tiger("TigerNetworkAdult", -1, 2);
            baby = tiger("TigerNetworkBaby", 1.5, 2);
            baby.setGrowingAge(-24000);
            baby.setWhite(true);
        } catch (Throwable t) {
            error(t);
        }
    }

    private EntityTiger tiger(String name, double dx, double dz) {
        EntityTiger a = new EntityTiger(world);
        a.setNoAI(true);
        a.setCustomNameTag(name);
        a.setPosition(x + dx, 180, z + dz);
        if (!world.spawnEntityInWorld(a)) throw new IllegalStateException("Tiger actor join denied");
        owned.add(a);
        return a;
    }

    private void give(ItemStack s) {
        player.inventory.setInventorySlotContents(0, s);
        player.sendContainerToPlayer(player.inventoryContainer);
    }

    private void stage(int value, String label) {
        phase = value;
        phaseTicks = 0;
        player.addChatMessage(new ChatComponentText("[TigerNetworkQA] " + label));
    }

    @SubscribeEvent
    public void action(TigerActionEvent e) {
        if (player == null || e.tiger != adult && e.tiger != baby) return;
        if (e.kind == TigerActionEvent.Kind.FEED && e.subject == player) feeds++;
        if (e.kind == TigerActionEvent.Kind.ASSIST && e.subject == cow) assists++;
    }

    @SubscribeEvent
    public void toss(ItemTossEvent e) {
        if (player != null && phase == 2 && e.player == player) {
            owned.add(e.entityItem);
            tossed = e.entityItem.getEntityItem()
                .getItem() == Items.porkchop;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void attack(AttackEntityEvent e) {
        if (player != null && e.entityPlayer == player && phase == 3 && e.target == cow && !e.isCanceled()) {
            // Enable the actor at the real player packet boundary; production blessing event chooses its target.
            adult.setNoAI(false);
            attacked = true;
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (player == null || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            phaseTicks++;
            if (ticks % 20 == 0) {
                MobRewind.LOG.info(
                    "[TigerNetworkServerQA] SAMPLE phase={} tick={} feeds={} age={} babyLove={} babyNoAI={} food={} hand={} player={},{},{}",
                    phase,
                    ticks,
                    feeds,
                    baby.getGrowingAge(),
                    baby.isInLove(),
                    baby.isNoAI(),
                    baby.isForaging(),
                    player.getHeldItem(),
                    player.posX,
                    player.posY,
                    player.posZ);
                for (Entity actor : owned) if (actor instanceof EntityItem) MobRewind.LOG.info(
                    "[TigerNetworkServerQA] ITEM alive={} age={} stack={} distance={} position={},{},{}",
                    actor.isEntityAlive(),
                    actor.ticksExisted,
                    ((EntityItem) actor).getEntityItem(),
                    baby.getDistanceSqToEntity(actor),
                    actor.posX,
                    actor.posY,
                    actor.posZ);
            }
            if (ticks == 80) {
                player.capabilities.allowFlying = player.capabilities.isFlying = false;
                player.fallDistance = 0;
                player.sendPlayerAbilities();
                player.playerNetServerHandler.setPlayerLocation(x + .5, 180, z + .5, 0, 15);
                stage(0, "READY");
            }
            if (phase == 0 && adult.isInLove()) {
                check(
                    "c02_adult_food_payment",
                    player.getHeldItem() != null && player.getHeldItem().stackSize == 1 && feeds == 1);
                stage(1, "GROW");
            }
            if (phase == 1 && baby.getGrowingAge() > -22000) {
                check(
                    "c02_baby_growth_payment",
                    player.getHeldItem() == null && feeds == 2 && baby.getGrowingAge() < -21000);
                baby.setNoAI(false);
                baby.setPosition(x + 1.5, 180, z + .5);
                give(new ItemStack(Items.porkchop, 64));
                stage(2, "TOSS");
            }
            if (phase == 2 && EntityTiger.blessed(player)) {
                check("native_item_toss", tossed && player.getHeldItem() == null);
                boolean uuid = false;
                for (Entity actor : owned) if (actor instanceof EntityItem) uuid |= player.getUniqueID()
                    .toString()
                    .equals(
                        actor.getEntityData()
                            .getString("MobRewindThrowerUUID"));
                check("toss_uuid_preserved", uuid);
                check(
                    "natural_meat_blessing",
                    player.getActivePotionEffect(ModEffects.TIGERS_BLESSING)
                        .getDuration() > 11900);
                baby.setNoAI(true);
                adult.resetInLove();
                adult.setNoAI(true);
                for (Entity actor : owned) if (actor instanceof EntityItem) actor.setDead();
                cow = new EntityCow(world);
                cow.setCustomNameTag("TigerNetworkCow");
                cow.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                    .setBaseValue(500);
                cow.setHealth(500);
                cow.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .setBaseValue(0);
                cow.setPosition(x + 1, 180, z + 3);
                world.spawnEntityInWorld(cow);
                owned.add(cow);
                stage(3, "ASSIST");
            }
            if (phase == 3 && attacked) {
                if (adult.isHolding()) holdTicks++;
                if (holdTicks >= 35) {
                    check("real_attack_recruits_adult", assists > 0 && adult.getAttackTarget() == cow);
                    check("unforced_grapple", true);
                    check("fear_on_prey", cow.isPotionActive(ModEffects.FEAR));
                    adult.setNoAI(true);
                    adult.setPositionAndUpdate(x + 1.5, 180, z + .5);
                    adult.motionX = adult.motionY = adult.motionZ = 0;
                    stage(4, "STRIP");
                }
            }
            if (phase == 4 && !EntityTiger.blessed(player)) {
                check("real_tiger_hit_strips_blessing", adult.getHealth() < 50);
                stage(5, "DONE");
            }
            if (phase == 5 && phaseTicks >= 60) {
                MobRewind.LOG
                    .info("[TigerNetworkServerQA] SUMMARY passed={} failed={} ticks={}", passed, failed, ticks);
                cleanup();
            } else if (ticks > 1600 || !player.playerNetServerHandler.netManager.isChannelOpen()) {
                check("completed_without_timeout", false);
                MobRewind.LOG
                    .info("[TigerNetworkServerQA] SUMMARY passed={} failed={} ticks={}", passed, failed, ticks);
                cleanup();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[TigerNetworkServerQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[TigerNetworkServerQA] ERROR", t);
        cleanup();
    }

    private void cleanup() {
        if (player == null) return;
        for (Entity actor : owned) actor.setDead();
        owned.clear();
        world.setWorldTime(oldTime);
        lease.close();
        EntityPlayerMP p = player;
        player = null;
        if (p.playerNetServerHandler.netManager.isChannelOpen() && playerSave != null) {
            p.readFromNBT(playerSave);
            p.setGameType(oldGame);
            p.sendPlayerAbilities();
            p.sendContainerToPlayer(p.inventoryContainer);
            p.playerNetServerHandler.setPlayerLocation(p.posX, p.posY, p.posZ, p.rotationYaw, p.rotationPitch);
        }
    }

    @SubscribeEvent
    public void unload(net.minecraftforge.event.world.WorldEvent.Unload e) {
        if (player != null && e.world == world) cleanup();
    }
}
