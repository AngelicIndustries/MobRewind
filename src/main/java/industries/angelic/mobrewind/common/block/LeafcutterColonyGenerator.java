/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.common.block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.BlockSnapshot;

import cpw.mods.fml.common.IWorldGenerator;
import industries.angelic.mobrewind.api.leafcutter.LeafcutterActionEvent.Kind;
import industries.angelic.mobrewind.api.leafcutter.LeafcutterRegistry;
import industries.angelic.mobrewind.common.SpawnTerrain;
import industries.angelic.mobrewind.config.MobConfig;

/** New jungle chunks only, with a loaded, single-chunk footprint and all permissions checked before writing. */
public final class LeafcutterColonyGenerator implements IWorldGenerator {

    @Override
    public void generate(Random r, int chunkX, int chunkZ, World w, IChunkProvider generator, IChunkProvider provider) {
        if (w.isRemote || w.provider.dimensionId != 0
            || !MobConfig.enableLeafcutterAntSpawning
            || r.nextDouble() >= MobConfig.leafcutterAntSpawnChance) return;
        int x = chunkX * 16 + 4 + r.nextInt(8), z = chunkZ * 16 + 4 + r.nextInt(8);
        int y = w.getHeightValue(x, z) - 1;
        for (int scanned = 0; y > 5 && scanned < 64; scanned++, y--) {
            if (LeafcutterRegistry.soil(w, x, y, z)) {
                if (LeafcutterRegistry.habitat(SpawnTerrain.biome(w, x, y + 1, z))) generateAt(w, r, x, y + 1, z);
                return;
            }
            Block b = w.getBlock(x, y, z);
            if (b.getMaterial()
                .isLiquid()
                || b.getMaterial()
                    .blocksMovement() && !b.isLeaves(w, x, y, z)
                    && !b.isWood(w, x, y, z))
                return;
        }
    }

    private static final class Change {

        final int x, y, z, meta;
        final Block block;
        final BlockSnapshot before;

        Change(World w, int x, int y, int z, Block block, int meta) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.block = block;
            this.meta = meta;
            before = BlockSnapshot.getBlockSnapshot(w, x, y, z);
        }

        boolean fresh(World w) {
            return w.getBlock(x, y, z) == before.replacedBlock && w.getBlockMetadata(x, y, z) == before.meta
                && w.getTileEntity(x, y, z) == null;
        }

        boolean owned(World w) {
            return w.getBlock(x, y, z) == block && w.getBlockMetadata(x, y, z) == meta;
        }
    }

    public boolean generateAt(World w, Random r, int x, int y, int z) {
        if (w.isRemote || y < 6
            || y + 4 >= w.getActualHeight()
            || Math.floorDiv(x - 3, 16) != Math.floorDiv(x + 3, 16)
            || Math.floorDiv(z - 3, 16) != Math.floorDiv(z + 3, 16)
            || !w.blockExists(x, y, z)
            || !LeafcutterRegistry.soil(w, x, y - 1, z)) return false;
        LeafcutterWorldData data = LeafcutterWorldData.get(w);
        if (!data.lock(x, y, z)) return false;
        Map<ChunkCoordinates, Change> plan = new LinkedHashMap<>();
        List<Change> applied = new ArrayList<>();
        boolean committed = false;
        TileEntityLeafcutterAnthill tile = null;
        int hillY = y + 1 + r.nextInt(2);
        try {
            for (int dy = 0; dy <= hillY - y; dy++) {
                int radius = 3 - dy;
                for (int dx = -radius; dx <= radius; dx++)
                    for (int dz = -radius; dz <= radius; dz++) if (dx * dx + dz * dz <= radius * radius)
                        put(plan, w, x + dx, y + dy, z + dz, Blocks.dirt, r.nextFloat() < .2 ? 0 : 1);
            }
            put(plan, w, x, hillY, z, ModBlocks.LEAFCUTTER_ANTHILL, 0);
            for (int cy = y - 3; cy < hillY; cy++) put(plan, w, x, cy, z, ModBlocks.LEAFCUTTER_ANT_CHAMBER, 0);
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) if (dx * dx + dy * dy + dz * dz <= 2)
                    put(plan, w, x + dx, y - 3 + dy, z + dz, ModBlocks.LEAFCUTTER_ANT_CHAMBER, 0);
            for (Change c : plan.values()) {
                if (!c.fresh(w)) return false;
                if (c.y < y) {
                    if (!LeafcutterRegistry.soil(w, c.x, c.y, c.z)) return false;
                } else {
                    Block old = w.getBlock(c.x, c.y, c.z);
                    if (!w.isAirBlock(c.x, c.y, c.z) && !old.isReplaceable(w, c.x, c.y, c.z)
                        && !old.isLeaves(w, c.x, c.y, c.z)) return false;
                }
                if (!LeafcutterRegistry.permit(Kind.GENERATE, w, null, null, c.x, c.y, c.z, null)) return false;
            }
            for (Change c : plan.values()) if (!c.fresh(w)) return false;
            for (Change c : plan.values()) {
                if (!c.fresh(w) || !w.setBlock(c.x, c.y, c.z, c.block, c.meta, 2)) return false;
                applied.add(c);
            }
            if (!(w.getTileEntity(x, hillY, z) instanceof TileEntityLeafcutterAnthill)) return false;
            tile = (TileEntityLeafcutterAnthill) w.getTileEntity(x, hillY, z);
            if (!tile.initializeColony(3 + r.nextInt(3))) return false;
            NBTTagCompound n = tile.colonyTag();
            NBTTagList ants = n.getTagList("Ants", 10);
            for (int i = 0; i < ants.tagCount(); i++) ants.getCompoundTagAt(i)
                .setInteger("TicksInHive", r.nextInt(599));
            tile.readColony(n);
            committed = true;
            return true;
        } finally {
            if (!committed) {
                if (tile != null) tile.setTransferred(true);
                Collections.reverse(applied);
                for (Change c : applied) if (c.owned(w)) c.before.restore(true, false);
            }
            data.unlock(x, y, z);
        }
    }

    private void put(Map<ChunkCoordinates, Change> plan, World w, int x, int y, int z, Block b, int meta) {
        plan.put(new ChunkCoordinates(x, y, z), new Change(w, x, y, z, b, meta));
    }
}
