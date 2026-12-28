package industries.angelic.mobrewind;

import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;

import cpw.mods.fml.common.registry.EntityRegistry;
import industries.angelic.mobrewind.common.entity.EntityAlligatorSnappingTurtle;
import industries.angelic.mobrewind.common.entity.EntityAnaconda;
import industries.angelic.mobrewind.common.entity.EntityAnteater;
import industries.angelic.mobrewind.common.entity.EntityBaldEagle;
import industries.angelic.mobrewind.common.entity.EntityBananaSlug;
import industries.angelic.mobrewind.common.entity.EntityBison;
import industries.angelic.mobrewind.common.entity.EntityBlobfish;
import industries.angelic.mobrewind.common.entity.EntityBlueJay;
import industries.angelic.mobrewind.common.entity.EntityBoneSerpent;
import industries.angelic.mobrewind.common.entity.EntityBunfungus;
import industries.angelic.mobrewind.common.entity.EntityCachalotWhale;
import industries.angelic.mobrewind.common.entity.EntityCaiman;
import industries.angelic.mobrewind.common.entity.EntityCapuchinMonkey;
import industries.angelic.mobrewind.common.entity.EntityCatfish;
import industries.angelic.mobrewind.common.entity.EntityCaveCentipede;
import industries.angelic.mobrewind.common.entity.EntityCockroach;
import industries.angelic.mobrewind.common.entity.EntityCombJelly;
import industries.angelic.mobrewind.common.entity.EntityCosmaw;
import industries.angelic.mobrewind.common.entity.EntityCosmicCod;
import industries.angelic.mobrewind.common.entity.EntityCrimsonMosquito;
import industries.angelic.mobrewind.common.entity.EntityCrocodile;
import industries.angelic.mobrewind.common.entity.EntityCrow;
import industries.angelic.mobrewind.common.entity.EntityDevilsHolePupfish;
import industries.angelic.mobrewind.common.entity.EntityDropBear;
import industries.angelic.mobrewind.common.entity.EntityElephant;
import industries.angelic.mobrewind.common.entity.EntityEmu;
import industries.angelic.mobrewind.common.entity.EntityEndergrade;
import industries.angelic.mobrewind.common.entity.EntityEnderiophage;
import industries.angelic.mobrewind.common.entity.EntityFarseer;
import industries.angelic.mobrewind.common.entity.EntityFlutter;
import industries.angelic.mobrewind.common.entity.EntityFly;
import industries.angelic.mobrewind.common.entity.EntityFlyingFish;
import industries.angelic.mobrewind.common.entity.EntityFrilledShark;
import industries.angelic.mobrewind.common.entity.EntityFroststalker;
import industries.angelic.mobrewind.common.entity.EntityGazelle;
import industries.angelic.mobrewind.common.entity.EntityGeladaMonkey;
import industries.angelic.mobrewind.common.entity.EntityGiantSquid;
import industries.angelic.mobrewind.common.entity.EntityGorilla;
import industries.angelic.mobrewind.common.entity.EntityGrizzlyBear;
import industries.angelic.mobrewind.common.entity.EntityGuster;
import industries.angelic.mobrewind.common.entity.EntityHammerheadShark;
import industries.angelic.mobrewind.common.entity.EntityHummingbird;
import industries.angelic.mobrewind.common.entity.EntityJerboa;
import industries.angelic.mobrewind.common.entity.EntityKangaroo;
import industries.angelic.mobrewind.common.entity.EntityKomodoDragon;
import industries.angelic.mobrewind.common.entity.EntityLaviathan;
import industries.angelic.mobrewind.common.entity.EntityLobster;
import industries.angelic.mobrewind.common.entity.EntityManedWolf;
import industries.angelic.mobrewind.common.entity.EntityMantisShrimp;
import industries.angelic.mobrewind.common.entity.EntityMimicOctopus;
import industries.angelic.mobrewind.common.entity.EntityMimicube;
import industries.angelic.mobrewind.common.entity.EntityMoose;
import industries.angelic.mobrewind.common.entity.EntityMudskipper;
import industries.angelic.mobrewind.common.entity.EntityMungus;
import industries.angelic.mobrewind.common.entity.EntityMurmur;
import industries.angelic.mobrewind.common.entity.EntityOrca;
import industries.angelic.mobrewind.common.entity.EntityPlatypus;
import industries.angelic.mobrewind.common.entity.EntityPotoo;
import industries.angelic.mobrewind.common.entity.EntityRaccoon;
import industries.angelic.mobrewind.common.entity.EntityRainFrog;
import industries.angelic.mobrewind.common.entity.EntityRattlesnake;
import industries.angelic.mobrewind.common.entity.EntityRhinoceros;
import industries.angelic.mobrewind.common.entity.EntityRoadrunner;
import industries.angelic.mobrewind.common.entity.EntityRockyRoller;
import industries.angelic.mobrewind.common.entity.EntitySeagull;
import industries.angelic.mobrewind.common.entity.EntitySeal;
import industries.angelic.mobrewind.common.entity.EntityShoebill;
import industries.angelic.mobrewind.common.entity.EntitySkelewag;
import industries.angelic.mobrewind.common.entity.EntitySkreecher;
import industries.angelic.mobrewind.common.entity.EntitySkunk;
import industries.angelic.mobrewind.common.entity.EntitySnowLeopard;
import industries.angelic.mobrewind.common.entity.EntitySoulVulture;
import industries.angelic.mobrewind.common.entity.EntitySpectre;
import industries.angelic.mobrewind.common.entity.EntityStraddler;
import industries.angelic.mobrewind.common.entity.EntityStradpole;
import industries.angelic.mobrewind.common.entity.EntitySugarGlider;
import industries.angelic.mobrewind.common.entity.EntitySunbird;
import industries.angelic.mobrewind.common.entity.EntityTarantulaHawk;
import industries.angelic.mobrewind.common.entity.EntityTasmanianDevil;
import industries.angelic.mobrewind.common.entity.EntityTerrapin;
import industries.angelic.mobrewind.common.entity.EntityTiger;
import industries.angelic.mobrewind.common.entity.EntityToucan;
import industries.angelic.mobrewind.common.entity.EntityTriops;
import industries.angelic.mobrewind.common.entity.EntityTusklin;
import industries.angelic.mobrewind.common.entity.EntityUnderminer;
import industries.angelic.mobrewind.common.entity.EntityWarpedMosco;
import industries.angelic.mobrewind.common.entity.EntityWarpedToad;

