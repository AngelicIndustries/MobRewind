package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.block.TileEntityCapsid;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Dedicated QA account only. Provisioning is server-side; attacks and item uses arrive through ordinary client packets.
 */
public final class EnderiophageClientQaCommand extends CommandBase {

    private EntityPlayerMP player;
    private EntityCow host;
    private EntityEnderiophage target;
    private TileEntityCapsid capsid;
    private final List<Entity> owned = new ArrayList<>();
    private final QaChunkLease lease = new QaChunkLease();
    private int x, z, ticks, hits, rockets, boosts, passed, failed;
    private boolean inserted;
    private double maxBoostSpeed;

    @Override
    public String getCommandName() {
        return "mobrewind_enderiophageclientqa";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_enderiophageclientqa";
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
        if (player != null) throw new CommandException("Fixture active");
        player = MinecraftServer.getServer()
            .getConfigurationManager()
            .func_152612_a("MobPhageQa");
        if (player == null) throw new CommandException("Dedicated MobPhageQa client must be connected");
        WorldServer w = player.getServerForPlayer();
        x = w.getSpawnPoint().posX - 11000;
        z = w.getSpawnPoint().posZ - 11000;
        lease.around(w, x, z);
        ticks = hits = rockets = boosts = passed = failed = 0;
        inserted = false;
        maxBoostSpeed = 0;
        for (int dx = -24; dx <= 24; dx++) for (int dz = -24; dz <= 24; dz++) for (int y = 177; y <= 190; y++)
            w.setBlock(x + dx, y, z + dz, y < 180 ? Blocks.end_stone : Blocks.air, 0, 2);
        for (int i = 0; i < player.inventory.getSizeInventory(); i++)
            player.inventory.setInventorySlotContents(i, null);
        player.setGameType(WorldSettings.GameType.SURVIVAL);
        player.capabilities.disableDamage = false;
        player.sendPlayerAbilities();
        player.playerNetServerHandler.setPlayerLocation(x + 3, 180, z + 5, 180, 0);
        host = new EntityCow(w);
        host.setPosition(x - 4, 180, z);
        host.setCustomNameTag("PhageNetworkHost");
        w.spawnEntityInWorld(host);
        owned.add(host);
        for (int i = 0; i < 4; i++) {
            EntityEnderiophage p = new EntityEnderiophage(w);
            p.setPosition(host.posX, host.posY, host.posZ);
            p.setCustomNameTag("PhageNetworkAttached" + i);
            w.spawnEntityInWorld(p);
            owned.add(p);
            check("setup_attach_" + i, p.tryAttach(host));
            p.setNoAI(true);
            p.setVariant(i % 3);
        }
        target = new EntityEnderiophage(w);
        target.setPosition(x + 3, 180, z + 2);
        target.setNoAI(true);
        target.setCustomNameTag("PhageNetworkTarget");
        w.spawnEntityInWorld(target);
        owned.add(target);
        w.setBlock(x + 1, 180, z + 4, ModBlocks.CAPSID, 0, 2);
        capsid = (TileEntityCapsid) w.getTileEntity(x + 1, 180, z + 4);
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, new ItemStack(Items.diamond, 2));
        player.sendContainerToPlayer(player.inventoryContainer);
    }

    @SubscribeEvent
    public void hurt(LivingHurtEvent e) {
        if (player != null && e.entityLiving == target && e.source.getEntity() == player) {
            hits++;
            MobRewind.LOG.info("[PhageNetworkServerQA] C02 hit damage={}", e.ammount);
        }
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (player != null && e.world == player.worldObj
            && e.entity instanceof EntityEnderiophageRocket
            && Math.abs(e.entity.posX - x) <= 64
            && Math.abs(e.entity.posZ - z) <= 64) {
            EntityEnderiophageRocket r = (EntityEnderiophageRocket) e.entity;
            if (r.isBoosting()) boosts++;
            else rockets++;
            owned.add(r);
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (player == null || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            host.setPosition(x - 4, 180, z);
            host.motionX = host.motionY = host.motionZ = 0;
            inserted |= capsid.getStackInSlot(0) != null && capsid.getStackInSlot(0)
                .getItem() == Items.diamond && capsid.getStackInSlot(0).stackSize == 1;
            if (ticks == 110) {
                player.inventory.setInventorySlotContents(0, new ItemStack(ModItems.ENDERIOPHAGE_ROCKET, 2));
                player.sendContainerToPlayer(player.inventoryContainer);
            }
            if (ticks == 190) {
                Item elytra = GameRegistry.findItem("etfuturum", "elytra");
                if (elytra != null && player instanceof ganymedes01.etfuturum.elytra.IElytraPlayer) {
                    player.inventory.armorInventory[2] = new ItemStack(elytra);
                    player.inventory.setInventorySlotContents(0, new ItemStack(ModItems.ENDERIOPHAGE_ROCKET, 2));
                    player.playerNetServerHandler.setPlayerLocation(x + 5, 220, z + 15, 0, 0);
                    player.onGround = false;
                    player.motionY = -.1;
                    ((ganymedes01.etfuturum.elytra.IElytraPlayer) player).etfu$setElytraFlying(true);
                    player.sendContainerToPlayer(player.inventoryContainer);
                } else MobRewind.LOG.info("[PhageNetworkServerQA] SKIP exact Elytra provider unavailable");
            }
            if (ticks > 190 && boosts > 0) maxBoostSpeed = Math.max(
                maxBoostSpeed,
                Math.sqrt(
                    player.motionX * player.motionX + player.motionY * player.motionY
                        + player.motionZ * player.motionZ));
            if (ticks >= 330 || !player.playerNetServerHandler.netManager.isChannelOpen()) {
                check("c02_damage", hits == 1 && target.getHealth() == 19);
                check("c08_capsid_insert", inserted);
                check("c08_ground_rocket", rockets == 1);
                check("c08_gliding_rocket", boosts == 1);
                check("elytra_acceleration", maxBoostSpeed > .75);
                check("survival", player.isEntityAlive());
                MobRewind.LOG.info(
                    "[PhageNetworkServerQA] SUMMARY passed={} failed={} boostSpeed={}",
                    passed,
                    failed,
                    maxBoostSpeed);
                cleanup();
            }
        } catch (Throwable t) {
            MobRewind.LOG.error("[PhageNetworkServerQA] ERROR", t);
            cleanup();
        }
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[PhageNetworkServerQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void cleanup() {
        for (Entity o : owned) o.setDead();
        owned.clear();
        if (capsid != null && capsid.getWorldObj()
            .getTileEntity(capsid.xCoord, capsid.yCoord, capsid.zCoord) == capsid) {
            capsid.setInventorySlotContents(0, null);
            capsid.getWorldObj()
                .setBlockToAir(capsid.xCoord, capsid.yCoord, capsid.zCoord);
        }
        player = null;
        lease.close();
    }
}
