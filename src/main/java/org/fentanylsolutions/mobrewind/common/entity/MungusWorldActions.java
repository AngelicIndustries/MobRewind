/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.mobrewind.api.mungus.MungusChangeEvent;
import org.fentanylsolutions.mobrewind.api.mungus.MungusRegistry;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.mojang.authlib.GameProfile;

/** Forge's native snapshot transaction, scoped fake-player protection and native chunk-biome synchronization. */
public final class MungusWorldActions {

    private static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

    private static final GameProfile PROFILE = new GameProfile(
        UUID.fromString("9365da98-5995-4b6f-8751-633c247bd50b"),
        "[MobRewindMungus]");

    private static final class Change {

        final BlockSnapshot before;
        final Block after;
        final int meta;

        Change(BlockSnapshot before) {
            this.before = before;
            after = before.world.getBlock(before.x, before.y, before.z);
            meta = before.world.getBlockMetadata(before.x, before.y, before.z);
        }

        boolean unchanged() {
            return before.world.getBlock(before.x, before.y, before.z) == after
                && before.world.getBlockMetadata(before.x, before.y, before.z) == meta;
        }
    }

    private static boolean allowed(EntityMungus mob) {
        return !ACTIVE.get() && mob.worldObj instanceof WorldServer
            && !mob.worldObj.captureBlockSnapshots
            && mob.worldObj.getGameRules()
                .getGameRuleBooleanValue("mobGriefing");
    }

    private static boolean loaded(World world, int x, int y, int z, int radius, int up) {
        return y > 0 && y < 256
            && world.checkChunksExist(x - radius, y - 1, z - radius, x + radius, Math.min(255, y + up), z + radius);
    }

    private static boolean validBiome(BiomeGenBase biome) {
        return biome != null && biome.biomeID >= 0
            && biome.biomeID < 255
            && BiomeGenBase.getBiomeGenArray()[biome.biomeID] == biome;
    }

    public static boolean canRevert(EntityMungus mob) {
        return allowed(mob) && natural(mob) != null;
    }

    private static byte[] natural(EntityMungus mob) {
        int x = MathHelper.floor_double(mob.posX) >> 4, z = MathHelper.floor_double(mob.posZ) >> 4;
        BiomeGenBase[] biomes = mob.worldObj.getWorldChunkManager()
            .loadBlockGeneratorData(null, x << 4, z << 4, 16, 16);
        if (biomes == null || biomes.length < 256) return null;
        byte[] result = new byte[256];
        for (int i = 0; i < 256; i++) {
            if (!validBiome(biomes[i])) return null;
            result[i] = (byte) biomes[i].biomeID;
        }
        return result;
    }

    /** Captures native bonemeal writes before notifying clients; callbacks must leave the proposal intact. */
    private static boolean capture(EntityMungus mob, Runnable action, BooleanSupplier valid, Runnable commit) {
        WorldServer world = (WorldServer) mob.worldObj;
        if (world.captureBlockSnapshots) return false;
        int start = world.capturedBlockSnapshots.size();
        List<Change> changes = new ArrayList<>();
        boolean accepted = false;
        world.captureBlockSnapshots = true;
        try {
            action.run();
            Map<ChunkCoordinates, BlockSnapshot> originals = new LinkedHashMap<>();
            for (int i = start; i < world.capturedBlockSnapshots.size(); i++) {
                BlockSnapshot s = world.capturedBlockSnapshots.get(i);
                originals.putIfAbsent(new ChunkCoordinates(s.x, s.y, s.z), s);
            }
            for (BlockSnapshot s : originals.values()) changes.add(new Change(s));
            // Listener writes are outside this proposal and retain their own notifications and ownership.
            world.captureBlockSnapshots = false;
            if (changes.size() > 4096 || !valid.getAsBoolean()) return false;
            FakePlayer player = FakePlayerFactory.get(world, PROFILE);
            player.setPosition(mob.posX, mob.posY, mob.posZ);
            for (Change c : changes) {
                BlockSnapshot s = c.before;
                if (s.getTileEntity() != null || !c.unchanged()) return false;
                if (s.getReplacedBlock() != Blocks.air && MinecraftForge.EVENT_BUS
                    .post(new BlockEvent.BreakEvent(s.x, s.y, s.z, world, s.getReplacedBlock(), s.meta, player)))
                    return false;
            }
            List<BlockSnapshot> snapshots = new ArrayList<>();
            for (Change c : changes) snapshots.add(c.before);
            if (!snapshots.isEmpty() && ForgeEventFactory.onPlayerMultiBlockPlace(player, snapshots, ForgeDirection.UP)
                .isCanceled()) return false;
            if (!valid.getAsBoolean()) return false;
            for (Change c : changes) if (!c.unchanged()) return false;
            commit.run();
            accepted = true;
            return true;
        } finally {
            // Growth can throw after partially writing. Recover snapshots even before proposal construction.
            if (changes.isEmpty()) {
                Map<ChunkCoordinates, BlockSnapshot> originals = new LinkedHashMap<>();
                for (int i = start; i < world.capturedBlockSnapshots.size(); i++) {
                    BlockSnapshot s = world.capturedBlockSnapshots.get(i);
                    originals.putIfAbsent(new ChunkCoordinates(s.x, s.y, s.z), s);
                }
                for (BlockSnapshot s : originals.values()) changes.add(new Change(s));
            }
            world.capturedBlockSnapshots.subList(start, world.capturedBlockSnapshots.size())
                .clear();
            world.captureBlockSnapshots = false;
            if (!accepted) {
                boolean restoring = world.restoringBlockSnapshots;
                world.restoringBlockSnapshots = true;
                try {
                    for (int i = changes.size() - 1; i >= 0; i--) {
                        Change c = changes.get(i);
                        if (c.unchanged()) c.before.restore(true, false);
                    }
                } finally {
                    world.restoringBlockSnapshots = restoring;
                }
            } else for (Change c : changes) {
                BlockSnapshot s = c.before;
                world.markAndNotifyBlock(s.x, s.y, s.z, null, s.getReplacedBlock(), c.after, 3);
            }
        }
    }

