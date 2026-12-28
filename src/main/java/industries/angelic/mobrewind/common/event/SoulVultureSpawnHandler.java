package industries.angelic.mobrewind.common.event;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;

import industries.angelic.mobrewind.SpawnRules;
import industries.angelic.mobrewind.api.soulvulture.SoulVultureRegistry;
import industries.angelic.mobrewind.common.entity.EntitySoulVulture;
import industries.angelic.mobrewind.config.MobConfig;

/** Structure-only default, opt-in to exact backported Nether Fossil providers. */
public final class SoulVultureSpawnHandler {

    public static java.util.List<BiomeGenBase.SpawnListEntry> augment(net.minecraft.world.World world,
        EnumCreatureType type, int x, int y, int z, java.util.List<BiomeGenBase.SpawnListEntry> original) {
        if (world.isRemote || type != EnumCreatureType.monster
            || !SpawnRules.permitsPlacement(EntitySoulVulture.class, y)
            || !MobConfig.enableSoulVultureSpawning
            || !MobConfig.soulVultureSpawnOnFossil
            || MobConfig.soulVultureSpawnWeight <= 0
            || !SoulVultureRegistry.isFossil(world, x, y, z)) return original;
        if (original != null) for (BiomeGenBase.SpawnListEntry entry : original)
            if (entry.entityClass == EntitySoulVulture.class) return original;
        java.util.List<BiomeGenBase.SpawnListEntry> result = original == null ? new java.util.ArrayList<>()
            : new java.util.ArrayList<>(original);
        result.add(new BiomeGenBase.SpawnListEntry(EntitySoulVulture.class, MobConfig.soulVultureSpawnWeight, 1, 1));
        return result;
    }
}
