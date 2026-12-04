package industries.angelic.mobrewind.gametest;

import java.util.function.Function;

import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.WorldSettings;

import industries.angelic.behavioral.gametest.GameTest;
import industries.angelic.behavioral.gametest.TestContext;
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
import industries.angelic.mobrewind.common.entity.EntityColossoteus;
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
import industries.angelic.mobrewind.common.entity.EntityLeafcutterAnt;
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
import industries.angelic.mobrewind.common.entity.EntitySeaBear;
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
import industries.angelic.mobrewind.common.entity.EntityVoidWorm;
import industries.angelic.mobrewind.common.entity.EntityWarpedMosco;
import industries.angelic.mobrewind.common.entity.EntityWarpedToad;

/**
 * The least every mob on Behavioral must do: spawn where it lives, run 600 ticks without its brain failing or
 * anything outside its motor turning it, and come through a save and load halfway.
 */
public final class MobRewindSoakGameTests {

    private static final String SOAK = "spawns, runs 600 ticks with its brain working and no foreign writes, saves and loads";

    private MobRewindSoakGameTests() {}

    /** Where a mob lives, and where it is spawned there. */
    enum Place {
        /** On the arena floor. */
        LAND,
        /** On the floor beside a pond 3 deep. */
        SHORE,
        /** In a glass-walled pool 8 deep. */
        WATER,
        /** In a lava pool 3 deep, flush with the floor. */
        LAVA,
        /** On the floor beside that lava pool. */
        LAVA_SHORE,
        /** Three blocks above the floor. */
        AIR
    }

    private static <E extends EntityLiving> void soak(TestContext t, Function<World, E> factory, Place place) {
        t.player("Watcher", 0, -14)
            .gameMode(WorldSettings.GameType.CREATIVE);
        EntityLiving[] mob = new EntityLiving[1];
        switch (place) {
            case SHORE:
                t.fill(3, -3, -4, 9, -1, 4, Blocks.water);
                mob[0] = t.spawn(factory, -2, 0);
                break;
            case WATER:
                t.fill(-12, 0, -12, 12, 8, 12, Blocks.glass);
                t.fill(-11, 0, -11, 11, 7, 11, Blocks.water);
                t.fill(-11, 8, -11, 11, 8, 11, Blocks.air);
                mob[0] = t.spawnAt(factory, 0, 3, 0, false);
                break;
            case LAVA:
            case LAVA_SHORE:
                t.fill(-7, -3, -7, 7, -1, 7, Blocks.lava);
                mob[0] = place == Place.LAVA ? t.spawnAt(factory, 0, -2, 0, false) : t.spawn(factory, -9, 0);
                break;
            case AIR:
                mob[0] = t.spawnAt(factory, 0, 3, 0, false);
                break;
            default:
                mob[0] = t.spawn(factory, 0, 0);
        }
        check(t, mob);
    }

