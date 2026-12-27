package industries.angelic.mobrewind.gametest;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import industries.angelic.behavioral.gametest.GameTests;

/**
 * Registers Mob Rewind's game tests with Behavioral's runner. It lives in the gametest source set, on the classpath
 * only for {@code ./gradlew runServer -PgameTests}, so it never ships.
 */
@Mod(
    modid = "mobrewindgametests",
    name = "Mob Rewind game tests",
    version = "1",
    dependencies = "required-after:mobrewind;required-after:behavioral",
    acceptableRemoteVersions = "*")
public class MobRewindGameTestsMod {

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        GameTests.register(MobRewindSerpentGameTests.class);
        GameTests.register(MobRewindGusterGameTests.class);
        GameTests.register(MobRewindAttachmentGameTests.class);
        GameTests.register(MobRewindCombatGameTests.class);
        GameTests.register(MobRewindShoebillGameTests.class);
        GameTests.register(MobRewindStraddlerGameTests.class);
        GameTests.register(MobRewindDropBearGameTests.class);
        GameTests.register(MobRewindRaccoonGameTests.class);
        GameTests.register(MobRewindTigerGameTests.class);
        GameTests.register(MobRewindTarantulaHawkGameTests.class);
        GameTests.register(MobRewindLeafcutterAntGameTests.class);
        GameTests.register(MobRewindBaldEagleGameTests.class);
        GameTests.register(MobRewindOrcaGameTests.class);
        GameTests.register(MobRewindCachalotGameTests.class);
        GameTests.register(MobRewindMantisShrimpGameTests.class);
        GameTests.register(MobRewindCaveCentipedeGameTests.class);
        GameTests.register(MobRewindVoidWormGameTests.class);
        GameTests.register(MobRewindBoatGameTests.class);
        GameTests.register(MobRewindBananaSlugGameTests.class);
        GameTests.register(MobRewindLaviathanGameTests.class);
        GameTests.register(MobRewindAlexsItemsGameTests.class);
        GameTests.register(MobRewindFarseerGameTests.class);
        GameTests.register(MobRewindMurmurGameTests.class);
        GameTests.register(MobRewindSkreecherGameTests.class);
        GameTests.register(MobRewindCosmawGameTests.class);
        GameTests.register(MobRewindFlutterGameTests.class);
        GameTests.register(MobRewindCosmicCodGameTests.class);
        GameTests.register(MobRewindTerrapinGameTests.class);
        GameTests.register(MobRewindMimicOctopusGameTests.class);
        GameTests.register(MobRewindGiantSquidGameTests.class);
        GameTests.register(MobRewindDevilsHolePupfishGameTests.class);
        GameTests.register(MobRewindCatfishGameTests.class);
        GameTests.register(MobRewindMudskipperGameTests.class);
        GameTests.register(MobRewindTriopsGameTests.class);
        GameTests.register(MobRewindFlyingFishGameTests.class);
        GameTests.register(MobRewindFrilledSharkGameTests.class);
        GameTests.register(MobRewindSkelewagGameTests.class);
        GameTests.register(MobRewindSeaBearGameTests.class);
        GameTests.register(MobRewindCombJellyGameTests.class);
        GameTests.register(MobRewindPotooGameTests.class);
        GameTests.register(MobRewindToucanGameTests.class);
        GameTests.register(MobRewindSeagullGameTests.class);
        GameTests.register(MobRewindBlueJayGameTests.class);
        GameTests.register(MobRewindUnderminerGameTests.class);
        GameTests.register(MobRewindAnacondaGameTests.class);
        GameTests.register(MobRewindFroststalkerGameTests.class);
        GameTests.register(MobRewindCaimanGameTests.class);
        GameTests.register(MobRewindSkunkGameTests.class);
        GameTests.register(MobRewindSugarGliderGameTests.class);
        GameTests.register(MobRewindRockyRollerGameTests.class);
        GameTests.register(MobRewindBisonGameTests.class);
        GameTests.register(MobRewindNameTagGameTests.class);
        GameTests.register(MobRewindTusklinGameTests.class);
        GameTests.register(MobRewindJerboaGameTests.class);
        GameTests.register(MobRewindBunfungusGameTests.class);
        GameTests.register(MobRewindGeladaMonkeyGameTests.class);
        GameTests.register(MobRewindAnteaterGameTests.class);
        GameTests.register(MobRewindRhinocerosGameTests.class);
        GameTests.register(MobRewindManedWolfGameTests.class);
        GameTests.register(MobRewindRainFrogGameTests.class);
        GameTests.register(MobRewindGaitGameTests.class);
        GameTests.register(MobRewindLobsterGameTests.class);
        GameTests.register(MobRewindKomodoGameTests.class);
        GameTests.register(MobRewindWarpedToadGameTests.class);
        GameTests.register(MobRewindGrizzlyGameTests.class);
        GameTests.register(MobRewindGorillaGameTests.class);
        GameTests.register(MobRewindElephantGameTests.class);
        GameTests.register(MobRewindCrocodileGameTests.class);
        GameTests.register(MobRewindCrowGameTests.class);
        GameTests.register(MobRewindFlightGameTests.class);
        GameTests.register(MobRewindCapuchinGameTests.class);
        GameTests.register(MobRewindReloadGameTests.class);
        GameTests.register(MobRewindSpawnGameTests.class);
        GameTests.register(MobRewindSpawnTerrainGameTests.class);
        GameTests.register(MobRewindSealGameTests.class);
        GameTests.register(MobRewindSoakGameTests.class);
    }
}
