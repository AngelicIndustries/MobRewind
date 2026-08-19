package org.fentanylsolutions.mobrewind.common.entity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import cpw.mods.fml.common.registry.EntityRegistry;

public final class ModEntities {

    private static final int GRIZZLY_BEAR_ID = 0;
    private static final int ROADRUNNER_ID = 1;
    private static final int BONE_SERPENT_ID = 2;
    private static final int GAZELLE_ID = 3;
    private static final int CROCODILE_ID = 4;
    private static final int FLY_ID = 5;
    private static final int HUMMINGBIRD_ID = 6;
    private static final int ORCA_ID = 7;
    private static final int SUNBIRD_ID = 8;
    private static final int GORILLA_ID = 9;
    private static final Set<String> HUMMINGBIRD_BIOME_NAMES = new HashSet<>(
        Arrays.asList(
            "flower forest",
            "sunflower plains",
            "meadow",
            "blooming valley",
            "lavender forest",
            "lavender valley",
            "moonlight grove",
            "moonlight valley",
            "sakura grove",
            "sakura valley",
            "amethyst canyon",
            "amethyst rainforest",
            "jungle mountains",
            "rocky jungle",
            "tropical jungle"));

    public static void register() {
        EntityRegistry
            .registerModEntity(EntityGrizzlyBear.class, "grizzly_bear", GRIZZLY_BEAR_ID, MobRewind.MODID, 160, 3, true);
        EntityRegistry
            .registerModEntity(EntityRoadrunner.class, "roadrunner", ROADRUNNER_ID, MobRewind.MODID, 160, 3, true);
        EntityRegistry
            .registerModEntity(EntityBoneSerpent.class, "bone_serpent", BONE_SERPENT_ID, MobRewind.MODID, 160, 1, true);
        EntityRegistry.registerModEntity(EntityGazelle.class, "gazelle", GAZELLE_ID, MobRewind.MODID, 160, 3, true);
        EntityRegistry
            .registerModEntity(EntityCrocodile.class, "crocodile", CROCODILE_ID, MobRewind.MODID, 160, 3, true);
        EntityRegistry.registerModEntity(EntityFly.class, "fly", FLY_ID, MobRewind.MODID, 64, 3, true);
        EntityRegistry
            .registerModEntity(EntityHummingbird.class, "hummingbird", HUMMINGBIRD_ID, MobRewind.MODID, 80, 3, true);
        EntityRegistry.registerModEntity(EntityOrca.class, "orca", ORCA_ID, MobRewind.MODID, 160, 3, true);
        EntityRegistry.registerModEntity(EntitySunbird.class, "sunbird", SUNBIRD_ID, MobRewind.MODID, 192, 1, true);
        EntityRegistry.registerModEntity(EntityGorilla.class, "gorilla", GORILLA_ID, MobRewind.MODID, 160, 3, true);
    }

    public static void registerSpawns() {
        if (MobConfig.enableGrizzlyBearSpawning) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (biome != null
                    && (BiomeDictionary.isBiomeOfType(biome, Type.FOREST)
                        || BiomeDictionary.isBiomeOfType(biome, Type.CONIFEROUS))
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) {
                    biomes.add(biome);
                }
            }
            EntityRegistry.addSpawn(
                EntityGrizzlyBear.class,
                8,
                2,
                3,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Grizzly Bear spawning in {} biomes", biomes.size());
        } else {
            MobRewind.LOG.info("Built-in Grizzly Bear spawning is disabled; the entity remains available to JAS");
        }

