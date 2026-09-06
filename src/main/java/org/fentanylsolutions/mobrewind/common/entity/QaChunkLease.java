package org.fentanylsolutions.mobrewind.common.entity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.common.Loader;

/** Debug fixtures must run in fresh, playerless worlds too; loading a chunk alone does not keep it ticking. */
final class QaChunkLease {

    private final Map<WorldServer, ForgeChunkManager.Ticket> tickets = new HashMap<>();
    private final Map<WorldServer, Set<ChunkCoordIntPair>> chunks = new HashMap<>();

    void around(WorldServer world, int x, int z) {
        ForgeChunkManager.Ticket ticket = tickets.get(world);
        if (ticket == null) {
            Object mod = Loader.instance()
                .getIndexedModList()
                .get(MobRewind.MODID)
                .getMod();
            ticket = ForgeChunkManager.requestTicket(mod, world, ForgeChunkManager.Type.NORMAL);
            if (ticket == null)
                throw new IllegalStateException("No chunk ticket for QA dimension " + world.provider.dimensionId);
            tickets.put(world, ticket);
            chunks.put(world, new HashSet<ChunkCoordIntPair>());
        }
        Set<ChunkCoordIntPair> desired = new HashSet<>();
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) desired.add(new ChunkCoordIntPair((x >> 4) + dx, (z >> 4) + dz));
        Set<ChunkCoordIntPair> previous = chunks.get(world);
        for (ChunkCoordIntPair chunk : previous)
            if (!desired.contains(chunk)) ForgeChunkManager.unforceChunk(ticket, chunk);
        for (ChunkCoordIntPair chunk : desired) {
            if (!previous.contains(chunk)) ForgeChunkManager.forceChunk(ticket, chunk);
            world.theChunkProviderServer.loadChunk(chunk.chunkXPos, chunk.chunkZPos);
        }
        chunks.put(world, desired);
        world.resetUpdateEntityTick();
    }

    void close() {
        for (ForgeChunkManager.Ticket ticket : tickets.values()) ForgeChunkManager.releaseTicket(ticket);
        tickets.clear();
        chunks.clear();
    }
}
