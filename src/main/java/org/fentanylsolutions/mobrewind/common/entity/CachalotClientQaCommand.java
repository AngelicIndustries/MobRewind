package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.item.ItemEcholocator;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Only provisions the dedicated local test account; standard mouse ray/C02/C08 packets drive the checks. */
public final class CachalotClientQaCommand extends CommandBase {

    private EntityPlayerMP player;
    private EntityCachalotWhale whale;
    private final QaChunkLease lease = new QaChunkLease();
    private int ticks, hits, passed, failed, x, z;
    private double hitDamage;
    private boolean locatorUsed;

    @Override
    public String getCommandName() {
        return "mobrewind_cachalotclientqa";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_cachalotclientqa";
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
        if (player != null) throw new CommandException("Fixture already active");
        player = MinecraftServer.getServer()
            .getConfigurationManager()
            .func_152612_a("MobCachalotQa");
        if (player == null) throw new CommandException("Dedicated MobCachalotQa client must be connected");
        WorldServer w = player.getServerForPlayer();
        x = w.getSpawnPoint().posX - 7950;
        z = w.getSpawnPoint().posZ - 7950;
        lease.around(w, x, z);
        w.setWorldTime(6000);
        for (int dx = -28; dx <= 28; dx++) for (int dz = -24; dz <= 24; dz++) for (int y = 139; y <= 174; y++)
            w.setBlock(x + dx, y, z + dz, y == 139 ? Blocks.stone : y <= 150 ? Blocks.water : Blocks.air, 0, 2);
        for (int i = 0; i < player.inventory.getSizeInventory(); i++)
            player.inventory.setInventorySlotContents(i, null);
        player.setGameType(net.minecraft.world.WorldSettings.GameType.SURVIVAL);
        player.addPotionEffect(
            new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.nightVision.id, 2000, 0));
        player.capabilities.allowFlying = true;
        player.capabilities.isFlying = true;
        player.capabilities.disableDamage = true;
        player.sendPlayerAbilities();
        player.playerNetServerHandler.setPlayerLocation(x + 23, 145, z, 90, 0);
        whale = new EntityCachalotWhale(w);
        whale.setPosition(x, 145, z);
        whale.setNoAI(true);
        whale.func_110163_bv();
        whale.setCustomNameTag("CachalotNetworkQa");
        whale.updateParts();
        if (!w.spawnEntityInWorld(whale)) throw new CommandException("Whale fixture rejected");
        ticks = hits = passed = failed = 0;
        hitDamage = 0;
        locatorUsed = false;
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (player != null && e.entityLiving == whale && e.source.getEntity() == player) {
            hits++;
            hitDamage += e.ammount;
            MobRewind.LOG.info("[CachalotNetworkServerQA] packet_hit=" + hits + " damage=" + e.ammount);
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (player == null || e.phase != TickEvent.Phase.END) return;
        ticks++;
        if (ticks == 50) player.playerNetServerHandler
            .setPlayerLocation(whale.headPart.posX + 3, whale.headPart.posY, whale.headPart.posZ, 90, 0);
        if (ticks == 110) player.playerNetServerHandler
            .setPlayerLocation(whale.tail3Part.posX + 2.5, whale.tail3Part.posY, whale.tail3Part.posZ, 90, 30);
        if (ticks == 170) {
            player.playerNetServerHandler.setPlayerLocation(x + 20, 151, z + 18, 90, 0);
            player.inventory.currentItem = 0;
            player.inventory.setInventorySlotContents(0, new ItemStack(ModItems.ENDOLOCATOR));
            player.sendContainerToPlayer(player.inventoryContainer);
            player.worldObj.setBlock(x + 9, 151, z + 18, Blocks.end_portal_frame, 0, 2);
            ItemEcholocator.invalidatePortalCache();
        }
        ItemStack held = player.getHeldItem();
        locatorUsed |= held != null && held.getItem() == ModItems.ENDOLOCATOR && held.getItemDamage() == 1;
        if (ticks >= 340 || !player.playerNetServerHandler.netManager.isChannelOpen()) {
            check("two_standard_part_hits", hits == 2 && hitDamage == 2);
            check("head_id", player.worldObj.getEntityByID(whale.headPart.getEntityId()) == whale.headPart);
            check("tail_id", player.worldObj.getEntityByID(whale.tail3Part.getEntityId()) == whale.tail3Part);
            check("locator_c08_payment", locatorUsed);
            check("survival", whale.isEntityAlive());
            MobRewind.LOG.info("[CachalotNetworkServerQA] SUMMARY passed=" + passed + " failed=" + failed);
            whale.setDead();
            player = null;
            lease.close();
        }
    }

    private void check(String label, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[CachalotNetworkServerQA] " + (ok ? "PASS" : "FAIL") + " " + label);
    }
}
