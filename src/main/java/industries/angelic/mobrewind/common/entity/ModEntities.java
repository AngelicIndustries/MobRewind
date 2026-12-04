package industries.angelic.mobrewind.common.entity;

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

import cpw.mods.fml.common.registry.EntityRegistry;
import industries.angelic.behavioral.host.Replacements;
import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.api.mosquito.CrimsonMosquitoSpawnHabitatRegistry;
import industries.angelic.mobrewind.api.rattlesnake.RattlesnakeRegistry;
import industries.angelic.mobrewind.config.MobConfig;

public final class ModEntities {

    private static final int MIMICUBE_ID = 23;

    private static final int MOOSE_ID = 22;

    private static final int WARPED_TOAD_ID = 21;

    private static final int ENDERGRADE_ID = 13;
    private static final int HAMMERHEAD_SHARK_ID = 14;
    private static final int SHARK_TOOTH_ARROW_ID = 15;
    private static final int LOBSTER_ID = 16;
    private static final int KOMODO_DRAGON_ID = 17;
    private static final int CAPUCHIN_MONKEY_ID = 18, TOSSED_ITEM_ID = 19;
    private static final int CAVE_CENTIPEDE_ID = 20;
    private static final int BANANA_SLUG_ID = 65, MANED_WOLF_ID = 66, RAIN_FROG_ID = 67, RHINOCEROS_ID = 68,
        ANTEATER_ID = 69, GELADA_MONKEY_ID = 70, BUNFUNGUS_ID = 71, JERBOA_ID = 72, TUSKLIN_ID = 73, BISON_ID = 74,
        ROCKY_ROLLER_ID = 75, SUGAR_GLIDER_ID = 76, SKUNK_ID = 77, CAIMAN_ID = 78, FROSTSTALKER_ID = 79,
        ICE_SHARD_ID = 80, ANACONDA_ID = 81, UNDERMINER_ID = 82, BLUE_JAY_ID = 83, SEAGULL_ID = 84, TOUCAN_ID = 85,
        POTOO_ID = 86, COMB_JELLY_ID = 87, SEA_BEAR_ID = 88, SKELEWAG_ID = 89, FRILLED_SHARK_ID = 90,
        FLYING_FISH_ID = 91, TRIOPS_ID = 92, MUDSKIPPER_ID = 93, MUD_BALL_ID = 94, CATFISH_ID = 95,
        DEVILS_HOLE_PUPFISH_ID = 96, GIANT_SQUID_ID = 97, MIMIC_OCTOPUS_ID = 98, TERRAPIN_ID = 99, COSMIC_COD_ID = 100,
        FLUTTER_ID = 101, POLLEN_BALL_ID = 102, COSMAW_ID = 103, SKREECHER_ID = 104, MURMUR_ID = 105,
        MURMUR_HEAD_ID = 106, FARSEER_ID = 107, LAVIATHAN_ID = 108, LAVIATHAN_SEAT_ID = 109, VINE_LASSO_ID = 110,
        FART_ID = 111, SQUID_GRAPPLE_ID = 112, TENDON_SEGMENT_ID = 113;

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
    private static final int CRIMSON_MOSQUITO_ID = 10;
    private static final int MOSQUITO_SPIT_ID = 11;
    private static final int RATTLESNAKE_ID = 12;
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
        // Keep third-party IDs separate from the sequential Alex's Mobs ports, and stable without imported assets.
        EntityRegistry.registerModEntity(EntityColossoteus.class, "colossoteus", 1000, MobRewind.MODID, 320, 1, true);
        Replacements.own(MobRewind.MODID + ".colossoteus", EntityColossoteus.class, EntityColossoteus.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityColossoteusSonar.class, "colossoteus_sonar", 1001, MobRewind.MODID, 160, 1, true);
        EntityRegistry.registerModEntity(
            EntityColossoteusFossil.class,
            "colossoteus_fossil",
            1002,
            MobRewind.MODID,
            224,
            1,
            true);
        EntityRegistry.registerModEntity(EntityVoidWorm.class, "void_worm", 60, MobRewind.MODID, 320, 1, true);
        Replacements.own(MobRewind.MODID + ".void_worm", EntityVoidWorm.class, EntityVoidWorm.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityVoidWormPart.class, "void_worm_part", 61, MobRewind.MODID, 320, 1, false);
        EntityRegistry
            .registerModEntity(EntityVoidWormShot.class, "void_worm_shot", 62, MobRewind.MODID, 160, 1, false);
        EntityRegistry.registerModEntity(EntityVoidPortal.class, "void_portal", 63, MobRewind.MODID, 320, 1, false);
        EntityRegistry
            .registerModEntity(EntityVoidWormLoot.class, "void_worm_loot", 64, MobRewind.MODID, 160, 10, false);
        EntityRegistry.registerModEntity(EntityEnderiophage.class, "enderiophage", 55, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".enderiophage", EntityEnderiophage.class, EntityEnderiophage.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityBaldEagle.class, "bald_eagle", 57, MobRewind.MODID, 224, 1, true);
        Replacements.own(MobRewind.MODID + ".bald_eagle", EntityBaldEagle.class, EntityBaldEagle.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityTiger.class, "tiger", 58, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".tiger", EntityTiger.class, EntityTiger.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityTarantulaHawk.class, "tarantula_hawk", 59, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".tarantula_hawk", EntityTarantulaHawk.class, EntityTarantulaHawk.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityEnderiophageRocket.class, "enderiophage_rocket", 56, MobRewind.MODID, 96, 1, true);
        EntityRegistry
            .registerModEntity(EntityCachalotWhale.class, "cachalot_whale", 52, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".cachalot_whale", EntityCachalotWhale.class, EntityCachalotWhale.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityCachalotEcho.class, "cachalot_echo", 53, MobRewind.MODID, 160, 1, true);
        EntityRegistry
            .registerModEntity(EntityLeafcutterAnt.class, "leafcutter_ant", 54, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".leafcutter_ant", EntityLeafcutterAnt.class, EntityLeafcutterAnt.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityKangaroo.class, "kangaroo", 51, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".kangaroo", EntityKangaroo.class, EntityKangaroo.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityTasmanianDevil.class, "tasmanian_devil", 50, MobRewind.MODID, 160, 1, true);
        Replacements
            .own(MobRewind.MODID + ".tasmanian_devil", EntityTasmanianDevil.class, EntityTasmanianDevil.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityPlatypus.class, "platypus", 48, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".platypus", EntityPlatypus.class, EntityPlatypus.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityDropBear.class, "dropbear", 49, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".dropbear", EntityDropBear.class, EntityDropBear.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityEmu.class, "emu", 46, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".emu", EntityEmu.class, EntityEmu.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityEmuEgg.class, "emu_egg", 47, MobRewind.MODID, 64, 1, true);
        EntityRegistry.registerModEntity(EntityStraddler.class, "straddler", 43, MobRewind.MODID, 128, 1, true);
        Replacements.own(MobRewind.MODID + ".straddler", EntityStraddler.class, EntityStraddler.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityStradpole.class, "stradpole", 44, MobRewind.MODID, 96, 1, true);
        Replacements.own(MobRewind.MODID + ".stradpole", EntityStradpole.class, EntityStradpole.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityStraddleboard.class, "straddleboard", 45, MobRewind.MODID, 160, 1, true);
        EntityRegistry.registerModEntity(EntityGuster.class, "guster", 38, MobRewind.MODID, 128, 1, true);
        Replacements.own(MobRewind.MODID + ".guster", EntityGuster.class, EntityGuster.BEHAVIOR);
        EntityRegistry.registerModEntity(EntitySandShot.class, "sand_shot", 39, MobRewind.MODID, 64, 1, true);
        EntityRegistry.registerModEntity(EntityGust.class, "gust", 40, MobRewind.MODID, 64, 1, true);
        EntityRegistry.registerModEntity(EntityWarpedMosco.class, "warped_mosco", 41, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".warped_mosco", EntityWarpedMosco.class, EntityWarpedMosco.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityHemolymph.class, "hemolymph", 42, MobRewind.MODID, 64, 1, true);
        EntityRegistry.registerModEntity(EntityMungus.class, "mungus", 36, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".mungus", EntityMungus.class, EntityMungus.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityMantisShrimp.class, "mantis_shrimp", 37, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".mantis_shrimp", EntityMantisShrimp.class, EntityMantisShrimp.BEHAVIOR);
        industries.angelic.mobrewind.api.mosquito.CrimsonMosquitoTargetRegistry.register(EntityMungus.class);
        EntityRegistry.registerModEntity(
            EntityAlligatorSnappingTurtle.class,
            "alligator_snapping_turtle",
            35,
            MobRewind.MODID,
            160,
            1,
            true);
        Replacements.own(
            MobRewind.MODID + ".alligator_snapping_turtle",
            EntityAlligatorSnappingTurtle.class,
            EntityAlligatorSnappingTurtle.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityCrow.class, "crow", 34, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".crow", EntityCrow.class, EntityCrow.BEHAVIOR);
        industries.angelic.mobrewind.api.snowleopard.SnowLeopardRegistry.registerPrey(e -> e instanceof EntityCrow);
        industries.angelic.mobrewind.api.crow.CrowRegistry.registerFearedAnimal(
            e -> e instanceof EntityElephant || e instanceof EntityEndergrade
                || e instanceof EntityGrizzlyBear
                || e instanceof EntityGorilla
                || e instanceof EntityMoose
                || e instanceof EntityRaccoon
                || e instanceof EntityRattlesnake
                || e instanceof EntitySnowLeopard);
        EntityRegistry.registerModEntity(EntitySpectre.class, "spectre", 33, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".spectre", EntitySpectre.class, EntitySpectre.BEHAVIOR);
        EntityRegistry.registerModEntity(EntitySnowLeopard.class, "snow_leopard", 32, MobRewind.MODID, 160, 3, true);
        Replacements.own(MobRewind.MODID + ".snow_leopard", EntitySnowLeopard.class, EntitySnowLeopard.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityCockroach.class, "cockroach", 27, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".cockroach", EntityCockroach.class, EntityCockroach.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityCockroachEgg.class, "cockroach_egg", 28, MobRewind.MODID, 64, 1, true);
        EntityRegistry.registerModEntity(EntityShoebill.class, "shoebill", 29, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".shoebill", EntityShoebill.class, EntityShoebill.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityElephant.class, "elephant", 30, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".elephant", EntityElephant.class, EntityElephant.BEHAVIOR);
        EntityRegistry.registerModEntity(EntitySoulVulture.class, "soul_vulture", 31, MobRewind.MODID, 128, 1, true);
        Replacements.own(MobRewind.MODID + ".soul_vulture", EntitySoulVulture.class, EntitySoulVulture.BEHAVIOR);
        EntityRegistry.registerModEntity(EntitySeal.class, "seal", 26, MobRewind.MODID, 160, 3, true);
        Replacements.own(MobRewind.MODID + ".seal", EntitySeal.class, EntitySeal.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityRaccoon.class, "raccoon", 24, MobRewind.MODID, 128, 3, true);
        Replacements.own(MobRewind.MODID + ".raccoon", EntityRaccoon.class, EntityRaccoon.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityBlobfish.class, "blobfish", 25, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".blobfish", EntityBlobfish.class, EntityBlobfish.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityMimicube.class, "mimicube", MIMICUBE_ID, MobRewind.MODID, 128, 3, true);
        Replacements.own(MobRewind.MODID + ".mimicube", EntityMimicube.class, EntityMimicube.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityMoose.class, "moose", MOOSE_ID, MobRewind.MODID, 160, 3, true);
        Replacements.own(MobRewind.MODID + ".moose", EntityMoose.class, EntityMoose.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityWarpedToad.class, "warped_toad", WARPED_TOAD_ID, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".warped_toad", EntityWarpedToad.class, EntityWarpedToad.BEHAVIOR);
        EntityRegistry.registerModEntity(
            EntityCaveCentipede.class,
            "cave_centipede",
            CAVE_CENTIPEDE_ID,
            MobRewind.MODID,
            128,
            1,
            true);
        Replacements.own(MobRewind.MODID + ".cave_centipede", EntityCaveCentipede.class, EntityCaveCentipede.BEHAVIOR);
        EntityRegistry.registerModEntity(
            EntityCapuchinMonkey.class,
            "capuchin_monkey",
            CAPUCHIN_MONKEY_ID,
            MobRewind.MODID,
            160,
            3,
            true);
        Replacements
            .own(MobRewind.MODID + ".capuchin_monkey", EntityCapuchinMonkey.class, EntityCapuchinMonkey.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityTossedItem.class, "tossed_item", TOSSED_ITEM_ID, MobRewind.MODID, 80, 1, true);
        EntityRegistry.registerModEntity(
            EntityKomodoDragon.class,
            "komodo_dragon",
            KOMODO_DRAGON_ID,
            MobRewind.MODID,
            160,
            3,
            true);
        Replacements.own(MobRewind.MODID + ".komodo_dragon", EntityKomodoDragon.class, EntityKomodoDragon.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityLobster.class, "lobster", LOBSTER_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".lobster", EntityLobster.class, EntityLobster.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityBananaSlug.class, "banana_slug", BANANA_SLUG_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".banana_slug", EntityBananaSlug.class, EntityBananaSlug.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityLaviathan.class, "laviathan", LAVIATHAN_ID, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".laviathan", EntityLaviathan.class, EntityLaviathan.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityVineLasso.class, "vine_lasso", VINE_LASSO_ID, MobRewind.MODID, 64, 5, true);
        EntityRegistry.registerModEntity(EntityFart.class, "fart", FART_ID, MobRewind.MODID, 64, 5, true);
        EntityRegistry.registerModEntity(
            EntitySquidGrapple.class,
            "squid_grapple",
            SQUID_GRAPPLE_ID,
            MobRewind.MODID,
            64,
            2,
            true);
        EntityRegistry.registerModEntity(
            EntityTendonSegment.class,
            "tendon_segment",
            TENDON_SEGMENT_ID,
            MobRewind.MODID,
            64,
            2,
            true);
        EntityRegistry.registerModEntity(
            EntityLaviathanSeat.class,
            "laviathan_seat",
            LAVIATHAN_SEAT_ID,
            MobRewind.MODID,
            160,
            20,
            false);
        EntityRegistry.registerModEntity(EntityFarseer.class, "farseer", FARSEER_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".farseer", EntityFarseer.class, EntityFarseer.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityMurmur.class, "murmur", MURMUR_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".murmur", EntityMurmur.class, EntityMurmur.BEHAVIOR);
        // Its head flies on a neck that reaches 64 blocks, and moves with the body every tick.
        EntityRegistry
            .registerModEntity(EntityMurmurHead.class, "murmur_head", MURMUR_HEAD_ID, MobRewind.MODID, 128, 1, true);
        Replacements.own(MobRewind.MODID + ".murmur_head", EntityMurmurHead.class, EntityMurmurHead.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntitySkreecher.class, "skreecher", SKREECHER_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".skreecher", EntitySkreecher.class, EntitySkreecher.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityCosmaw.class, "cosmaw", COSMAW_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".cosmaw", EntityCosmaw.class, EntityCosmaw.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityFlutter.class, "flutter", FLUTTER_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".flutter", EntityFlutter.class, EntityFlutter.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityPollenBall.class, "pollen_ball", POLLEN_BALL_ID, MobRewind.MODID, 64, 10, true);
        EntityRegistry
            .registerModEntity(EntityCosmicCod.class, "cosmic_cod", COSMIC_COD_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".cosmic_cod", EntityCosmicCod.class, EntityCosmicCod.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityTerrapin.class, "terrapin", TERRAPIN_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".terrapin", EntityTerrapin.class, EntityTerrapin.BEHAVIOR);
        EntityRegistry.registerModEntity(
            EntityMimicOctopus.class,
            "mimic_octopus",
            MIMIC_OCTOPUS_ID,
            MobRewind.MODID,
            80,
            3,
            true);
        Replacements.own(MobRewind.MODID + ".mimic_octopus", EntityMimicOctopus.class, EntityMimicOctopus.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityGiantSquid.class, "giant_squid", GIANT_SQUID_ID, MobRewind.MODID, 128, 3, true);
        Replacements.own(MobRewind.MODID + ".giant_squid", EntityGiantSquid.class, EntityGiantSquid.BEHAVIOR);
        EntityRegistry.registerModEntity(
            EntityDevilsHolePupfish.class,
            "devils_hole_pupfish",
            DEVILS_HOLE_PUPFISH_ID,
            MobRewind.MODID,
            80,
            3,
            true);
        Replacements.own(
            MobRewind.MODID + ".devils_hole_pupfish",
            EntityDevilsHolePupfish.class,
            EntityDevilsHolePupfish.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityCatfish.class, "catfish", CATFISH_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".catfish", EntityCatfish.class, EntityCatfish.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityMudskipper.class, "mudskipper", MUDSKIPPER_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".mudskipper", EntityMudskipper.class, EntityMudskipper.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityMudBall.class, "mud_ball", MUD_BALL_ID, MobRewind.MODID, 64, 10, true);
        EntityRegistry.registerModEntity(EntityTriops.class, "triops", TRIOPS_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".triops", EntityTriops.class, EntityTriops.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityFlyingFish.class, "flying_fish", FLYING_FISH_ID, MobRewind.MODID, 80, 1, true);
        Replacements.own(MobRewind.MODID + ".flying_fish", EntityFlyingFish.class, EntityFlyingFish.BEHAVIOR);
        EntityRegistry.registerModEntity(
            EntityFrilledShark.class,
            "frilled_shark",
            FRILLED_SHARK_ID,
            MobRewind.MODID,
            80,
            3,
            true);
        Replacements.own(MobRewind.MODID + ".frilled_shark", EntityFrilledShark.class, EntityFrilledShark.BEHAVIOR);
        EntityRegistry.registerModEntity(EntitySkelewag.class, "skelewag", SKELEWAG_ID, MobRewind.MODID, 80, 1, true);
        Replacements.own(MobRewind.MODID + ".skelewag", EntitySkelewag.class, EntitySkelewag.BEHAVIOR);
        EntityRegistry.registerModEntity(EntitySeaBear.class, "sea_bear", SEA_BEAR_ID, MobRewind.MODID, 160, 3, true);
        Replacements.own(MobRewind.MODID + ".sea_bear", EntitySeaBear.class, EntitySeaBear.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityCombJelly.class, "comb_jelly", COMB_JELLY_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".comb_jelly", EntityCombJelly.class, EntityCombJelly.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityPotoo.class, "potoo", POTOO_ID, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".potoo", EntityPotoo.class, EntityPotoo.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityToucan.class, "toucan", TOUCAN_ID, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".toucan", EntityToucan.class, EntityToucan.BEHAVIOR);
        EntityRegistry.registerModEntity(EntitySeagull.class, "seagull", SEAGULL_ID, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".seagull", EntitySeagull.class, EntitySeagull.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityBlueJay.class, "blue_jay", BLUE_JAY_ID, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".blue_jay", EntityBlueJay.class, EntityBlueJay.BEHAVIOR);
        EntityBlueJay.registerRaccoonTeaming();
        EntityRegistry
            .registerModEntity(EntityUnderminer.class, "underminer", UNDERMINER_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".underminer", EntityUnderminer.class, EntityUnderminer.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityAnaconda.class, "anaconda", ANACONDA_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".anaconda", EntityAnaconda.class, EntityAnaconda.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityFroststalker.class, "froststalker", FROSTSTALKER_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".froststalker", EntityFroststalker.class, EntityFroststalker.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityIceShard.class, "ice_shard", ICE_SHARD_ID, MobRewind.MODID, 64, 10, true);
        EntityRegistry.registerModEntity(EntityCaiman.class, "caiman", CAIMAN_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".caiman", EntityCaiman.class, EntityCaiman.BEHAVIOR);
        EntityRegistry.registerModEntity(EntitySkunk.class, "skunk", SKUNK_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".skunk", EntitySkunk.class, EntitySkunk.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntitySugarGlider.class, "sugar_glider", SUGAR_GLIDER_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".sugar_glider", EntitySugarGlider.class, EntitySugarGlider.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityRockyRoller.class, "rocky_roller", ROCKY_ROLLER_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".rocky_roller", EntityRockyRoller.class, EntityRockyRoller.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityBison.class, "bison", BISON_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".bison", EntityBison.class, EntityBison.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityTusklin.class, "tusklin", TUSKLIN_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".tusklin", EntityTusklin.class, EntityTusklin.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityJerboa.class, "jerboa", JERBOA_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".jerboa", EntityJerboa.class, EntityJerboa.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityBunfungus.class, "bunfungus", BUNFUNGUS_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".bunfungus", EntityBunfungus.class, EntityBunfungus.BEHAVIOR);
        EntityRegistry.registerModEntity(
            EntityGeladaMonkey.class,
            "gelada_monkey",
            GELADA_MONKEY_ID,
            MobRewind.MODID,
            80,
            3,
            true);
        Replacements.own(MobRewind.MODID + ".gelada_monkey", EntityGeladaMonkey.class, EntityGeladaMonkey.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityAnteater.class, "anteater", ANTEATER_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".anteater", EntityAnteater.class, EntityAnteater.BEHAVIOR);
        industries.angelic.mobrewind.api.leafcutter.LeafcutterRegistry
            .registerAnteater(e -> e instanceof EntityAnteater);
        EntityRegistry
            .registerModEntity(EntityRhinoceros.class, "rhinoceros", RHINOCEROS_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".rhinoceros", EntityRhinoceros.class, EntityRhinoceros.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityManedWolf.class, "maned_wolf", MANED_WOLF_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".maned_wolf", EntityManedWolf.class, EntityManedWolf.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityRainFrog.class, "rain_frog", RAIN_FROG_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".rain_frog", EntityRainFrog.class, EntityRainFrog.BEHAVIOR);
        EntityRegistry.registerModEntity(
            EntitySharkToothArrow.class,
            "shark_tooth_arrow",
            SHARK_TOOTH_ARROW_ID,
            MobRewind.MODID,
            64,
            1,
            true);
        EntityRegistry.registerModEntity(
            EntityHammerheadShark.class,
            "hammerhead_shark",
            HAMMERHEAD_SHARK_ID,
            MobRewind.MODID,
            160,
            3,
            true);
        Replacements
            .own(MobRewind.MODID + ".hammerhead_shark", EntityHammerheadShark.class, EntityHammerheadShark.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityEndergrade.class, "endergrade", ENDERGRADE_ID, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".endergrade", EntityEndergrade.class, EntityEndergrade.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityRattlesnake.class, "rattlesnake", RATTLESNAKE_ID, MobRewind.MODID, 160, 3, true);
        Replacements.own(MobRewind.MODID + ".rattlesnake", EntityRattlesnake.class, EntityRattlesnake.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityGrizzlyBear.class, "grizzly_bear", GRIZZLY_BEAR_ID, MobRewind.MODID, 160, 3, true);
        Replacements.own(MobRewind.MODID + ".grizzly_bear", EntityGrizzlyBear.class, EntityGrizzlyBear.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityRoadrunner.class, "roadrunner", ROADRUNNER_ID, MobRewind.MODID, 160, 3, true);
        Replacements.own(MobRewind.MODID + ".roadrunner", EntityRoadrunner.class, EntityRoadrunner.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityBoneSerpent.class, "bone_serpent", BONE_SERPENT_ID, MobRewind.MODID, 160, 1, true);
        Replacements.own(MobRewind.MODID + ".bone_serpent", EntityBoneSerpent.class, EntityBoneSerpent.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityGazelle.class, "gazelle", GAZELLE_ID, MobRewind.MODID, 160, 3, true);
        Replacements.own(MobRewind.MODID + ".gazelle", EntityGazelle.class, EntityGazelle.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityCrocodile.class, "crocodile", CROCODILE_ID, MobRewind.MODID, 160, 3, true);
        Replacements.own(MobRewind.MODID + ".crocodile", EntityCrocodile.class, EntityCrocodile.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityFly.class, "fly", FLY_ID, MobRewind.MODID, 64, 3, true);
        Replacements.own(MobRewind.MODID + ".fly", EntityFly.class, EntityFly.BEHAVIOR);
        EntityRegistry
            .registerModEntity(EntityHummingbird.class, "hummingbird", HUMMINGBIRD_ID, MobRewind.MODID, 80, 3, true);
        Replacements.own(MobRewind.MODID + ".hummingbird", EntityHummingbird.class, EntityHummingbird.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityOrca.class, "orca", ORCA_ID, MobRewind.MODID, 160, 3, true);
        Replacements.own(MobRewind.MODID + ".orca", EntityOrca.class, EntityOrca.BEHAVIOR);
        EntityRegistry.registerModEntity(EntitySunbird.class, "sunbird", SUNBIRD_ID, MobRewind.MODID, 192, 1, true);
        Replacements.own(MobRewind.MODID + ".sunbird", EntitySunbird.class, EntitySunbird.BEHAVIOR);
        EntityRegistry.registerModEntity(EntityGorilla.class, "gorilla", GORILLA_ID, MobRewind.MODID, 160, 3, true);
        Replacements.own(MobRewind.MODID + ".gorilla", EntityGorilla.class, EntityGorilla.BEHAVIOR);
        EntityRegistry.registerModEntity(
            EntityCrimsonMosquito.class,
            "crimson_mosquito",
            CRIMSON_MOSQUITO_ID,
            MobRewind.MODID,
            128,
            3,
            true);
        Replacements
            .own(MobRewind.MODID + ".crimson_mosquito", EntityCrimsonMosquito.class, EntityCrimsonMosquito.BEHAVIOR);
        EntityRegistry.registerModEntity(
            EntityMosquitoSpit.class,
            "mosquito_spit",
            MOSQUITO_SPIT_ID,
            MobRewind.MODID,
            64,
            1,
            true);
    }

    public static void registerSpawns() {
        if (MobConfig.enableColossoteusSpawning && MobConfig.colossoteusSpawnWeight > 0) EntityRegistry.addSpawn(
            EntityColossoteus.class,
            MobConfig.colossoteusSpawnWeight,
            1,
            1,
            EnumCreatureType.waterCreature,
            BiomeGenBase.deepOcean);
        if (MobConfig.enableCachalotWhaleSpawning && MobConfig.cachalotWhaleSpawnWeight > 0)
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.cachalot.CachalotRegistry.habitat(b)) EntityRegistry.addSpawn(
                    EntityCachalotWhale.class,
                    MobConfig.cachalotWhaleSpawnWeight,
                    1,
                    2,
                    EnumCreatureType.waterCreature,
                    b);
        if (MobConfig.enableKangarooSpawning && MobConfig.kangarooSpawnWeight > 0)
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.kangaroo.KangarooRegistry.habitat(b)) EntityRegistry
                    .addSpawn(EntityKangaroo.class, MobConfig.kangarooSpawnWeight, 3, 5, EnumCreatureType.creature, b);
        if (MobConfig.enableTasmanianDevilSpawning && MobConfig.tasmanianDevilSpawnWeight > 0)
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.tasmanian.TasmanianRegistry.habitat(b)) EntityRegistry.addSpawn(
                    EntityTasmanianDevil.class,
                    MobConfig.tasmanianDevilSpawnWeight,
                    1,
                    2,
                    EnumCreatureType.creature,
                    b);
        if (MobConfig.enableDropbearSpawning && MobConfig.dropbearSpawnWeight > 0)
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.dropbear.DropbearRegistry.habitat(b)) EntityRegistry
                    .addSpawn(EntityDropBear.class, MobConfig.dropbearSpawnWeight, 1, 1, EnumCreatureType.monster, b);
        if (MobConfig.enablePlatypusSpawning && MobConfig.platypusSpawnWeight > 0)
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.platypus.PlatypusRegistry.isHabitat(b)) EntityRegistry
                    .addSpawn(EntityPlatypus.class, MobConfig.platypusSpawnWeight, 1, 2, EnumCreatureType.creature, b);
        if (MobConfig.enableEmuSpawning && MobConfig.emuSpawnWeight > 0) for (BiomeGenBase b : BiomeGenBase
            .getBiomeGenArray())
            if (industries.angelic.mobrewind.api.emu.EmuRegistry.isHabitat(b))
                EntityRegistry.addSpawn(EntityEmu.class, MobConfig.emuSpawnWeight, 2, 5, EnumCreatureType.creature, b);
        for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray()) {
            if (!industries.angelic.mobrewind.api.straddler.StraddlerRegistry.habitat(b)) continue;
            if (MobConfig.enableStraddlerSpawning && MobConfig.straddlerSpawnWeight > 0) EntityRegistry
                .addSpawn(EntityStraddler.class, MobConfig.straddlerSpawnWeight, 1, 3, EnumCreatureType.monster, b);
            if (MobConfig.enableStradpoleSpawning && MobConfig.stradpoleSpawnWeight > 0) EntityRegistry.addSpawn(
                EntityStradpole.class,
                MobConfig.stradpoleSpawnWeight,
                1,
                1,
                EnumCreatureType.waterCreature,
                b);
        }
        if (MobConfig.enableWarpedMoscoSpawning && MobConfig.warpedMoscoSpawnWeight > 0)
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.warpedmosco.WarpedMoscoRegistry.habitat(b))
                    EntityRegistry.addSpawn(
                        EntityWarpedMosco.class,
                        MobConfig.warpedMoscoSpawnWeight,
                        1,
                        1,
                        EnumCreatureType.monster,
                        b);
        if (MobConfig.enableGusterSpawning && MobConfig.gusterSpawnWeight > 0)
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.guster.GusterRegistry.isHabitat(b)) EntityRegistry
                    .addSpawn(EntityGuster.class, MobConfig.gusterSpawnWeight, 1, 2, EnumCreatureType.monster, b);
        if (MobConfig.enableMantisShrimpSpawning && MobConfig.mantisShrimpSpawnWeight > 0)
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.mantisshrimp.MantisShrimpRegistry.habitat(b))
                    EntityRegistry.addSpawn(
                        EntityMantisShrimp.class,
                        MobConfig.mantisShrimpSpawnWeight,
                        1,
                        4,
                        EnumCreatureType.waterCreature,
                        b);
        if (MobConfig.enableMungusSpawning && MobConfig.mungusSpawnWeight > 0)
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.mungus.MungusRegistry.habitat(biome)) EntityRegistry
                    .addSpawn(EntityMungus.class, MobConfig.mungusSpawnWeight, 3, 5, EnumCreatureType.creature, biome);
        if (MobConfig.enableSnappingTurtleSpawning && MobConfig.snappingTurtleSpawnWeight > 0) {
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.snappingturtle.SnappingTurtleRegistry.habitat(b))
                    EntityRegistry.addSpawn(
                        EntityAlligatorSnappingTurtle.class,
                        MobConfig.snappingTurtleSpawnWeight,
                        1,
                        2,
                        EnumCreatureType.creature,
                        b);
        }
        if (MobConfig.enableCrowSpawning && MobConfig.crowSpawnWeight > 0) {
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.crow.CrowRegistry.habitat(b)) EntityRegistry
                    .addSpawn(EntityCrow.class, MobConfig.crowSpawnWeight, 3, 5, EnumCreatureType.creature, b);
        }
        if (MobConfig.enableSpectreSpawning && MobConfig.spectreSpawnWeight > 0) {
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.spectre.SpectreRegistry.isHabitat(b)) EntityRegistry
                    .addSpawn(EntitySpectre.class, MobConfig.spectreSpawnWeight, 1, 2, EnumCreatureType.creature, b);
        }
        if (MobConfig.enableSnowLeopardSpawning && MobConfig.snowLeopardSpawnWeight > 0) {
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.snowleopard.SnowLeopardRegistry.isHabitat(b))
                    EntityRegistry.addSpawn(
                        EntitySnowLeopard.class,
                        MobConfig.snowLeopardSpawnWeight,
                        1,
                        2,
                        EnumCreatureType.creature,
                        b);
        }
        if (MobConfig.enableSoulVultureSpawning && MobConfig.soulVultureSpawnWeight > 0
            && !MobConfig.soulVultureSpawnOnFossil) {
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && industries.angelic.mobrewind.api.soulvulture.SoulVultureRegistry.isHabitat(biome))
                    EntityRegistry.addSpawn(
                        EntitySoulVulture.class,
                        MobConfig.soulVultureSpawnWeight,
                        2,
                        3,
                        EnumCreatureType.monster,
                        biome);
        }
        if (MobConfig.enableElephantSpawning && MobConfig.elephantSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.elephant.ElephantRegistry.isHabitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityElephant.class,
                MobConfig.elephantSpawnWeight,
                3,
                5,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[0]));
        }
        if (MobConfig.enableShoebillSpawning && MobConfig.shoebillSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.shoebill.ShoebillRegistry.isHabitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityShoebill.class,
                MobConfig.shoebillSpawnWeight,
                1,
                2,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[0]));
        }
        if (MobConfig.enableCockroachSpawning && MobConfig.cockroachSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.cockroach.CockroachRegistry.isHabitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityCockroach.class,
                MobConfig.cockroachSpawnWeight,
                5,
                5,
                EnumCreatureType.ambient,
                biomes.toArray(new BiomeGenBase[0]));
        }
        if (MobConfig.enableSealSpawning && MobConfig.sealSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.seal.SealRegistry.isHabitat(biome)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntitySeal.class,
                MobConfig.sealSpawnWeight,
                MobConfig.sealSpawnMinGroup,
                Math.max(MobConfig.sealSpawnMinGroup, MobConfig.sealSpawnMaxGroup),
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[0]));
        }
        if (MobConfig.enableBlobfishSpawning && MobConfig.blobfishSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.blobfish.BlobfishRegistry.isHabitat(biome)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityBlobfish.class,
                MobConfig.blobfishSpawnWeight,
                MobConfig.blobfishSpawnMinGroup,
                Math.max(MobConfig.blobfishSpawnMinGroup, MobConfig.blobfishSpawnMaxGroup),
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[0]));
        }
        if (MobConfig.enableRaccoonSpawning && MobConfig.raccoonSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.raccoon.RaccoonRegistry.isHabitat(biome)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityRaccoon.class,
                MobConfig.raccoonSpawnWeight,
                2,
                4,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[0]));
        }
        if (MobConfig.enableMimicubeSpawning && MobConfig.mimicubeSpawnWeight > 0
            && !MobConfig.mimicubeSpawnInEndCity) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.mimicube.MimicubeRegistry.isHabitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityMimicube.class,
                MobConfig.mimicubeSpawnWeight,
                1,
                3,
                EnumCreatureType.monster,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableMooseSpawning && MobConfig.mooseSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.moose.MooseRegistry.isHabitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityMoose.class,
                MobConfig.mooseSpawnWeight,
                3,
                4,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableWarpedToadSpawning && MobConfig.warpedToadSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.warpedtoad.WarpedToadRegistry.isHabitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityWarpedToad.class,
                MobConfig.warpedToadSpawnWeight,
                5,
                5,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableCaveCentipedeSpawning && MobConfig.caveCentipedeSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.centipede.CentipedeRegistry.isHabitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityCaveCentipede.class,
                MobConfig.caveCentipedeSpawnWeight,
                1,
                1,
                net.minecraft.entity.EnumCreatureType.monster,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableCapuchinMonkeySpawning && MobConfig.capuchinMonkeySpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.capuchin.CapuchinRegistry.isHabitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityCapuchinMonkey.class,
                MobConfig.capuchinMonkeySpawnWeight,
                9,
                16,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableKomodoDragonSpawning && MobConfig.komodoDragonSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.komodo.KomodoRegistry.isHabitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityKomodoDragon.class,
                MobConfig.komodoDragonSpawnWeight,
                1,
                2,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableBananaSlugSpawning && MobConfig.bananaSlugSpawnWeight > 0) {
            // Mega taiga and its spruce variant, the nearest to the redwood forests banana slugs live in.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (int id : new int[] { 32, 33, 160, 161 }) {
                BiomeGenBase biome = BiomeGenBase.getBiome(id);
                if (biome != null) biomes.add(biome);
            }
            EntityRegistry.addSpawn(
                EntityBananaSlug.class,
                MobConfig.bananaSlugSpawnWeight,
                1,
                2,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableManedWolfSpawning && MobConfig.manedWolfSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.SAVANNA)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityManedWolf.class,
                MobConfig.manedWolfSpawnWeight,
                1,
                1,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableRainFrogSpawning && MobConfig.rainFrogSpawnWeight > 0) {
            // Deserts, as Alex's Mobs' frog; it only comes out on sand while it rains.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.DRY)
                    && BiomeDictionary.isBiomeOfType(biome, Type.HOT)
                    && BiomeDictionary.isBiomeOfType(biome, Type.SANDY)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.MESA)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityRainFrog.class,
                MobConfig.rainFrogSpawnWeight,
                1,
                3,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableRhinocerosSpawning && MobConfig.rhinocerosSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.SAVANNA)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityRhinoceros.class,
                MobConfig.rhinocerosSpawnWeight,
                3,
                5,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableAnteaterSpawning && MobConfig.anteaterSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.JUNGLE)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityAnteater.class,
                MobConfig.anteaterSpawnWeight,
                1,
                3,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableGeladaMonkeySpawning && MobConfig.geladaMonkeySpawnWeight > 0) {
            // Highland meadows in Alex's Mobs: extreme hills that aren't snowy.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.MOUNTAIN)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.SNOWY)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityGeladaMonkey.class,
                MobConfig.geladaMonkeySpawnWeight,
                9,
                16,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableBunfungusSpawning && MobConfig.bunfungusSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.MUSHROOM)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityBunfungus.class,
                MobConfig.bunfungusSpawnWeight,
                1,
                1,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableJerboaSpawning && MobConfig.jerboaSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.DRY)
                    && BiomeDictionary.isBiomeOfType(biome, Type.HOT)
                    && BiomeDictionary.isBiomeOfType(biome, Type.SANDY)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.MESA)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityJerboa.class,
                MobConfig.jerboaSpawnWeight,
                1,
                3,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableTusklinSpawning && MobConfig.tusklinSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.SNOWY)
                    && (BiomeDictionary.isBiomeOfType(biome, Type.PLAINS)
                        || BiomeDictionary.isBiomeOfType(biome, Type.WASTELAND))
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityTusklin.class,
                MobConfig.tusklinSpawnWeight,
                3,
                5,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableBisonSpawning && MobConfig.bisonSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.PLAINS)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.SAVANNA)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.HOT)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityBison.class,
                MobConfig.bisonSpawnWeight,
                6,
                10,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableRockyRollerSpawning && MobConfig.rockyRollerSpawnWeight > 0) {
            // Alex's Mobs keeps it to dripstone and stone caves; here it spawns in the dark below y 50.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && !BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.MUSHROOM)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityRockyRoller.class,
                MobConfig.rockyRollerSpawnWeight,
                1,
                1,
                EnumCreatureType.monster,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableSugarGliderSpawning && MobConfig.sugarGliderSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.FOREST)
                    && biome.biomeName.toLowerCase(Locale.ROOT)
                        .contains("birch")
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntitySugarGlider.class,
                MobConfig.sugarGliderSpawnWeight,
                2,
                4,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableSkunkSpawning && MobConfig.skunkSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.FOREST)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.SAVANNA)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.COLD)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.SNOWY)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.JUNGLE)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntitySkunk.class,
                MobConfig.skunkSpawnWeight,
                1,
                2,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableCaimanSpawning && MobConfig.caimanSpawnWeight > 0) {
            // Alex's Mobs keeps it to mangrove swamps, which 1.7.10 lacks.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.SWAMP)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.COLD)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.SNOWY)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityCaiman.class,
                MobConfig.caimanSpawnWeight,
                2,
                4,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableFroststalkerSpawning && MobConfig.froststalkerSpawnWeight > 0) {
            // Alex's Mobs keeps it to ice spikes and frozen peaks.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.SNOWY)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.FOREST)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.BEACH)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.RIVER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityFroststalker.class,
                MobConfig.froststalkerSpawnWeight,
                5,
                7,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableAnacondaSpawning && MobConfig.anacondaSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.SWAMP)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityAnaconda.class,
                MobConfig.anacondaSpawnWeight,
                1,
                1,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableUnderminerSpawning && MobConfig.underminerSpawnWeight > 0) {
            // Alex's Mobs spawns it in mineshafts at weight 50; here it spawns as an ambient mob by mineshaft
            // rails, fences and cobwebs.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && !BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityUnderminer.class,
                MobConfig.underminerSpawnWeight,
                1,
                1,
                EnumCreatureType.ambient,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableBlueJaySpawning && MobConfig.blueJaySpawnWeight > 0) {
            // Alex's Mobs' ALL_FOREST: forests and taigas, not jungles.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) if (biome != null
                && (BiomeDictionary.isBiomeOfType(biome, Type.FOREST)
                    || BiomeDictionary.isBiomeOfType(biome, Type.CONIFEROUS))
                && !BiomeDictionary.isBiomeOfType(biome, Type.JUNGLE)
                && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityBlueJay.class,
                MobConfig.blueJaySpawnWeight,
                2,
                4,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableSeagullSpawning && MobConfig.seagullSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.BEACH)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntitySeagull.class,
                MobConfig.seagullSpawnWeight,
                3,
                6,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableToucanSpawning && MobConfig.toucanSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.JUNGLE)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityToucan.class,
                MobConfig.toucanSpawnWeight,
                5,
                5,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enablePotooSpawning && MobConfig.potooSpawnWeight > 0) {
            // Alex's Mobs' dark forest: Forge's roofed forest is spooky, dense forest.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.FOREST)
                    && BiomeDictionary.isBiomeOfType(biome, Type.SPOOKY)
                    && BiomeDictionary.isBiomeOfType(biome, Type.DENSE)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityPotoo.class,
                MobConfig.potooSpawnWeight,
                1,
                1,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableCombJellySpawning && MobConfig.combJellySpawnWeight > 0) {
            // Alex's Mobs' frozen oceans; 1.7.10 barely makes those, so deep oceans too, at night in the dark.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) if (biome != null
                && (biome == BiomeGenBase.deepOcean || BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
                    && (BiomeDictionary.isBiomeOfType(biome, Type.SNOWY)
                        || BiomeDictionary.isBiomeOfType(biome, Type.COLD)))
                && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityCombJelly.class,
                MobConfig.combJellySpawnWeight,
                2,
                3,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableSkelewagSpawning && MobConfig.skelewagSpawnWeight > 0) {
            // Alex's Mobs keeps them to shipwrecks by default; 1.7.10 has none, so they haunt the deep ocean as its
            // unrestricted setting has it.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && biome == BiomeGenBase.deepOcean
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntitySkelewag.class,
                MobConfig.skelewagSpawnWeight,
                2,
                3,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableFrilledSharkSpawning && MobConfig.frilledSharkSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && biome == BiomeGenBase.deepOcean
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityFrilledShark.class,
                MobConfig.frilledSharkSpawnWeight,
                1,
                1,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableFlyingFishSpawning && MobConfig.flyingFishSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.COLD)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.SNOWY)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityFlyingFish.class,
                MobConfig.flyingFishSpawnWeight,
                3,
                6,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableTriopsSpawning && MobConfig.triopsSpawnWeight > 0) {
            // Alex's Mobs' deserts: hot sandy biomes, not beaches or mesas.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.SANDY)
                    && BiomeDictionary.isBiomeOfType(biome, Type.HOT)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.BEACH)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.MESA)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityTriops.class,
                MobConfig.triopsSpawnWeight,
                2,
                6,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableMudskipperSpawning && MobConfig.mudskipperSpawnWeight > 0) {
            // Alex's Mobs' mangrove swamps: swamps, on Et Futurum's mud or a shore beside water.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.SWAMP)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityMudskipper.class,
                MobConfig.mudskipperSpawnWeight,
                2,
                4,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableCatfishSpawning && MobConfig.catfishSpawnWeight > 0) {
            // Alex's Mobs' swamps and rivers that aren't cold.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) if (biome != null
                && (BiomeDictionary.isBiomeOfType(biome, Type.SWAMP) || BiomeDictionary.isBiomeOfType(biome, Type.RIVER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.COLD))
                && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityCatfish.class,
                MobConfig.catfishSpawnWeight,
                1,
                3,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableDevilsHolePupfishSpawning && MobConfig.devilsHolePupfishSpawnWeight > 0) {
            // Alex's Mobs' overworld; getCanSpawnHere keeps them to cave water in the pupfish chunk.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) if (biome != null && true
                && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityDevilsHolePupfish.class,
                MobConfig.devilsHolePupfishSpawnWeight,
                5,
                12,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableGiantSquidSpawning && MobConfig.giantSquidSpawnWeight > 0) {
            // Alex's Mobs' deep oceans: oceans as deep as vanilla's deep ocean.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
                    && biome.rootHeight <= BiomeGenBase.deepOcean.rootHeight
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityGiantSquid.class,
                MobConfig.giantSquidSpawnWeight,
                1,
                2,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableMimicOctopusSpawning && MobConfig.mimicOctopusSpawnWeight > 0) {
            // Alex's Mobs' warm oceans, which 1.7.10 lacks: oceans that are neither cold nor deep.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.COLD)
                    && biome.rootHeight > BiomeGenBase.deepOcean.rootHeight
                    && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityMimicOctopus.class,
                MobConfig.mimicOctopusSpawnWeight,
                1,
                2,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableTerrapinSpawning && MobConfig.terrapinSpawnWeight > 0) {
            // Alex's Mobs' ice-free rivers.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) if (biome != null
                && (BiomeDictionary.isBiomeOfType(biome, Type.RIVER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.COLD))
                && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityTerrapin.class,
                MobConfig.terrapinSpawnWeight,
                1,
                2,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableLobsterSpawning && MobConfig.lobsterSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.lobster.LobsterRegistry.isHabitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityLobster.class,
                MobConfig.lobsterSpawnWeight,
                3,
                5,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableHammerheadSharkSpawning && MobConfig.hammerheadSharkSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.hammerhead.HammerheadRegistry.isHabitat(biome)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityHammerheadShark.class,
                MobConfig.hammerheadSharkSpawnWeight,
                2,
                3,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableLaviathanSpawning && MobConfig.laviathanSpawnWeight > 0) {
            // Alex's Mobs' Nether lava lakes. 1.7.10 only samples liquid spots for its water creatures.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.NETHER)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityLaviathan.class,
                MobConfig.laviathanSpawnWeight,
                1,
                1,
                EnumCreatureType.waterCreature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableFarseerSpawning && MobConfig.farseerSpawnWeight > 0) {
            // Alex's Mobs' every biome but mushroom islands; it comes only near the edge of the world.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && !BiomeDictionary.isBiomeOfType(biome, Type.MUSHROOM)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityFarseer.class,
                MobConfig.farseerSpawnWeight,
                1,
                1,
                EnumCreatureType.monster,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableMurmurSpawning && MobConfig.murmurSpawnWeight > 0) {
            // Alex's Mobs' overworld caves but oceans and mushroom islands, deeper than cave centipedes.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.OCEAN)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.MUSHROOM)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityMurmur.class,
                MobConfig.murmurSpawnWeight,
                1,
                1,
                EnumCreatureType.monster,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableSkreecherSpawning && MobConfig.skreecherSpawnWeight > 0) {
            // Alex's Mobs' deep dark, which 1.7.10 lacks: under any overworld biome, deep in dark stone caves.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntitySkreecher.class,
                MobConfig.skreecherSpawnWeight,
                1,
                1,
                EnumCreatureType.monster,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableCosmawSpawning && MobConfig.cosmawSpawnWeight > 0) {
            // Alex's Mobs' End biomes.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityCosmaw.class,
                MobConfig.cosmawSpawnWeight,
                1,
                2,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableFlutterSpawning && MobConfig.flutterSpawnWeight > 0) {
            // Alex's Mobs' lush caves, which 1.7.10 lacks: under any overworld biome, on moss in the dark.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && !BiomeDictionary.isBiomeOfType(biome, Type.NETHER)
                    && !BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityFlutter.class,
                MobConfig.flutterSpawnWeight,
                2,
                4,
                EnumCreatureType.ambient,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableCosmicCodSpawning && MobConfig.cosmicCodSpawnWeight > 0) {
            // Alex's Mobs' End biomes, as an ambient school.
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (biome != null && BiomeDictionary.isBiomeOfType(biome, Type.END)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityCosmicCod.class,
                MobConfig.cosmicCodSpawnWeight,
                3,
                7,
                EnumCreatureType.ambient,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableEndergradeSpawning && MobConfig.endergradeSpawnWeight > 0) {
            // Enderiophage habitats are separately typed: no central-island or unrelated-End-biome substitution.
            List<BiomeGenBase> endergradeBiomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.endergrade.EndergradeRegistry.isHabitat(biome))
                    endergradeBiomes.add(biome);
            EntityRegistry.addSpawn(
                EntityEndergrade.class,
                MobConfig.endergradeSpawnWeight,
                2,
                6,
                EnumCreatureType.creature,
                endergradeBiomes.toArray(new BiomeGenBase[endergradeBiomes.size()]));
        }
        if (MobConfig.enableEnderiophageSpawning && MobConfig.enderiophageSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.enderiophage.EnderiophageRegistry.habitat(biome))
                    biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityEnderiophage.class,
                MobConfig.enderiophageSpawnWeight,
                2,
                2,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info(
                "Enderiophage exact habitat providers resolved {} biomes; central End is excluded",
                biomes.size());
        }
        if (MobConfig.enableBaldEagleSpawning && MobConfig.baldEagleSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.baldeagle.BaldEagleRegistry.habitat(biome)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityBaldEagle.class,
                MobConfig.baldEagleSpawnWeight,
                2,
                4,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableTigerSpawning && MobConfig.tigerSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.tiger.TigerRegistry.habitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityTiger.class,
                MobConfig.tigerSpawnWeight,
                1,
                3,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info(
                "Tiger exact bamboo/cherry habitat providers resolved {} biomes; ordinary jungles excluded",
                biomes.size());
        }
        if (MobConfig.enableTarantulaHawkSpawning && MobConfig.tarantulaHawkSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray())
                if (industries.angelic.mobrewind.api.tarantulahawk.TarantulaHawkRegistry.habitat(b)) biomes.add(b);
            EntityRegistry.addSpawn(
                EntityTarantulaHawk.class,
                MobConfig.tarantulaHawkSpawnWeight,
                1,
                1,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
        }
        if (MobConfig.enableRattlesnakeSpawning && MobConfig.rattlesnakeSpawnWeight > 0) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray())
                if (RattlesnakeRegistry.isHabitat(biome)) biomes.add(biome);
            EntityRegistry.addSpawn(
                EntityRattlesnake.class,
                MobConfig.rattlesnakeSpawnWeight,
                1,
                2,
                EnumCreatureType.creature,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Rattlesnake spawning in {} biomes", biomes.size());
        }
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

        if (MobConfig.enableCrimsonMosquitoSpawning) {
            List<BiomeGenBase> biomes = new ArrayList<>();
            for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
                if (CrimsonMosquitoSpawnHabitatRegistry.isHabitat(biome)) biomes.add(biome);
            }
            EntityRegistry.addSpawn(
                EntityCrimsonMosquito.class,
                15,
                4,
                4,
                EnumCreatureType.monster,
                biomes.toArray(new BiomeGenBase[biomes.size()]));
            MobRewind.LOG.info("Enabled built-in Crimson Mosquito spawning in {} Crimson Forest biomes", biomes.size());
        } else {
            MobRewind.LOG.info("Built-in Crimson Mosquito spawning is disabled; the entity remains available to JAS");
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
