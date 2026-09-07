package org.fentanylsolutions.mobrewind.common.entity;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Console-only setup for the dedicated automated client account; never changes an ordinary player's inventory. */
public final class KangarooWindowQaCommand extends CommandBase {

    private EntityPlayerMP player;
    private EntityKangaroo roo, baby;
    private final QaChunkLease lease = new QaChunkLease();
    private int ticks, passed, failed;
    private boolean opened, removed, restored, ejected;

    @Override
    public String getCommandName() {
        return "mobrewind_kangaroowindowqa";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/mobrewind_kangaroowindowqa";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 4;
    }

    public void registerTickHandler() {
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (player != null) throw new CommandException("Window fixture already active");
        player = MinecraftServer.getServer()
            .getConfigurationManager()
            .func_152612_a("MobKangarooQa");
        if (player == null) throw new CommandException("Dedicated MobKangarooQa client must be connected");
        WorldServer world = player.getServerForPlayer();
        int x = world.getSpawnPoint().posX - 7200, z = world.getSpawnPoint().posZ - 7200;
        lease.around(world, x, z);
        world.setWorldTime(6000);
        for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) for (int y = 179; y <= 187; y++)
            world.setBlock(x + dx, y, z + dz, y == 179 ? Blocks.grass : Blocks.air, 0, 2);
        for (int i = 0; i < player.inventory.getSizeInventory(); i++)
            player.inventory.setInventorySlotContents(i, null);
        player.capabilities.isCreativeMode = true;
        player.capabilities.disableDamage = true;
        player.sendPlayerAbilities();
        player.setPositionAndUpdate(x, 180, z - 3);
        player.rotationYaw = 0;
        roo = new EntityKangaroo(world);
        roo.setPosition(x, 180, z);
        roo.setTamed(true);
        roo.func_152115_b(
            player.getUniqueID()
                .toString());
        roo.setCustomNameTag("KangarooTraceWindow");
        roo.rotationYaw = roo.prevRotationYaw = roo.renderYawOffset = roo.prevRenderYawOffset = roo.rotationYawHead = roo.prevRotationYawHead = 180;
        // Isolated render/container subject: keep an upright parent without adding autonomous movement.
        roo.setCommand(1);
        roo.tasks.taskEntries.clear();
        roo.targetTasks.taskEntries.clear();
        roo.func_110163_bv();
        roo.kangarooInventory.setInventorySlotContents(0, new ItemStack(Items.diamond_sword));
        roo.kangarooInventory.setInventorySlotContents(1, new ItemStack(Items.diamond_helmet));
        roo.kangarooInventory.setInventorySlotContents(2, new ItemStack(Items.diamond_chestplate));
        roo.kangarooInventory.setInventorySlotContents(3, new ItemStack(Items.apple, 4));
        world.spawnEntityInWorld(roo);
        baby = new EntityKangaroo(world);
        baby.setPosition(x, 180, z);
        baby.setGrowingAge(-24000);
        baby.setNoAI(true);
        baby.func_110163_bv();
        world.spawnEntityInWorld(baby);
        baby.mountEntity(roo);
        ticks = passed = failed = 0;
        opened = removed = restored = ejected = false;
        MobRewind.LOG.info("[KangarooWindowServerQA] READY parent={} baby={}", roo.getEntityId(), baby.getEntityId());
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || player == null) return;
        ticks++;
        opened |= roo.getPouchTick() == -1;
        ejected |= opened && baby.ridingEntity == null;
        removed |= opened && roo.kangarooInventory.getStackInSlot(0) == null;
        restored |= removed && roo.getHeldItem() != null
            && roo.getHeldItem()
                .getItem() == Items.diamond_sword;
        if (ticks >= 360 || player.playerNetServerHandler.netManager.isChannelOpen() == false) {
            check("client_open", opened);
            check("baby_ejected", ejected);
            check("client_removed_weapon", removed);
            check("client_restored_weapon", restored);
            int swords = 0;
            for (int i = 0; i < 9; i++) {
                ItemStack s = roo.kangarooInventory.getStackInSlot(i);
                if (s != null && s.getItem() == Items.diamond_sword) swords += s.stackSize;
            }
            for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
                ItemStack s = player.inventory.getStackInSlot(i);
                if (s != null && s.getItem() == Items.diamond_sword) swords += s.stackSize;
            }
            check("single_sword_conserved", swords == 1);
            check("closed_pouch", roo.getPouchTick() == 0);
            MobRewind.LOG.info("[KangarooWindowServerQA] SUMMARY passed={} failed={}", passed, failed);
            roo.setDead();
            baby.setDead();
            player = null;
            lease.close();
        }
    }

    private void check(String label, boolean ok) {
        if (ok) passed++;
        else failed++;
        MobRewind.LOG.info("[KangarooWindowServerQA] {} {}", ok ? "PASS" : "FAIL", label);
    }
}
