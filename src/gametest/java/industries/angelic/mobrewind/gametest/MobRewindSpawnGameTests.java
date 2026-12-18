package industries.angelic.mobrewind.gametest;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;

/** Forge asks each mob whether it counts towards the cap of the list it spawned from. */
public final class MobRewindSpawnGameTests {

    private MobRewindSpawnGameTests() {}

    @GameTest(description = "wild mobs count towards the cap of their biome spawn list")
    public static void countsAgainstSpawnList(TestContext t) {
        Set<String> errors = new HashSet<>();
        int checked = 0;
        for (EnumCreatureType type : EnumCreatureType.values()) {
            Set<String> seen = new HashSet<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (biome == null) continue;
                for (BiomeGenBase.SpawnListEntry entry : biome.getSpawnableList(type)) {
                    String name = EntityList.classToStringMapping.get(entry.entityClass);
                    if (name == null || !name.startsWith("mobrewind.") || !seen.add(name)) continue;
                    // TestContext.spawn marks its mobs persistent, which can exempt them from the cap.
                    Entity mob = EntityList.createEntityByName(name, t.world());
                    checked++;
                    if (mob == null || !mob.isCreatureType(type, true)) {
                        errors.add(name + " missing from " + type);
                        continue;
                    }
                    for (EnumCreatureType other : EnumCreatureType.values()) {
                        if (other != type && mob.isCreatureType(other, true)) {
                            errors.add(name + " also counts as " + other);
                        }
                    }
                }
            }
        }
        t.check(checked > 0, "no Mob Rewind spawns found");
        t.check(errors.isEmpty(), "Wrong spawn counts " + errors);
        t.sequence()
            .succeed();
    }
}
