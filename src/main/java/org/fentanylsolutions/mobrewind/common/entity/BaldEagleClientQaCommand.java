package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.api.baldeagle.BaldEagleActionEvent;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Connected dedicated account; only fixture provisioning is synthetic, all actions use the normal client paths. */
public final class BaldEagleClientQaCommand extends CommandBase {

    private EntityPlayerMP player;
    private EntityBaldEagle eagle;
    private EntityCow prey, witness;
    private long oldTime;
    private WorldServer world;
    private int x, z, oldRadius, ticks, launches, controls, returned, finalReturn, phase, passed, failed;
    private boolean targetSelected, sawRemote, sawWatch, sawLease, sawReturnLease, released;
    private double maxDistance;

    public String getCommandName() {
        return "mobrewind_eagleclientqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_eagleclientqa";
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

    public void processCommand(ICommandSender s, String[] args) {
        if (player != null) throw new CommandException("Fixture active");
        MinecraftServer server = MinecraftServer.getServer();
        EntityPlayerMP p = server.getConfigurationManager()
            .func_152612_a("MobEagleQa");
        if (p == null || server.getConfigurationManager().playerEntityList.size() != 1)
            throw new CommandException("Only the dedicated MobEagleQa client may be connected");
        player = p;
        world = p.getServerForPlayer();
        oldRadius = FalconryChunkWatch.radius(world);
        oldTime = world.getWorldTime();
        world.setWorldTime(6000);
        world.getPlayerManager()
            .func_152622_a(3);
        x = world.getSpawnPoint().posX - 13000;
        z = world.getSpawnPoint().posZ - 13000;
        for (Object o : new java.util.ArrayList<>(world.loadedEntityList))
            if (o instanceof net.minecraft.entity.EntityLiving
                && ((net.minecraft.entity.EntityLiving) o).getCustomNameTag()
                    .startsWith("EagleNetwork")
                && ((net.minecraft.entity.Entity) o).getDistanceSq(x, 180, z) < 40000)
                ((net.minecraft.entity.Entity) o).setDead();
        ticks = launches = controls = returned = finalReturn = phase = passed = failed = 0;
        targetSelected = sawRemote = sawWatch = sawLease = sawReturnLease = released = false;
        maxDistance = 0;
        // Bounded disposable runway, no QA forced-chunk lease: production falconry must keep itself alive.
        for (int dx = -20; dx <= 20; dx++) for (int dz = -20; dz <= 180; dz++) {
            world.setBlock(x + dx, 179, z + dz, Blocks.stone, 0, 2);
            for (int y = 180; y <= 190; y++) world.setBlock(x + dx, y, z + dz, Blocks.air, 0, 2);
        }
        for (int i = 0; i < player.inventory.getSizeInventory(); i++)
            player.inventory.setInventorySlotContents(i, null);
        player.inventory.currentItem = 0;
        player.setGameType(WorldSettings.GameType.SURVIVAL);
        // Legacy clients can fall through not-yet-received terrain during a far fixture teleport.
        player.capabilities.allowFlying = player.capabilities.isFlying = true;
        player.sendPlayerAbilities();
        player.setHealth(player.getMaxHealth());
        player.addPotionEffect(new PotionEffect(Potion.nightVision.id, 2000, 0));
        player.playerNetServerHandler.setPlayerLocation(x + .5, 180, z + .5, 0, 0);
        give(ModItems.FALCONRY_GLOVE);
        eagle = new EntityBaldEagle(world);
        eagle.setTamed(true);
        eagle.func_152115_b(
            player.getUniqueID()
                .toString());
        eagle.setCommand(2);
        eagle.setCustomNameTag("EagleNetworkTarget");
        eagle.setPosition(x + .5, 180, z + 2.5);
        world.spawnEntityInWorld(eagle);
        prey = new EntityCow(world);
        prey.setPosition(x + .5, 180, z + 8.5);
        prey.setHealth(1);
        prey.setCustomNameTag("EagleNetworkPrey");
        world.spawnEntityInWorld(prey);
        witness = new EntityCow(world);
        witness.setPosition(x + 5.5, 180, z + 103.5);
        witness.setCustomNameTag("EagleNetworkWitness");
        world.spawnEntityInWorld(witness);
        player.addChatMessage(new net.minecraft.util.ChatComponentText("[EagleNetworkQA] READY"));
    }

    private void give(net.minecraft.item.Item item) {
        player.inventory.setInventorySlotContents(0, new ItemStack(item));
        player.sendContainerToPlayer(player.inventoryContainer);
    }

    @SubscribeEvent
    public void action(BaldEagleActionEvent e) {
        if (player == null || e.eagle != eagle) return;
        if (e.kind == BaldEagleActionEvent.Kind.LAUNCH) launches++;
        if (e.kind == BaldEagleActionEvent.Kind.CONTROL) controls++;
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (player == null || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            witness.setPosition(x + 5.5, 180, z + 103.5);
            witness.motionX = witness.motionY = witness.motionZ = 0;
            if (ticks == 80) {
                player.fallDistance = 0;
                player.playerNetServerHandler.setPlayerLocation(x + .5, 180, z + .5, 0, 0);
                player.capabilities.allowFlying = player.capabilities.isFlying = false;
                player.sendPlayerAbilities();
            }
            if (prey.isEntityAlive()) {
                prey.setPosition(x + .5, 180, z + 8.5);
                prey.motionX = prey.motionY = prey.motionZ = 0;
            }
            targetSelected |= launches == 1 && eagle.getAttackTarget() == prey;
            double d = eagle.getDistanceToEntity(player);
            if (eagle.isControlled()) {
                maxDistance = Math.max(maxDistance, d);
                if (d > 100) {
                    sawRemote = true;
                    sawLease |= eagle.leasedChunks() == 9;
                    sawWatch |= world.getPlayerManager()
                        .isPlayerWatchingChunk(
                            player,
                            MathHelper.floor_double(eagle.posX) >> 4,
                            MathHelper.floor_double(eagle.posZ) >> 4);
                }
            }
            if (sawRemote && !eagle.isControlled()) {
                released = true;
                sawReturnLease |= d > 32 && eagle.leasedChunks() == 9;
            }
            if (launches == 1 && !prey.isEntityAlive() && eagle.isPerched() && phase == 0 && ++returned >= 40) {
                check("unhooded_server_ray_target", targetSelected);
                check("unforced_kill_and_return", true);
                give(ModItems.FALCONRY_HOOD);
                phase = 1;
            }
            if (phase == 1 && eagle.hasCap()) {
                check("c02_hood_payment", player.getHeldItem() == null);
                give(ModItems.FALCONRY_GLOVE);
                phase = 2;
            }
            if (phase == 2 && released && eagle.isPerched() && ++finalReturn >= 40) {
                check("two_normal_launch_requests", launches == 2);
                check("control_packets", controls > 100);
                check("beyond_normal_view_distance", sawRemote);
                check("remote_chunk_subscription", sawWatch);
                check("bounded_nine_chunk_lease", sawLease);
                check("return_kept_alive", sawReturnLease);
                check("return_releases_lease", eagle.leasedChunks() == 0);
                check("camera_tracking_origin_released", FalconryTracking.offset(eagle, player, 999, true) == 999);
                check(
                    "normal_player_chunk_preserved",
                    world.getPlayerManager()
                        .isPlayerWatchingChunk(player, x >> 4, z >> 4));
                check("owner_stayed_put", player.getDistanceSq(x + .5, 180, z + .5) < 1);
                check("owner_alive", player.isEntityAlive());
                phase = 3;
                eagle.setCustomNameTag("EagleNetworkDone");
                MobRewind.LOG.info(
                    "[EagleNetworkServerQA] SUMMARY passed={} failed={} ticks={} maxDistance={} controls={}",
                    passed,
                    failed,
                    ticks,
                    maxDistance,
                    controls);
            }
            if (ticks % 100 == 0) MobRewind.LOG.info(
                "[EagleNetworkServerQA] SAMPLE tick={} phase={} launches={} perched={} control={} distance={} lease={} hp={}",
                ticks,
                phase,
                launches,
                eagle.isPerched(),
                eagle.isControlled(),
                d,
                eagle.leasedChunks(),
                prey.getHealth());
            if (ticks >= 1600 || !player.playerNetServerHandler.netManager.isChannelOpen()) {
                if (phase != 3) check("completed_without_timeout", false);
                cleanup();
            }
        } catch (Throwable t) {
            MobRewind.LOG.error("[EagleNetworkServerQA] ERROR", t);
            cleanup();
        }
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[EagleNetworkServerQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void cleanup() {
        if (eagle != null) eagle.setDead();
        if (prey != null) prey.setDead();
        if (witness != null) witness.setDead();
        world.setWorldTime(oldTime);
        world.getPlayerManager()
            .func_152622_a(oldRadius);
        player = null;
    }

    @SubscribeEvent
    public void unload(net.minecraftforge.event.world.WorldEvent.Unload e) {
        if (player != null && e.world == world) cleanup();
    }
}