        if (MobConfig.enableRoadrunnerSpawning) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (biome != null
                    && (BiomeDictionary.isBiomeOfType(biome, Type.MESA)
                        || (BiomeDictionary.isBiomeOfType(biome, Type.DRY)
                            && BiomeDictionary.isBiomeOfType(biome, Type.HOT)
                            && BiomeDictionary.isBiomeOfType(biome, Type.SANDY)))
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) {
                    biomes.add(biome);
                }
            }
            EntityRegistry.addSpawn(
                EntityRoadrunner.class,
                9,
                2,
                2,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Roadrunner spawning in {} biomes", biomes.size());
        } else {
            MobRewind.LOG.info("Built-in Roadrunner spawning is disabled; the entity remains available to JAS");
        }

        if (MobConfig.enableGazelleSpawning) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.SAVANNA)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) {
                    biomes.add(biome);
                }
            }
            EntityRegistry.addSpawn(
                EntityGazelle.class,
                40,
                7,
                7,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Gazelle spawning in {} biomes", biomes.size());
        } else {
            MobRewind.LOG.info("Built-in Gazelle spawning is disabled; the entity remains available to JAS");
        }

        if (MobConfig.enableCrocodileSpawning) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (biome != null
                    && (BiomeDictionary.isBiomeOfType(biome, Type.SWAMP)
                        || BiomeDictionary.isBiomeOfType(biome, Type.RIVER)
                            && !BiomeDictionary.isBiomeOfType(biome, Type.COLD))
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) {
                    biomes.add(biome);
                }
            }
            EntityRegistry.addSpawn(
                EntityCrocodile.class,
                20,
                1,
                2,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Crocodile spawning in {} biomes", biomes.size());
        } else {
            MobRewind.LOG.info("Built-in Crocodile spawning is disabled; the entity remains available to JAS");
        }

        if (MobConfig.enableFlySpawning) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (biome != null && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) {
                    biomes.add(biome);
                }
            }
            EntityRegistry.addSpawn(
                EntityFly.class,
                3,
                2,
                3,
                EnumCreatureType.ambient,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Fly spawning in {} biomes", biomes.size());
        } else {
            MobRewind.LOG.info("Built-in Fly spawning is disabled; the entity remains available to JAS");
        }

        if (MobConfig.enableHummingbirdSpawning) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (isHummingbirdBiome(biome)) biomes.add(biome);
            }
            EntityRegistry.addSpawn(
                EntityHummingbird.class,
                19,
                7,
                7,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Hummingbird spawning in {} biomes", biomes.size());
        } else {
            MobRewind.LOG.info("Built-in Hummingbird spawning is disabled; the entity remains available to JAS");
        }

        if (MobConfig.enableOrcaSpawning) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
                    && BiomeDictionary.isBiomeOfType(biome, Type.COLD)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            }
            EntityRegistry.addSpawn(
                EntityOrca.class,
                2,
                3,
                4,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Orca spawning in {} cold-ocean biomes", biomes.size());
        } else {
            MobRewind.LOG.info("Built-in Orca spawning is disabled; the entity remains available to JAS");
        }

        if (MobConfig.enableSunbirdSpawning) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.MOUNTAIN)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            }
            EntityRegistry.addSpawn(
                EntitySunbird.class,
                5,
                1,
                1,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Sunbird spawning in {} mountain biomes", biomes.size());
        } else {
            MobRewind.LOG.info("Built-in Sunbird spawning is disabled; the entity remains available to JAS");
        }

        if (MobConfig.enableBoneSerpentSpawning) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.NETHER)) biomes.add(biome);
            }
            // 1.7 only samples liquid spawn positions for its aquatic creature category. Bone Serpents remain hostile
            // IMob entities; this category is solely the transport used to select lava positions.
            EntityRegistry.addSpawn(
                EntityBoneSerpent.class,
                8,
                1,
                1,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Bone Serpent lava spawning in {} biomes", biomes.size());
        } else {
            MobRewind.LOG.info("Built-in Bone Serpent spawning is disabled; the entity remains available to JAS");
        }

        if (MobConfig.enableGorillaSpawning) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (isGorillaBiome(biome)) biomes.add(biome);
            }
            EntityRegistry.addSpawn(
                EntityGorilla.class,
                25,
                7,
                7,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Gorilla spawning in {} jungle biomes", biomes.size());
        } else {
            MobRewind.LOG.info("Built-in Gorilla spawning is disabled; the entity remains available to JAS");
        }
    }

    static boolean isHummingbirdBiome(BiomeGenBase biome) {
        if (biome == null || BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
            || BiomeDictionary.isBiomeOfType(biome, Type.END)) return false;
        return BiomeDictionary.isBiomeOfType(biome, Type.JUNGLE)
            || HUMMINGBIRD_BIOME_NAMES.contains(biome.biomeName.toLowerCase(Locale.ROOT));
    }

    static boolean isGorillaBiome(BiomeGenBase biome) {
        if (biome == null || BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
            || BiomeDictionary.isBiomeOfType(biome, Type.END)) return false;
        return BiomeDictionary.isBiomeOfType(biome, Type.JUNGLE)
            && !"bamboo jungle".equals(biome.biomeName.toLowerCase(Locale.ROOT));
    }

    private ModEntities() {}
}
