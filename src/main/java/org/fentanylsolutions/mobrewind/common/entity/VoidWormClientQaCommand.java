package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.item.ModItems;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Dedicated-account real C08 full-duration use and native S07/S08 portal roundtrip, not FakePlayer emulation. */
public final class VoidWormClientQaCommand extends CommandBase {

    private EntityPlayerMP player;
    private WorldServer start, end;
    private NBTTagCompound saved;
    private WorldSettings.GameType oldGame;
    private long oldTime;
    private final QaChunkLease lease = new QaChunkLease();
    private final List<Entity> owned = new ArrayList<>();
    private EntityVoidPortal outgoing, incoming;
    private int x, z, phase, age, ticks, passed, failed;

    public String getCommandName() {
        return "mobrewind_voidwormclientqa";
    }

    public String getCommandUsage(ICommandSender s) {
        return "/mobrewind_voidwormclientqa";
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
        if (player != null) throw new CommandException("Void Worm client fixture already active");
        EntityPlayerMP p = MinecraftServer.getServer()
            .getConfigurationManager()
            .func_152612_a("MobWormQa");
        if (p == null || p.dimension != 0
            || MinecraftServer.getServer()
                .getConfigurationManager().playerEntityList.size() != 1)
            throw new CommandException("Connect only dedicated MobWormQa in Overworld");
        player = p;
        start = p.getServerForPlayer();
        end = MinecraftServer.getServer()
            .worldServerForDimension(1);
        saved = new NBTTagCompound();
        p.writeToNBT(saved);
        oldGame = p.theItemInWorldManager.getGameType();
        oldTime = start.getWorldTime();
        start.setWorldTime(6000);
        x = start.getSpawnPoint().posX - 18000;
        z = start.getSpawnPoint().posZ - 18000;
        phase = age = ticks = passed = failed = 0;
        try {
            lease.around(start, x, z);
            lease.around(end, x, z);
            for (WorldServer w : new WorldServer[] { start, end }) for (int dx = -25; dx <= 25; dx++)
                for (int dz = -25; dz <= 25; dz++) w.setBlock(x + dx, 219, z + dz, Blocks.stone, 0, 2);
            for (int i = 0; i < p.inventory.getSizeInventory(); i++) p.inventory.setInventorySlotContents(i, null);
            p.inventory.currentItem = 0;
            p.setGameType(WorldSettings.GameType.SURVIVAL);
            p.capabilities.allowFlying = p.capabilities.isFlying = true;
            p.sendPlayerAbilities();
            p.setHealth(p.getMaxHealth());
            p.setSpawnChunk(new ChunkCoordinates(x + 15, 220, z + 10), true, 0);
            p.playerNetServerHandler.setPlayerLocation(x + .5, 220, z - 8, 0, -12);
            EntityVoidWorm head = new EntityVoidWorm(start);
            head.setNoAI(true);
            head.setSegmentCount(6);
            head.setCustomNameTag("WormNetworkHead");
            head.setPosition(x, 224, z + 8);
            start.spawnEntityInWorld(head);
            for (int i = 0; i < 6; i++) {
                start.setBlock(x - 8 + i * 3, 220, z + 2, ModBlocks.VOID_WORM_BEAK, i | 8, 3);
                start.setBlock(x - 8 + i * 3, 220, z + 4, ModBlocks.VOID_WORM_EFFIGY, i, 3);
            }
            outgoing = EntityVoidPortal.createPair(
                p,
                start,
                Vec3.createVectorHelper(x + 20, 222, z),
                2,
                end,
                Vec3.createVectorHelper(x, 222, z),
                3,
                2000,
                false,
                () -> true);
            if (outgoing == null) throw new IllegalStateException("Fixture pair rejected");
            incoming = outgoing.getLoadedSister();
            EntityVoidPortal.createPair(
                p,
                start,
                Vec3.createVectorHelper(x - 8, 222, z + 10),
                2,
                start,
                Vec3.createVectorHelper(x - 18, 222, z + 10),
                3,
                2000,
                true,
                () -> true);
            for (ItemStack stack : new ItemStack[] { new ItemStack(ModItems.MYSTERIOUS_WORM),
                new ItemStack(ModItems.SHATTERED_DIMENSIONAL_CARVER), new ItemStack(ModBlocks.VOID_WORM_BEAK),
                new ItemStack(ModBlocks.VOID_WORM_EFFIGY) }) {
                net.minecraft.entity.item.EntityItem item = new net.minecraft.entity.item.EntityItem(
                    start,
                    x - 4 + owned.size() % 9,
                    221,
                    z - 2,
                    stack);
                item.delayBeforeCanPickup = 2000;
                owned.add(item);
                start.spawnEntityInWorld(item);
            }
            p.sendContainerToPlayer(p.inventoryContainer);
        } catch (Throwable error) {
            error(error);
        }
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent e) {
        if (player != null && (e.entity instanceof IVoidWormEntity || e.entity instanceof EntityVoidPortal))
            owned.add(e.entity);
    }