/** Bind Behavioral's optional spawn API once. Older snapshots keep the original spawn rules. */
public final class SpawnRules {

    private static Function<Class<?>, Predicate<EntityLiving>> overrides = type -> null;

    private static BiPredicate<Class<?>, Integer> placement = (type, y) -> true;

    private SpawnRules() {}

    public static boolean permitsPlacement(Class<?> type, int y) {
        return builtin(type) && placement.test(type, y);
    }

    @SuppressWarnings("unchecked")
    public static void load() {
        try {
            Class<?> api = Class.forName("industries.angelic.behavioral.entity.NaturalSpawns");
            placement = (BiPredicate<Class<?>, Integer>) api.getMethod("placementRule")
                .invoke(null);
            overrides = (Function<Class<?>, Predicate<EntityLiving>>) api
                .getMethod("configure", String.class, Class[].class, Class[].class, Class[].class)
                .invoke(
                    null,
                    "mobrewind",
                    new Class<?>[] { EntityKangaroo.class, EntityTasmanianDevil.class, EntityDropBear.class,
                        EntityPlatypus.class, EntityEmu.class, EntityStraddler.class, EntityWarpedMosco.class,
                        EntityGuster.class, EntityMungus.class, EntityAlligatorSnappingTurtle.class, EntityCrow.class,
                        EntitySpectre.class, EntitySnowLeopard.class, EntitySoulVulture.class, EntityElephant.class,
                        EntityShoebill.class, EntityCockroach.class, EntitySeal.class, EntityRaccoon.class,
                        EntityMimicube.class, EntityMoose.class, EntityWarpedToad.class, EntityCaveCentipede.class,
                        EntityCapuchinMonkey.class, EntityKomodoDragon.class, EntityBananaSlug.class,
                        EntityManedWolf.class, EntityRainFrog.class, EntityRhinoceros.class, EntityAnteater.class,
                        EntityGeladaMonkey.class, EntityBunfungus.class, EntityJerboa.class, EntityTusklin.class,
                        EntityBison.class, EntityRockyRoller.class, EntitySugarGlider.class, EntitySkunk.class,
                        EntityCaiman.class, EntityFroststalker.class, EntityAnaconda.class, EntityUnderminer.class,
                        EntityBlueJay.class, EntitySeagull.class, EntityToucan.class, EntityPotoo.class,
                        EntityMudskipper.class, EntityFarseer.class, EntityMurmur.class, EntitySkreecher.class,
                        EntityCosmaw.class, EntityFlutter.class, EntityCosmicCod.class, EntityEndergrade.class,
                        EntityEnderiophage.class, EntityBaldEagle.class, EntityTiger.class, EntityTarantulaHawk.class,
                        EntityRattlesnake.class, EntityGrizzlyBear.class, EntityRoadrunner.class, EntityGazelle.class,
                        EntityCrocodile.class, EntityFly.class, EntityHummingbird.class, EntitySunbird.class,
                        EntityGorilla.class, EntityCrimsonMosquito.class },
                    new Class<?>[] { EntityCachalotWhale.class, EntityMantisShrimp.class, EntityBlobfish.class,
                        EntityCombJelly.class, EntitySkelewag.class, EntityFrilledShark.class, EntityFlyingFish.class,
                        EntityTriops.class, EntityCatfish.class, EntityDevilsHolePupfish.class, EntityGiantSquid.class,
                        EntityMimicOctopus.class, EntityTerrapin.class, EntityLobster.class,
                        EntityHammerheadShark.class, EntityOrca.class },
                    new Class<?>[] { EntityStradpole.class, EntityLaviathan.class, EntityBoneSerpent.class });
        } catch (ClassNotFoundException older) {
            // Behavioral releases predating spawn profiles.
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot configure mobrewind natural spawning", e);
        }
    }

    public static boolean builtin(Class<?> type) {
        return overrides.apply(type) == null;
    }

    public static boolean accepts(EntityLiving mob) {
        return overrides.apply(mob.getClass())
            .test(mob);
    }

    public static void addSpawn(Class<? extends EntityLiving> type, int weight, int min, int max, EnumCreatureType kind,
        BiomeGenBase... biomes) {
        if (builtin(type)) EntityRegistry.addSpawn(type, weight, min, max, kind, biomes);
    }
}