    public static boolean grow(EntityMungus mob, ChunkCoordinates p) {
        if (!allowed(mob)) return false;
        ACTIVE.set(true);
        try {
            return growInternal(mob, p);
        } finally {
            ACTIVE.remove();
        }
    }

    private static boolean growInternal(EntityMungus mob, ChunkCoordinates p) {
        if (!loaded(mob.worldObj, p.posX, p.posY, p.posZ, 9, 32)) return false;
        for (Object object : mob.worldObj.loadedTileEntityList) {
            net.minecraft.tileentity.TileEntity tile = (net.minecraft.tileentity.TileEntity) object;
            if (Math.abs(tile.xCoord - p.posX) <= 9 && Math.abs(tile.zCoord - p.posZ) <= 9
                && tile.yCoord >= p.posY - 1
                && tile.yCoord <= p.posY + 32) return false;
        }
        MungusRegistry.Mushroom m = mob.getMushroom();
        int count = mob.getMushroomCount();
        World world = mob.worldObj;
        if (m == null || count <= 0 || !m.matches(world, p.posX, p.posY, p.posZ) || !(m.block instanceof IGrowable))
            return false;
        if (!mob.event(MungusChangeEvent.Kind.GROW, null, null, p) || mob.getMushroom() != m
            || mob.getMushroomCount() != count
            || !m.matches(world, p.posX, p.posY, p.posZ)) return false;
        boolean result = capture(mob, () -> {
            IGrowable growable = (IGrowable) m.block;
            if (growable.func_149851_a(world, p.posX, p.posY, p.posZ, false))
                growable.func_149853_b(world, world.rand, p.posX, p.posY, p.posZ);
            if (m.matches(world, p.posX, p.posY, p.posZ)) {
                int placed = 0, max = 2 + mob.getRNG()
                    .nextInt(3);
                for (int i = 0; i < 15 && placed < max; i++) {
                    int x = p.posX + mob.getRNG()
                        .nextInt(10) - 5, y = p.posY
                            + mob.getRNG()
                                .nextInt(4)
                            - 2,
                        z = p.posZ + mob.getRNG()
                            .nextInt(10) - 5;
                    if (y > 0 && world.isAirBlock(x, y, z)
                        && world.getBlock(x, y - 1, z)
                            .isOpaqueCube()
                        && world.setBlock(x, y, z, m.block, m.metadata, 3)) placed++;
                }
            }
        },
            () -> mob.isEntityAlive() && mob.getMushroom() == m
                && mob.getMushroomCount() == count
                && allowedDuringCapture(mob),
            () -> mob.setMushroomCount(count - 1));
        if (result) {
            world.playAuxSFX(2005, p.posX, p.posY, p.posZ, 0);
            ((WorldServer) world)
                .func_147487_a("largeexplode", p.posX + .5, p.posY + .5, p.posZ + .5, 5, 1.5, 1, 1.5, .1);
            mob.playSound("mobrewind:mungus_laser_end", 1, 1);
            if (!m.matches(world, p.posX, p.posY, p.posZ)) mob.playSound("mobrewind:mungus_laser_grow", 1, 1);
        }
        return result;
    }

