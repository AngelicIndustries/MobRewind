package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Dedicated-account C02 interactions, tracked NPC sting/cure, and the installed provider's real flight packet. */
public final class HawkClientQaCommand extends CommandBase {

    private EntityPlayerMP player;
    private WorldServer w;
    private EntityTarantulaHawk adult, baby;
    private EntitySpider spider;
    private int x, z, ticks, phase, age, passed, failed, glidingTicks;
    private NBTTagCompound playerSave;
    private WorldSettings.GameType oldGame;
    private long oldTime;
    private final List<Entity> owned = new ArrayList<>();
    private final QaChunkLease lease = new QaChunkLease();

    public String getCommandName() {
        return "mobrewind_hawkclientqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_hawkclientqa";
    }

    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    public void processCommand(ICommandSender s, String[] args) {
        if (player != null) throw new CommandException("Hawk client fixture active");
        EntityPlayerMP p = MinecraftServer.getServer()
            .getConfigurationManager()
            .func_152612_a("MobHawkQa");
        if (p == null || MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList.size() != 1)
            throw new CommandException("Connect only dedicated MobHawkQa client");
        player = p;
        w = p.getServerForPlayer();
        playerSave = new NBTTagCompound();
        p.writeToNBT(playerSave);
        oldGame = p.theItemInWorldManager.getGameType();
        oldTime = w.getWorldTime();
        w.setWorldTime(6000);
        ticks = phase = age = passed = failed = glidingTicks = 0;
        x = w.getSpawnPoint().posX - 16000;
        z = w.getSpawnPoint().posZ - 16000;
        try {
            lease.around(w, x, z);
            for (int dx = -20; dx <= 20; dx++) for (int dz = -20; dz <= 20; dz++) for (int y = 176; y <= 192; y++)
                w.setBlock(x + dx, y, z + dz, y < 179 ? Blocks.stone : y == 179 ? Blocks.sand : Blocks.air, 0, 2);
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
            adult = hawk("HawkNetworkAdult", -1, 2);
            NBTTagCompound n = new NBTTagCompound();
            adult.writeToNBT(n);
            n.setInteger("SpiderFeedings", 25);
            adult.readFromNBT(n);
            baby = hawk("HawkNetworkBaby", 1.5, 2);
            baby.setGrowingAge(-24000);
            baby.setNether(true);
            baby.setTamed(true);
            baby.func_152115_b(
                p.getUniqueID()
                    .toString());
            give(new ItemStack(Items.spider_eye, 2));
        } catch (Throwable t) {
            error(t);
        }
    }

    private EntityTarantulaHawk hawk(String name, double dx, double dz) {
        EntityTarantulaHawk a = new EntityTarantulaHawk(w);
        a.setNoAI(true);
        a.setCustomNameTag(name);
        a.func_110163_bv();
        a.setPosition(x + dx, 180, z + dz);
        if (!w.spawnEntityInWorld(a)) throw new IllegalStateException("Fixture join denied");
        owned.add(a);
        return a;
    }

    private void give(ItemStack s) {
        player.inventory.setInventorySlotContents(0, s);
        player.sendContainerToPlayer(player.inventoryContainer);
    }

    private void stage(int i, String label) {
        phase = i;
        age = 0;
        player.addChatMessage(new ChatComponentText("[HawkNetworkQA] " + label));
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (player == null || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            age++;
            if (ticks == 25) stage(0, "READY");
            if (phase == 0 && adult.isTamed()) {
                check(
                    "c02_tame_single_payment",
                    adult.isOwner(player) && player.getHeldItem() != null && player.getHeldItem().stackSize == 1);
                give(new ItemStack(Items.fermented_spider_eye, 2));
                stage(1, "GROW");
            }
            if (phase == 1 && baby.getGrowingAge() > -22000) {
                check("c02_baby_growth_once", player.getHeldItem() != null && player.getHeldItem().stackSize == 1);
                give(null);
                stage(2, "COMMAND");
            }
            if (phase == 2 && adult.getCommand() == 1) {
                check("c02_owner_command", true);
                adult.setCommand(0);
                spider = new EntitySpider(w);
                spider.func_110163_bv();
                spider.setCustomNameTag("HawkNetworkSpider");
                spider.setPosition(x, 180, z + 4);
                if (!w.spawnEntityInWorld(spider)) throw new IllegalStateException("Spider join denied");
                owned.add(spider);
                adult.setNoAI(false);
                adult.setAttackTarget(spider);
                stage(3, "STING");
            }
            if (phase == 3 && spider.isPotionActive(ModEffects.DEBILITATING_STING) && age > 60) {
                check("natural_sting_on_tracked_spider", spider.getHealth() < 16);
                adult.setNoAI(true);
                stage(4, "STUNG");
            }
            if (phase == 4 && age == 60) {
                spider.removePotionEffect(ModEffects.DEBILITATING_STING.id);
                stage(5, "CURED");
            }
            if (phase == 5 && age == 50) {
                check("cure_restores_spider_motion", spider.getAIMoveSpeed() > 0);
                spider.setDead();
                player.setCurrentItemOrArmor(3, new ItemStack(ModItems.TARANTULA_HAWK_ELYTRA));
                player.sendContainerToPlayer(player.inventoryContainer);
                player.capabilities.isFlying = false;
                player.sendPlayerAbilities();
                player.motionX = player.motionY = player.motionZ = 0;
                player.playerNetServerHandler.setPlayerLocation(x + .5, 245, z + .5, 0, 0);
                stage(6, "GLIDE");
            }
            if (phase == 6) {
                if (org.fentanylsolutions.mobrewind.api.enderiophage.EnderiophageRegistry.gliding(player))
                    glidingTicks++;
                if (age == 120) {
                    ItemStack wings = player.getEquipmentInSlot(3);
                    check("provider_packet_started_glide", glidingTicks >= 60);
                    check(
                        "source_flight_durability",
                        wings != null && wings.getItemDamage() >= 3 && wings.getItemDamage() <= 7);
                    check("glide_survival", player.isEntityAlive());
                    stage(7, "DONE");
                }
            }
            if (phase == 7 && age >= 60) {
                MobRewind.LOG.info(
                    "[HawkNetworkServerQA] SUMMARY passed={} failed={} glidingTicks={}",
                    passed,
                    failed,
                    glidingTicks);
                cleanup();
            } else if (ticks > 1400 || !player.playerNetServerHandler.netManager.isChannelOpen()) {
                check("completed_without_timeout", false);
                cleanup();
            }
        } catch (Throwable t) {
            error(t);
        }
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[HawkNetworkServerQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void error(Throwable t) {
        failed++;
        MobRewind.LOG.error("[HawkNetworkServerQA] ERROR", t);
        cleanup();
    }

    private void cleanup() {
        if (player == null) return;
        w.setWorldTime(oldTime);
        for (Entity e : owned) e.setDead();
        owned.clear();
        lease.close();
        EntityPlayerMP p = player;
        player = null;
        if (p.playerNetServerHandler.netManager.isChannelOpen()) {
            p.readFromNBT(playerSave);
            p.setGameType(oldGame);
            p.sendPlayerAbilities();
            p.sendContainerToPlayer(p.inventoryContainer);
            p.playerNetServerHandler.setPlayerLocation(p.posX, p.posY, p.posZ, p.rotationYaw, p.rotationPitch);
        }
    }
}
