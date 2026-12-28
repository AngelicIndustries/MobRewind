package industries.angelic.mobrewind.common.event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.ForgeEventFactory;

import cpw.mods.fml.common.eventhandler.Event;
import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.straddler.StraddlerRegistry;
import industries.angelic.mobrewind.common.entity.EntityStradpole;
import industries.angelic.mobrewind.config.MobConfig;

/** Selective lava supplement to the native water loop; same eligible chunks, cap, distances and spawn events. */
public final class StradpoleSpawnHandler {

    public static int spawn(WorldServer world, boolean peaceful, Map<?, Boolean> eligible) {
        if (eligible == null || eligible.isEmpty()
            || !peaceful
            || !MobConfig.enableStradpoleSpawning
            || MobConfig.stradpoleSpawnWeight <= 0
            || !world.getGameRules()
                .getGameRuleBooleanValue("doMobSpawning"))
            return 0;
        int cap = EnumCreatureType.waterCreature.getMaxNumberOfCreature() * eligible.size() / 256;
        int remaining = cap - world.countEntities(EnumCreatureType.waterCreature, true);
        if (remaining <= 0) return 0;
        List<?> choices = new ArrayList<>(eligible.keySet());
        Collections.shuffle(choices, world.rand);
        int spawned = 0, checked = 0;
        for (Object c : choices) {
            if (Boolean.TRUE.equals(eligible.get(c))) continue;
            if (++checked > 8 || spawned >= remaining) break;
            int x = SpawnChunkAccess.chunkX(c) * 16 + world.rand.nextInt(16),
                z = SpawnChunkAccess.chunkZ(c) * 16 + world.rand.nextInt(16);
            if (!world.blockExists(x, 0, z) || !StraddlerRegistry.habitat(world.getBiomeGenForCoords(x, z))) continue;
            int y = world.rand.nextInt(
                Math.max(
                    1,
                    world.getChunkFromBlockCoords(x, z)
                        .getTopFilledSegment() + 15));
            if (trySpawn(world, x, y, z)) spawned++;
        }
        return spawned;
    }

    public static boolean trySpawn(WorldServer world, int x, int y, int z) {
        if (!SpawnRules.permitsPlacement(EntityStradpole.class, y)) return false;
        if (!world.blockExists(x, y, z) || !StraddlerRegistry.habitat(world.getBiomeGenForCoords(x, z))) return false;
        ChunkCoordinates spawn = world.getSpawnPoint();
        double dx = x + .5 - spawn.posX, dy = y - spawn.posY, dz = z + .5 - spawn.posZ;
        if (dx * dx + dy * dy + dz * dz < 24 * 24 || world.getClosestPlayer(x + .5, y, z + .5, 24) != null)
            return false;
        BiomeGenBase.SpawnListEntry entry = world.spawnRandomCreature(EnumCreatureType.waterCreature, x, y, z);
        if (entry == null || entry.entityClass != EntityStradpole.class) return false;
        EntityStradpole pole = new EntityStradpole(world);
        pole.setLocationAndAngles(x + .5, y, z + .5, world.rand.nextFloat() * 360, 0);
        Event.Result result = ForgeEventFactory
            .canEntitySpawn(pole, world, (float) pole.posX, (float) pole.posY, (float) pole.posZ);
        if (result == Event.Result.DENY || result != Event.Result.ALLOW && !pole.getCanSpawnHere()) return false;
        if (!world.spawnEntityInWorld(pole)) return false;
        if (!ForgeEventFactory.doSpecialSpawn(pole, world, (float) pole.posX, (float) pole.posY, (float) pole.posZ))
            pole.onSpawnWithEgg(null);
        pole.trace("NATURAL_SPAWN", "lava supplement");
        return true;
    }

    private StradpoleSpawnHandler() {}
}
