package org.fentanylsolutions.mobrewind.common.entity;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.PlayerManager;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldServer;

import org.fentanylsolutions.mobrewind.MobRewind;

import cpw.mods.fml.relauncher.ReflectionHelper;

/** Subscribe the owner to the camera's actual chunks: forced server ticking alone does not send terrain/entities. */
final class FalconryChunkWatch {

    private static final Method WATCHER = ReflectionHelper.findMethod(
        PlayerManager.class,
        null,
        new String[] { "getOrCreateChunkWatcher", "func_72690_a" },
        int.class,
        int.class,
        boolean.class);
    private static final Class<?> WATCHER_CLASS = WATCHER.getReturnType();
    private static final Method ADD = ReflectionHelper
        .findMethod(WATCHER_CLASS, null, new String[] { "addPlayer", "func_73255_a" }, EntityPlayerMP.class),
        REMOVE = ReflectionHelper
            .findMethod(WATCHER_CLASS, null, new String[] { "removePlayer", "func_73252_b" }, EntityPlayerMP.class);
    private static final Field PLAYERS = ReflectionHelper
        .findField(WATCHER_CLASS, "playersWatchingChunk", "field_73263_b"),
        RADIUS = ReflectionHelper.findField(PlayerManager.class, "playerViewRadius", "field_72698_e");
    private final Set<ChunkCoordIntPair> added = new HashSet<>();
    private EntityPlayerMP player;
    private WorldServer world;

    public void update(EntityBaldEagle a) {
        // Legacy entity interpolation checks a 32-block neighbourhood and terrain meshers need
        // neighbour chunks. Send a 5x5 data window while only forcing the inner 3x3 to tick.
        Set<ChunkCoordIntPair> chunks = new HashSet<>();
        int cx = MathHelper.floor_double(a.posX) >> 4, cz = MathHelper.floor_double(a.posZ) >> 4;
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) chunks.add(new ChunkCoordIntPair(cx + dx, cz + dz));
        if (!(a.owner() instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) a.owner();
        if (!p.playerNetServerHandler.netManager.isChannelOpen()) return;
        if (player != null && (player != p || world != p.worldObj)) close();
        player = p;
        world = p.getServerForPlayer();
        FalconryTracking.open(p, a);
        try {
            for (ChunkCoordIntPair old : new HashSet<>(added)) if (!chunks.contains(old)) {
                remove(old);
                added.remove(old);
            }
            for (ChunkCoordIntPair c : chunks) {
                Object watcher = WATCHER.invoke(world.getPlayerManager(), c.chunkXPos, c.chunkZPos, true);
                if (!((List<?>) PLAYERS.get(watcher)).contains(p)) {
                    ADD.invoke(watcher, p);
                    added.add(c);
                }
            }
        } catch (ReflectiveOperationException e) {
            MobRewind.LOG.error("Falconry camera chunk subscription failed", e);
            a.endControl();
        }
    }

    private boolean normal(ChunkCoordIntPair c) throws IllegalAccessException {
        int radius = RADIUS.getInt(world.getPlayerManager());
        return Math.abs(c.chunkXPos - (MathHelper.floor_double(player.managedPosX) >> 4)) <= radius
            && Math.abs(c.chunkZPos - (MathHelper.floor_double(player.managedPosZ) >> 4)) <= radius;
    }

    private void remove(ChunkCoordIntPair c) throws ReflectiveOperationException {
        if (normal(c)) return;
        Object watcher = WATCHER.invoke(world.getPlayerManager(), c.chunkXPos, c.chunkZPos, false);
        if (watcher != null) REMOVE.invoke(watcher, player);
    }

    public int size() {
        return added.size();
    }

    static int radius(WorldServer world) {
        try {
            return RADIUS.getInt(world.getPlayerManager());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public void close() {
        if (player != null) FalconryTracking.close(player);
        try {
            if (player != null && world != null) for (ChunkCoordIntPair c : added) remove(c);
        } catch (ReflectiveOperationException e) {
            MobRewind.LOG.error("Falconry camera chunk cleanup failed", e);
        } finally {
            added.clear();
            player = null;
            world = null;
        }
    }
}