    private void stage(int next, String name) {
        phase = next;
        age = 0;
        player.addChatMessage(new ChatComponentText("[WormNetworkQA] " + name));
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (player == null || e.phase != TickEvent.Phase.END) return;
        try {
            ticks++;
            age++;
            if (ticks == 30) stage(0, "READY");
            if (phase == 0 && age == 140) {
                player.inventory.setInventorySlotContents(0, new ItemStack(ModItems.DIMENSIONAL_CARVER));
                player.sendContainerToPlayer(player.inventoryContainer);
                stage(1, "CARVE");
            }
            if (phase == 1 && age > 260) {
                check(
                    "c08_full_charge_paid_once",
                    player.getHeldItem() != null && player.getHeldItem()
                        .getItemDamage() == 1 && !player.isUsingItem());
                player.clearItemInUse();
                stage(2, "OUT");
                player.timeUntilPortal = 0;
                player.playerNetServerHandler.setPlayerLocation(outgoing.posX, outgoing.posY, outgoing.posZ, 0, 0);
            }
            if (phase == 2 && age == 100) {
                check(
                    "real_player_end_transfer",
                    player.dimension == 1 && player.worldObj == end
                        && end.playerEntities.contains(player)
                        && !start.playerEntities.contains(player)
                        && player.getDistanceSq(x + .5, 222.5, z + 2.5) < 16);
                stage(3, "BACK");
                player.timeUntilPortal = 0;
                player.playerNetServerHandler.setPlayerLocation(incoming.posX, incoming.posY, incoming.posZ, 180, 0);
            }
            if (phase == 3 && age == 100) {
                check(
                    "real_player_return_membership_inventory",
                    player.dimension == 0 && player.worldObj == start
                        && start.playerEntities.contains(player)
                        && !end.playerEntities.contains(player)
                        && player.getHeldItem() != null
                        && player.getHeldItem()
                            .getItemDamage() == 1);
                stage(4, "DONE");
            }
            if (phase == 4 && age == 70) {
                MobRewind.LOG.info("[WormNetworkServerQA] SUMMARY passed={} failed={}", passed, failed);
                cleanup();
            } else if (ticks > 1200 || !player.playerNetServerHandler.netManager.isChannelOpen()) {
                check("completed_without_timeout", false);
                cleanup();
            }
        } catch (Throwable error) {
            error(error);
        }
    }

    private void check(String name, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[WormNetworkServerQA] {} {}", ok ? "PASS" : "FAIL", name);
    }

    private void error(Throwable error) {
        failed++;
        MobRewind.LOG.error("[WormNetworkServerQA] ERROR", error);
        cleanup();
    }

    private void cleanup() {
        if (player == null) return;
        EntityPlayerMP p = player;
        player = null;
        for (Entity entity : owned) entity.setDead();
        owned.clear();
        for (int i = 0; i < 6; i++) {
            start.setBlockToAir(x - 8 + i * 3, 220, z + 2);
            start.setBlockToAir(x - 8 + i * 3, 220, z + 4);
        }
        start.setWorldTime(oldTime);
        if (p.dimension == 0 && p.playerNetServerHandler.netManager.isChannelOpen()) {
            p.readFromNBT(saved);
            p.setGameType(oldGame);
            p.sendPlayerAbilities();
            p.sendContainerToPlayer(p.inventoryContainer);
            p.playerNetServerHandler.setPlayerLocation(p.posX, p.posY, p.posZ, p.rotationYaw, p.rotationPitch);
        }
        lease.close();
    }
}
