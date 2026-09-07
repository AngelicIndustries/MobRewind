package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Only nine moving chunks per active server-authorized session. No persistent forced-chunk footprint. */
public final class FalconryChunkLease {

    private static final Set<FalconryChunkLease> ACTIVE = new HashSet<>();
    private ForgeChunkManager.Ticket ticket;
    private World world;
    private Set<ChunkCoordIntPair> chunks = new HashSet<>();
    private final FalconryChunkWatch watch = new FalconryChunkWatch();
    private long returnUntil;
    private int centerX, centerZ;

    private static Object mod() {
        return Loader.instance()
            .getIndexedModList()
            .get(MobRewind.MODID)
            .getMod();
    }

    public static void register() {
        ForgeChunkManager.setForcedChunkLoadingCallback(
            mod(),
            (tickets, w) -> { for (ForgeChunkManager.Ticket t : tickets) ForgeChunkManager.releaseTicket(t); });
        MinecraftForge.EVENT_BUS.register(new FalconryChunkLease());
    }

    public int size() {
        return chunks.size();
    }

    public boolean changedChunk(EntityBaldEagle a) {
        return (MathHelper.floor_double(a.posX) >> 4) != centerX || (MathHelper.floor_double(a.posZ) >> 4) != centerZ;
    }

    public void returnFlight(EntityBaldEagle a) {
        if (ticket != null && a.isEntityAlive()
            && !a.isNoAI()
            && a.isLaunched()
            && a.owner() != null
            && a.owner()
                .isEntityAlive()
            && a.owner().worldObj == a.worldObj
            && a.getDistanceSqToEntity(a.owner()) > 1024) {
            if (returnUntil == 0) returnUntil = a.worldObj.getTotalWorldTime() + 600;
            watch.close();
        } else close();
    }

    public void around(EntityBaldEagle a) {
        boolean returning = returnUntil > a.worldObj.getTotalWorldTime() && a.isLaunched()
            && !a.isNoAI()
            && a.owner() != null
            && a.owner()
                .isEntityAlive()
            && a.owner().worldObj == a.worldObj
            && a.getDistanceSqToEntity(a.owner()) > 1024;
        if (a.worldObj.isRemote || !a.isControlled() && !returning || !a.isEntityAlive()) {
            close();
            return;
        }
        if (ticket == null) {
            world = a.worldObj;
            ticket = ForgeChunkManager.requestTicket(mod(), world, ForgeChunkManager.Type.NORMAL);
            if (ticket == null) {
                a.endControl();
                return;
            }
            ticket.setChunkListDepth(9);
            ACTIVE.add(this);
        }
        if (world != a.worldObj) {
            close();
            a.endControl();
            return;
        }
        int x = MathHelper.floor_double(a.posX) >> 4, z = MathHelper.floor_double(a.posZ) >> 4;
        centerX = x;
        centerZ = z;
        Set<ChunkCoordIntPair> next = new HashSet<>();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) next.add(new ChunkCoordIntPair(x + dx, z + dz));
        for (ChunkCoordIntPair old : chunks) if (!next.contains(old)) ForgeChunkManager.unforceChunk(ticket, old);
        for (ChunkCoordIntPair c : next) if (!chunks.contains(c)) {
            ForgeChunkManager.forceChunk(ticket, c);
            ((WorldServer) world).theChunkProviderServer.loadChunk(c.chunkXPos, c.chunkZPos);
        }
        chunks = next;
        if (a.isControlled()) {
            returnUntil = 0;
            watch.update(a);
        } else watch.close();
    }

    public void close() {
        watch.close();
        if (ticket != null) ForgeChunkManager.releaseTicket(ticket);
        ticket = null;
        returnUntil = 0;
        world = null;
        chunks.clear();
        ACTIVE.remove(this);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload e) {
        for (FalconryChunkLease l : new ArrayList<>(ACTIVE)) if (l.world == e.world) l.close();
    }
}