    private static void check(TestContext t, EntityLiving[] mob) {
        t.always(
            "its brain runs",
            () -> !t.brain(mob[0])
                .hasFailed());
        t.always(
            "nothing but its motor turns or moves it",
            () -> t.brain(mob[0])
                .foreignWrites() == 0);
        t.sequence()
            .waitTicks(300)
            .then(() -> mob[0] = Reload.of(t, mob[0]))
            .waitTicks(300)
            .then(() -> t.check(mob[0].isEntityAlive(), "it died"))
            .succeed();
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void colossoteus(TestContext t) {
        // Stone, not glass, which it breaks; as big a pool as the arena holds, for a body 28 blocks long.
        t.player("Watcher", 0, 0)
            .gameMode(WorldSettings.GameType.CREATIVE);
        t.fill(-24, -3, -24, 24, 9, 24, Blocks.stone);
        t.fill(-23, -3, -23, 23, 8, 23, Blocks.water);
        t.fill(-23, 9, -23, 23, 9, 23, Blocks.air);
        EntityLiving[] mob = { t.spawnAt(EntityColossoteus::new, 0, 2, 0, false) };
        check(t, mob);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void kangaroo(TestContext t) {
        soak(t, EntityKangaroo::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void tasmanianDevil(TestContext t) {
        soak(t, EntityTasmanianDevil::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void dropBear(TestContext t) {
        soak(t, EntityDropBear::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void emu(TestContext t) {
        soak(t, EntityEmu::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void mungus(TestContext t) {
        soak(t, EntityMungus::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void cockroach(TestContext t) {
        soak(t, EntityCockroach::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void snowLeopard(TestContext t) {
        soak(t, EntitySnowLeopard::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void moose(TestContext t) {
        soak(t, EntityMoose::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void mimicube(TestContext t) {
        soak(t, EntityMimicube::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void raccoon(TestContext t) {
        soak(t, EntityRaccoon::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void rattlesnake(TestContext t) {
        soak(t, EntityRattlesnake::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void roadrunner(TestContext t) {
        soak(t, EntityRoadrunner::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void gazelle(TestContext t) {
        soak(t, EntityGazelle::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void crow(TestContext t) {
        soak(t, EntityCrow::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void enderiophage(TestContext t) {
        soak(t, EntityEnderiophage::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void platypus(TestContext t) {
        soak(t, EntityPlatypus::new, Place.SHORE);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void alligatorSnappingTurtle(TestContext t) {
        soak(t, EntityAlligatorSnappingTurtle::new, Place.SHORE);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void seal(TestContext t) {
        soak(t, EntitySeal::new, Place.SHORE);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void shoebill(TestContext t) {
        soak(t, EntityShoebill::new, Place.SHORE);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void blobfish(TestContext t) {
        soak(t, EntityBlobfish::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void lobster(TestContext t) {
        soak(t, EntityLobster::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void hammerheadShark(TestContext t) {
        soak(t, EntityHammerheadShark::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void boneSerpent(TestContext t) {
        soak(t, EntityBoneSerpent::new, Place.LAVA);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void stradpole(TestContext t) {
        soak(t, EntityStradpole::new, Place.LAVA);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void straddler(TestContext t) {
        soak(t, EntityStraddler::new, Place.LAVA_SHORE);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void fly(TestContext t) {
        soak(t, EntityFly::new, Place.AIR);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void hummingbird(TestContext t) {
        soak(t, EntityHummingbird::new, Place.AIR);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void sunbird(TestContext t) {
        soak(t, EntitySunbird::new, Place.AIR);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void spectre(TestContext t) {
        soak(t, EntitySpectre::new, Place.AIR);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void soulVulture(TestContext t) {
        soak(t, EntitySoulVulture::new, Place.AIR);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void guster(TestContext t) {
        soak(t, EntityGuster::new, Place.AIR);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void warpedMosco(TestContext t) {
        soak(t, EntityWarpedMosco::new, Place.AIR);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void crimsonMosquito(TestContext t) {
        soak(t, EntityCrimsonMosquito::new, Place.AIR);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void endergrade(TestContext t) {
        soak(t, EntityEndergrade::new, Place.AIR);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void tiger(TestContext t) {
        soak(t, EntityTiger::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void komodoDragon(TestContext t) {
        soak(t, EntityKomodoDragon::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void warpedToad(TestContext t) {
        soak(t, EntityWarpedToad::new, Place.SHORE);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void grizzlyBear(TestContext t) {
        soak(t, EntityGrizzlyBear::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void gorilla(TestContext t) {
        soak(t, EntityGorilla::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void elephant(TestContext t) {
        soak(t, EntityElephant::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void crocodile(TestContext t) {
        soak(t, EntityCrocodile::new, Place.SHORE);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void capuchinMonkey(TestContext t) {
        soak(t, EntityCapuchinMonkey::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void tarantulaHawk(TestContext t) {
        soak(t, EntityTarantulaHawk::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void leafcutterAnt(TestContext t) {
        soak(t, EntityLeafcutterAnt::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void baldEagle(TestContext t) {
        soak(t, EntityBaldEagle::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void orca(TestContext t) {
        soak(t, EntityOrca::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void cachalotWhale(TestContext t) {
        soak(t, EntityCachalotWhale::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void mantisShrimp(TestContext t) {
        soak(t, EntityMantisShrimp::new, Place.SHORE);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void caveCentipede(TestContext t) {
        soak(t, EntityCaveCentipede::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void voidWorm(TestContext t) {
        soak(t, EntityVoidWorm::new, Place.AIR);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void bananaSlug(TestContext t) {
        soak(t, EntityBananaSlug::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void laviathan(TestContext t) {
        soak(t, EntityLaviathan::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void farseer(TestContext t) {
        soak(t, EntityFarseer::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void murmur(TestContext t) {
        soak(t, EntityMurmur::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void skreecher(TestContext t) {
        soak(t, EntitySkreecher::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void cosmaw(TestContext t) {
        soak(t, EntityCosmaw::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void flutter(TestContext t) {
        soak(t, EntityFlutter::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void cosmicCod(TestContext t) {
        soak(t, EntityCosmicCod::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void terrapin(TestContext t) {
        soak(t, EntityTerrapin::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void mimicOctopus(TestContext t) {
        soak(t, EntityMimicOctopus::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void giantSquid(TestContext t) {
        soak(t, EntityGiantSquid::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void devilsHolePupfish(TestContext t) {
        soak(t, EntityDevilsHolePupfish::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void catfish(TestContext t) {
        soak(t, EntityCatfish::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void mudskipper(TestContext t) {
        soak(t, EntityMudskipper::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void triops(TestContext t) {
        soak(t, EntityTriops::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void flyingFish(TestContext t) {
        soak(t, EntityFlyingFish::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void frilledShark(TestContext t) {
        soak(t, EntityFrilledShark::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void skelewag(TestContext t) {
        soak(t, EntitySkelewag::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void seaBear(TestContext t) {
        soak(t, EntitySeaBear::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void combJelly(TestContext t) {
        soak(t, EntityCombJelly::new, Place.WATER);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void potoo(TestContext t) {
        soak(t, EntityPotoo::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void toucan(TestContext t) {
        soak(t, EntityToucan::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void seagull(TestContext t) {
        soak(t, EntitySeagull::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void blueJay(TestContext t) {
        soak(t, EntityBlueJay::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void underminer(TestContext t) {
        soak(t, EntityUnderminer::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void anaconda(TestContext t) {
        soak(t, EntityAnaconda::new, Place.SHORE);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void froststalker(TestContext t) {
        soak(t, EntityFroststalker::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void caiman(TestContext t) {
        soak(t, EntityCaiman::new, Place.SHORE);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void skunk(TestContext t) {
        soak(t, EntitySkunk::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void sugarGlider(TestContext t) {
        soak(t, EntitySugarGlider::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void rockyRoller(TestContext t) {
        soak(t, EntityRockyRoller::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void bison(TestContext t) {
        soak(t, EntityBison::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void tusklin(TestContext t) {
        soak(t, EntityTusklin::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void jerboa(TestContext t) {
        soak(t, EntityJerboa::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void bunfungus(TestContext t) {
        soak(t, EntityBunfungus::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void geladaMonkey(TestContext t) {
        soak(t, EntityGeladaMonkey::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void anteater(TestContext t) {
        soak(t, EntityAnteater::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void rhinoceros(TestContext t) {
        soak(t, EntityRhinoceros::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void manedWolf(TestContext t) {
        soak(t, EntityManedWolf::new, Place.LAND);
    }

    @GameTest(timeout = 700, description = SOAK)
    public static void rainFrog(TestContext t) {
        soak(t, EntityRainFrog::new, Place.LAND);
    }
}