    private static boolean allowedDuringCapture(EntityMungus mob) {
        return mob.worldObj.getGameRules()
            .getGameRuleBooleanValue("mobGriefing");
    }

    public static boolean burst(EntityMungus mob, boolean revert) {
        if (!allowed(mob)) return false;
        ACTIVE.set(true);
        try {
            return burstInternal(mob, revert);
        } finally {
            ACTIVE.remove();
        }
    }

    private static boolean burstInternal(EntityMungus mob, boolean revert) {
        if (MobConfig.mungusBiomeTransformationType <= 0 || revert && MobConfig.mungusBiomeTransformationType != 2)
            return false;
        WorldServer world = (WorldServer) mob.worldObj;
        int x = MathHelper.floor_double(mob.posX), y = MathHelper.floor_double(mob.posY),
            z = MathHelper.floor_double(mob.posZ);
        if (!loaded(world, x, y, z, 4, 4)) return false;
        MungusRegistry.Mushroom m = mob.getMushroom();
        int count = mob.getMushroomCount();
        if (!revert && m == null) return false;
        byte[] biomes = null;
        if (MobConfig.mungusBiomeTransformationType == 2) {
            if (revert) biomes = natural(mob);
            else {
                BiomeGenBase biome = m.biome();
                if (!validBiome(biome)) return false;
                biomes = new byte[256];
                Arrays.fill(biomes, (byte) biome.biomeID);
            }
            if (biomes == null) return false;
        }
        Chunk chunk = world.getChunkFromBlockCoords(x, z);
        byte[] previous = chunk.getBiomeArray()
            .clone();
        if (!mob.event(
            revert ? MungusChangeEvent.Kind.REVERT : MungusChangeEvent.Kind.BURST,
            null,
            null,
            new ChunkCoordinates(x, y, z)) || mob.getMushroom() != m
            || mob.getMushroomCount() != count
            || !Arrays.equals(previous, chunk.getBiomeArray())) return false;
        final byte[] committedBiomes = biomes;
        boolean success = capture(mob, () -> {
            if (revert) return;
            for (int dx = -3; dx <= 3; dx++) for (int dy = -3; dy <= 3; dy++) for (int dz = -3; dz <= 3; dz++) {
                int d = dx * dx + dy * dy + dz * dz;
                if (d > 12.25 || world.rand.nextFloat() <= d / 12.25F) continue;
                int px = x + dx, py = y + dy, pz = z + dz;
                if (py < 1 || py >= 255
                    || world.getTileEntity(px, py, pz) != null
                    || world.getTileEntity(px, py + 1, pz) != null) continue;
                Block base = world.getBlock(px, py, pz), above = world.getBlock(px, py + 1, pz);
                if (MungusRegistry.replaceable(world, px, py, pz, m.nether) && !above.isOpaqueCube())
                    world.setBlock(px, py, pz, m.ground, m.groundMetadata, 3);
                if (world.rand.nextInt(4) == 0 && world.getBlock(px, py, pz)
                    .getMaterial()
                    .isSolid()
                    && !above.getMaterial()
                        .isLiquid()
                    && !above.isOpaqueCube()) world.setBlock(px, py + 1, pz, m.block, m.metadata, 3);
            }
        },
            () -> mob.getMushroom() == m && mob.getMushroomCount() == count
                && allowedDuringCapture(mob)
                && Arrays.equals(previous, chunk.getBiomeArray()),
            () -> {
                if (committedBiomes != null) {
                    chunk.setBiomeArray(committedBiomes);
                    chunk.setChunkModified();
                }
            });
        if (!success) return false;
        if (biomes != null) {
            S21PacketChunkData packet = new S21PacketChunkData(chunk, true, 65535);
            for (Object o : world.playerEntities) {
                if (o instanceof EntityPlayerMP) {
                    EntityPlayerMP p = (EntityPlayerMP) o;
                    if (world.getPlayerManager()
                        .isPlayerWatchingChunk(p, chunk.xPosition, chunk.zPosition))
                        p.playerNetServerHandler.sendPacket(packet);
                }
            }
        }
        world.playSoundEffect(mob.posX, mob.posY, mob.posZ, "random.explode", 1, 1);
        world.func_147487_a("largeexplode", mob.posX, mob.posY + .5, mob.posZ, 5, 3, 1, 3, .1);
        mob.trace(revert ? "revert_done" : "burst_done");
        return true;
    }

    private MungusWorldActions() {}
}
