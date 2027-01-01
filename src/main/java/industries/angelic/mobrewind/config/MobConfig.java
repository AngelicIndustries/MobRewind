package industries.angelic.mobrewind.config;

import com.gtnewhorizon.gtnhlib.config.Config;

import industries.angelic.mobrewind.MobRewind;

@Config(modid = MobRewind.MODID, category = "mobs", configSubDirectory = MobRewind.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class MobConfig {

    @Config.DefaultBoolean(true)
    public static boolean voidWormSummonable = true;
    @Config.DefaultStringList({ "1" })
    public static String[] voidWormSpawnDimensions = { "1" };
    @Config.DefaultDouble(160)
    @Config.RangeDouble(min = 1, max = 1000000)
    public static double voidWormMaxHealth = 160;
    @Config.DefaultDouble(1)
    @Config.RangeDouble(min = 0, max = 100)
    public static double voidWormDamageModifier = 1;
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int voidWormSpawnWeight = 0;
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int voidWormSpawnRolls = 0;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableTarantulaHawkSpawning = true;
    @Config.DefaultInt(6)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int tarantulaHawkSpawnWeight = 6;
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int tarantulaHawkSpawnRolls = 1;
    @Config.DefaultBoolean(false)
    public static boolean fireproofTarantulaHawk = false;
    @Config.Comment("Use 0 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(38)
    @Config.RequiresMcRestart
    public static int debilitatingStingPotionId = 38;

    @Config.Comment("Use 0 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(39)
    @Config.RequiresMcRestart
    public static int fleetFootedPotionId = 39;

    @Config.Comment("Use 0 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(40)
    @Config.RequiresMcRestart
    public static int earthquakePotionId = 40;

    @Config.Comment("Use 0 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(41)
    @Config.RequiresMcRestart
    public static int exsanguinationPotionId = 41;

    @Config.Comment("Use 0 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(42)
    @Config.RequiresMcRestart
    public static int mosquitoRepellentPotionId = 42;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableTigerSpawning = true;
    @Config.DefaultInt(30)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int tigerSpawnWeight = 30;
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int tigerSpawnRolls = 0;
    @Config.Comment("Use 0 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(36)
    @Config.RequiresMcRestart
    public static int tigersBlessingPotionId = 36;
    @Config.Comment("Use 0 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(37)
    @Config.RequiresMcRestart
    public static int fearPotionId = 37;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableBaldEagleSpawning = true;
    @Config.DefaultInt(15)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int baldEagleSpawnWeight = 15;
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int baldEagleSpawnRolls = 0;
    @Config.DefaultBoolean(false)
    public static boolean falconryTeleportsBack = false;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableEnderiophageSpawning = true;
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int enderiophageSpawnWeight = 4;
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 0, max = 1000)
    public static int enderiophageSpawnRolls = 2;
    @Config.Comment("Use 0 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(35)
    @Config.RequiresMcRestart
    public static int enderFluPotionId = 35;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableLeafcutterAntSpawning = true;
    @Config.DefaultDouble(.005)
    @Config.RangeDouble(min = 0, max = 1)
    public static double leafcutterAntSpawnChance = .005;
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 1, max = 100)
    public static int leafcutterAntColonySize = 10;
    @Config.DefaultInt(25)
    @Config.RangeInt(min = 1, max = 100000)
    public static int leafcutterAntRepopulateFeedings = 25;
    @Config.DefaultDouble(.3)
    @Config.RangeDouble(min = 0, max = 1)
    public static double leafcutterAntFungusGrowChance = .3;
    @Config.DefaultDouble(.2)
    @Config.RangeDouble(min = 0, max = 1)
    public static double leafcutterAntBreakLeavesChance = .2;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCachalotWhaleSpawning = true;
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int cachalotWhaleSpawnWeight = 2;
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int cachalotWhaleSpawnRolls = 0;
    @Config.DefaultBoolean(true)
    public static boolean cachalotDestruction = true;
    @Config.DefaultDouble(3)
    @Config.RangeDouble(min = 0, max = 10)
    public static double cachalotVolume = 3;
    @Config.DefaultBoolean(true)
    public static boolean beachedCachalotWhales = true;
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 100)
    public static int beachedCachalotWhaleSpawnChance = 5;
    @Config.DefaultInt(24000)
    @Config.RangeInt(min = 0, max = 2147483647)
    public static int beachedCachalotWhaleSpawnDelay = 24000;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableKangarooSpawning = true;
    @Config.DefaultInt(25)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int kangarooSpawnWeight = 25;
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int kangarooSpawnRolls = 0;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableTasmanianDevilSpawning = true;
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int tasmanianDevilSpawnWeight = 10;

    @Config.Comment("Use 0 to 127, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(34)
    @Config.RequiresMcRestart
    public static int clingingPotionId = 34;
    @Config.DefaultBoolean(false)
    public static boolean clingingFlipEffect = false;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableDropbearSpawning = true;
    @Config.DefaultInt(19)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int dropbearSpawnWeight = 19;
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int dropbearSpawnRolls = 1;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enablePlatypusSpawning = true;
    @Config.DefaultInt(20)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int platypusSpawnWeight = 20;
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int platypusSpawnRolls = 0;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableEmuSpawning = true;
    @Config.DefaultInt(20)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int emuSpawnWeight = 20;
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int emuSpawnRolls = 0;
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean emuTargetSkeletons = true;
    @Config.DefaultDouble(.45)
    @Config.RangeDouble(min = 0, max = 1)
    public static double emuPantsDodgeChance = .45;

    @Config.Comment("Enable the four Straddleboard enchantments. Numeric IDs must match between legacy clients and servers.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean straddleboardEnchants = true;
    @Config.Comment("-1 allocates an unused enchantment slot once and saves it. Do not change IDs in an existing world.")
    @Config.DefaultInt(-1)
    @Config.RangeInt(min = -1, max = 255)
    @Config.RequiresMcRestart
    public static int straddleJumpEnchantmentId = -1;
    @Config.DefaultInt(-1)
    @Config.RangeInt(min = -1, max = 255)
    @Config.RequiresMcRestart
    public static int lavawaxEnchantmentId = -1;
    @Config.DefaultInt(-1)
    @Config.RangeInt(min = -1, max = 255)
    @Config.RequiresMcRestart
    public static int serpentfriendEnchantmentId = -1;
    @Config.DefaultInt(-1)
    @Config.RangeInt(min = -1, max = 255)
    @Config.RequiresMcRestart
    public static int boardReturnEnchantmentId = -1;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableStraddlerSpawning = true;
    @Config.DefaultInt(70)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int straddlerSpawnWeight = 70;
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int straddlerSpawnRolls = 0;
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableStradpoleSpawning = true;
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int stradpoleSpawnWeight = 10;
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 0, max = 1000)
    public static int stradpoleSpawnRolls = 3;
    @Config.DefaultBoolean(false)
    public static boolean debugStraddler = false;

    @Config.Comment("Warped Mosco's default biome list is empty; exact addon habitat providers can opt in.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableWarpedMoscoSpawning = true;
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int warpedMoscoSpawnWeight = 1;
    @Config.DefaultInt(1000)
    @Config.RangeInt(min = 0, max = Integer.MAX_VALUE)
    public static int warpedMoscoSpawnRolls = 1000;
    @Config.DefaultBoolean(false)
    public static boolean debugWarpedMosco = false;

    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableGusterSpawning = true;
    @Config.DefaultInt(35)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int gusterSpawnWeight = 35;
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int gusterSpawnRolls = 0;
    @Config.Comment("Require rain/thunder for natural Gusters; exact soul-sand-valley variants bypass this check.")
    @Config.DefaultBoolean(true)
    public static boolean gusterSpawnWeatherLimit = true;
    @Config.DefaultBoolean(false)
    public static boolean debugGuster = false;

    @Config.Comment("Enable Mantis Shrimp in exact hot-ocean or mangrove habitats with coral/mud support.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableMantisShrimpSpawning = true;
    @Config.DefaultInt(15)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int mantisShrimpSpawnWeight = 15;
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int mantisShrimpSpawnRolls = 0;
    @Config.Comment("Opt-in Mantis Shrimp movement, punch and job traces. Disable outside QA.")
    @Config.DefaultBoolean(false)
    public static boolean debugMantisShrimp = false;

    @Config.Comment("Enable Mungus spawning in mushroom biomes and Fungal Fen.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableMungusSpawning = true;
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int mungusSpawnWeight = 4;
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int mungusSpawnRolls = 1;
    @Config.Comment("Mungus burst: 0 disabled, 1 surface blocks, 2 blocks and chunk's 2D biome map. Honors mobGriefing and Forge protection.")
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 0, max = 2)
    public static int mungusBiomeTransformationType = 2;
    @Config.Comment("Enable accepted fully-warped Mungus bites to sicken Crimson Mosquitoes; transformation requires the Warped Mosco provider.")
    @Config.DefaultBoolean(true)
    public static boolean warpedMoscoTransformation = true;

    @Config.Comment("Enable Alligator Snapping Turtles in Overworld swamps, excluding exact mangrove habitats.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableSnappingTurtleSpawning = true;
    @Config.Comment("Alligator Snapping Turtle spawn weight; groups one to two.")
    @Config.DefaultInt(20)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int snappingTurtleSpawnWeight = 20;
    @Config.Comment("Extra 1-in-N Alligator Snapping Turtle spawn roll; 0/1 always pass.")
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int snappingTurtleSpawnRolls = 1;

    @Config.Comment("Enable Crows in Overworld plains, forests and taiga; plains exclude savanna.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCrowSpawning = true;
    @Config.Comment("Crow spawn weight, groups of three to five.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int crowSpawnWeight = 10;
    @Config.Comment("Extra 1-in-N Crow spawn roll; 0/1 always pass.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int crowSpawnRolls = 0;
    @Config.Comment("Allow wild adult Crows to peck crops; also respects mobGriefing and protection hooks.")
    @Config.DefaultBoolean(true)
    public static boolean crowsStealCrops = true;
    @Config.Comment("With Twilight Forest installed, Crows drop its raven feathers instead of feathers, in any dimension.")
    @Config.DefaultBoolean(true)
    public static boolean crowsDropRavenFeathers = true;
    @Config.Comment("With Twilight Forest installed, Wild Mobs' deer drop its venison instead of their own, in any dimension.")
    @Config.DefaultBoolean(true)
    public static boolean deerDropTwilightVenison = true;

    @Config.Comment("Enable Spectres in exact outer-End habitats; not the vanilla central End biome.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableSpectreSpawning = true;
    @Config.Comment("Spectre spawn weight, groups of one to two.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int spectreSpawnWeight = 10;
    @Config.Comment("Extra 1-in-N Spectre spawn roll; 0/1 always pass.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 1000)
    public static int spectreSpawnRolls = 5;

    @Config.Comment("Enable Snow Leopards in snowy Overworld biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableSnowLeopardSpawning = true;
    @Config.Comment("Snow Leopard spawn weight, groups of one to two.")
    @Config.DefaultInt(18)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int snowLeopardSpawnWeight = 18;
    @Config.Comment("Extra 1-in-N Snow Leopard spawn roll; 0/1 always pass.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int snowLeopardSpawnRolls = 0;

    @Config.Comment("Enable Soul Vultures in exact supplied Nether Fossils or configured Soul Valley habitats.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableSoulVultureSpawning = true;
    @Config.Comment("Restrict Soul Vulture natural spawning to exact Nether Fossil providers (none in vanilla 1.7).")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean soulVultureSpawnOnFossil = true;
    @Config.Comment("Soul Vulture spawn weight; no generic Nether replacement.")
    @Config.DefaultInt(30)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int soulVultureSpawnWeight = 30;
    @Config.Comment("Extra 1-in-N Soul Vulture natural spawn roll; 0/1 always pass.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int soulVultureSpawnRolls = 0;
    @Config.Comment("Unoccupied legacy numeric Soulsteal potion ID. Use 0 to 255, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(33)
    @Config.RequiresMcRestart
    public static int soulstealPotionId = 33;

    @Config.Comment("Chance for an exact Wandering Trader provider to spawn with an Elephant.")
    @Config.DefaultDouble(.6)
    @Config.RangeDouble(min = 0, max = 1)
    public static double elephantTraderSpawnChance = .6;
    @Config.Comment("Limit trader Elephants to biomes with base temperature at least 1.")
    @Config.DefaultBoolean(true)
    public static boolean limitElephantTraderBiomes = true;

    @Config.Comment("Enable Elephants in Overworld savannas.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableElephantSpawning = true;
    @Config.Comment("Elephant spawn weight, groups of three to five.")
    @Config.DefaultInt(30)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int elephantSpawnWeight = 30;
    @Config.Comment("Additional 1-in-N Elephant spawn roll; 0/1 always pass.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int elephantSpawnRolls = 0;
    @Config.Comment("Allow acacia leaves to drop Acacia Blossoms without shears or silk touch.")
    @Config.DefaultBoolean(true)
    public static boolean acaciaBlossomsDropFromLeaves = true;
    @Config.Comment("Acacia Blossom one-in-N chance before Fortune.")
    @Config.DefaultInt(130)
    @Config.RangeInt(min = 1, max = 100000)
    public static int acaciaBlossomDropChance = 130;

    @Config.Comment("Enable Shoebills in non-mangrove Overworld swamps.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableShoebillSpawning = true;
    @Config.Comment("Shoebill spawn weight, groups of one or two.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int shoebillSpawnWeight = 10;
    @Config.Comment("Additional 1-in-N Shoebill spawn roll; 0/1 always pass.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int shoebillSpawnRolls = 0;
    @Config.Comment("Trace Shoebill state and flight/fishing transitions in debug mode.")
    @Config.DefaultBoolean(false)
    public static boolean debugShoebill = false;

    @Config.Comment("Enable ambient Cockroaches in covered Overworld caves.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCockroachSpawning = true;
    @Config.Comment("Cockroach ambient spawn weight, groups of five.")
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int cockroachSpawnWeight = 4;
    @Config.Comment("Additional 1-in-N natural Cockroach spawn roll; 0/1 always pass.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int cockroachSpawnRolls = 0;
    @Config.Comment("Unoccupied legacy numeric Bug Pheromones potion ID. Use 0 to 255, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(32)
    @Config.RequiresMcRestart
    public static int bugPheromonesPotionId = 32;
    @Config.Comment("Log named CockroachTrace fixtures for behavior comparisons.")
    @Config.DefaultBoolean(false)
    public static boolean debugCockroach = false;

    @Config.Comment("Enable Seals in beaches and cold Overworld oceans.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableSealSpawning = true;
    @Config.Comment("Seal natural spawn weight.")
    @Config.DefaultInt(20)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int sealSpawnWeight = 20;
    @Config.Comment("Seal minimum natural group size.")
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 1, max = 32)
    @Config.RequiresMcRestart
    public static int sealSpawnMinGroup = 3;
    @Config.Comment("Seal maximum natural group size.")
    @Config.DefaultInt(8)
    @Config.RangeInt(min = 1, max = 32)
    @Config.RequiresMcRestart
    public static int sealSpawnMaxGroup = 8;
    @Config.Comment("Additional seal natural spawn roll; 0 matches upstream, where this config is unused.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0)
    public static int sealSpawnRolls = 0;

    @Config.Comment("Enable Blobfish in deep oceans and exact addon habitats.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableBlobfishSpawning = true;
    @Config.Comment("Blobfish natural spawn weight.")
    @Config.DefaultInt(30)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int blobfishSpawnWeight = 30;
    @Config.Comment("Blobfish minimum natural group size.")
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 1, max = 32)
    @Config.RequiresMcRestart
    public static int blobfishSpawnMinGroup = 2;
    @Config.Comment("Blobfish maximum natural group size, at least the minimum.")
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 1, max = 32)
    @Config.RequiresMcRestart
    public static int blobfishSpawnMaxGroup = 2;
    @Config.Comment("Extra 1-in-N natural spawn roll; 0/1 always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int blobfishSpawnRolls = 0;
    @Config.Comment("Minimum water depth for Blobfish, including the occupied water block.")
    @Config.DefaultInt(29)
    @Config.RangeInt(min = 2, max = 4096)
    public static int blobfishMinimumDepth = 29;
    @Config.Comment("Drinking Fish Oil grants Oiled for 1200 ticks, lifting wet entities.")
    @Config.DefaultBoolean(true)
    public static boolean fishOilMeme = true;
    @Config.Comment("Unoccupied legacy numeric Oiled potion ID; must differ from other configured effects. Use 0 to 255, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(26)
    @Config.RequiresMcRestart
    public static int oiledPotionId = 26;

    @Config.Comment("Enable Raccoons in Overworld forests, taigas and non-savanna plains.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableRaccoonSpawning = true;
    @Config.Comment("Raccoon spawn weight, groups2-4.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int raccoonSpawnWeight = 10;
    @Config.Comment("Extra1-in-N natural spawn roll;0/1 always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int raccoonSpawnRolls = 0;
    @Config.Comment("Allow wild Raccoons to take food from inventories, respecting mobGriefing and protection events.")
    @Config.DefaultBoolean(true)
    public static boolean raccoonsStealFromChests = true;
    @Config.Comment("Allow Raccoons to steal one item from an available villager trade, subject to protection events.")
    @Config.DefaultBoolean(true)
    public static boolean raccoonsStealFromVillagers = true;
    @Config.Comment("Allow wild Raccoons to raid exact addon-provided turtle eggs, respecting mobGriefing/protection.")
    @Config.DefaultBoolean(true)
    public static boolean raccoonsRaidTurtleEggs = true;

    @Config.Comment("Enable Mimicube natural spawning when an exact End City or outer-End provider is installed.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableMimicubeSpawning = true;
    @Config.Comment("Mimicube spawn weight, groups 1-3.")
    @Config.DefaultInt(40)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int mimicubeSpawnWeight = 40;
    @Config.Comment("Extra 1-in-N roll, 0/1 always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int mimicubeSpawnRolls = 0;
    @Config.Comment("Restrict Mimicubes to exact End City structure spawn tables. No generic-End fallback.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean mimicubeSpawnInEndCity = true;
    @Config.Comment("Allow eight Mimicream to copy a damageable tool, retaining the original.")
    @Config.DefaultBoolean(true)
    public static boolean mimicreamRepair = true;
    @Config.Comment("Exact registry names that Mimicream must not copy.")
    @Config.DefaultStringList({ "mobrewind:blood_sprayer", "mobrewind:hemolymph_blaster", "alexsmobs:blood_sprayer",
        "alexsmobs:hemolymph_blaster" })
    public static String[] mimicreamBlacklist = { "mobrewind:blood_sprayer", "mobrewind:hemolymph_blaster",
        "alexsmobs:blood_sprayer", "alexsmobs:hemolymph_blaster" };

    @Config.Comment("Enable Moose in snowy taiga/wasteland and exact addon source habitats.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableMooseSpawning = true;
    @Config.Comment("Moose spawn weight, groups 3-4.")
    @Config.DefaultInt(9)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int mooseSpawnWeight = 9;
    @Config.Comment("Extra 1-in-N spawn roll; 0/1 always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int mooseSpawnRolls = 0;
    @Config.Comment("Allow untamed wolves to hunt Moose, as in Alex's Mobs.")
    @Config.DefaultBoolean(true)
    public static boolean wolvesAttackMoose = true;

    @Config.Comment("Enable Warped Toads in exact warped forest/addon source habitats. No generic Nether substitution.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableWarpedToadSpawning = true;
    @Config.Comment("Warped Toad spawn weight, groups5.")
    @Config.DefaultInt(30)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int warpedToadSpawnWeight = 30;
    @Config.Comment("Extra1-in-N spawn roll;0/1 alwayspasses.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int warpedToadSpawnRolls = 0;

    @Config.Comment("Enable Cave Centipedes in non-ocean Overworld caves.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCaveCentipedeSpawning = true;
    @Config.Comment("Cave Centipede spawn weight, solitary groups.")
    @Config.DefaultInt(8)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int caveCentipedeSpawnWeight = 8;
    @Config.Comment("Extra 1-in-N spawn roll; 0/1 always passes.")
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int caveCentipedeSpawnRolls = 1;
    @Config.Comment("Minimum Cave Centipede spawn depth below the column surface, in blocks.")
    @Config.DefaultInt(48)
    @Config.RangeInt(min = 1, max = 4096)
    public static int caveCentipedeMinimumDepth = 48;
    @Config.Comment("Legacy numeric Potion ID for Poison Resistance. Must be unused and distinct from other Mob Rewind effects. Use 1 to 255, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(28)
    @Config.RequiresMcRestart
    public static int poisonResistancePotionId = 28;

    @Config.Comment("Enable Capuchin Monkeys in jungles except bamboo jungles, plus mangroves.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCapuchinMonkeySpawning = true;
    @Config.Comment("Capuchin Monkey spawn weight; groups 9-16.")
    @Config.DefaultInt(28)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int capuchinMonkeySpawnWeight = 28;
    @Config.Comment("Extra 1-in-N spawn roll; 0 or 1 always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int capuchinMonkeySpawnRolls = 0;
    @Config.Comment("Add one Ancient Dart to newly generated jungle temple chests and dispensers.")
    @Config.DefaultBoolean(true)
    public static boolean addAncientDartsToTempleLoot = true;

    @Config.Comment("Enable Komodo Dragons in sparse jungle biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableKomodoDragonSpawning = true;
    @Config.Comment("Komodo Dragon spawn weight; groups 1-2.")
    @Config.DefaultInt(16)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int komodoDragonSpawnWeight = 16;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int komodoDragonSpawnRolls = 1;

    @Config.Comment("Enable Lobsters in beach and stony shore biomes; legacy aquatic category.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableLobsterSpawning = true;
    @Config.Comment("Lobster natural spawn weight; groups 3-5.")
    @Config.DefaultInt(7)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int lobsterSpawnWeight = 7;
    @Config.Comment("Extra 1-in-N spawn roll; zero disables the roll.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int lobsterSpawnRolls = 0;

    @Config.Comment("Enable Banana Slugs in mega taiga biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableBananaSlugSpawning = true;
    @Config.Comment("Banana Slug natural spawn weight; groups 1-2.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int bananaSlugSpawnWeight = 10;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int bananaSlugSpawnRolls = 1;

    @Config.Comment("Enable Maned Wolves in savanna biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableManedWolfSpawning = true;
    @Config.Comment("Maned Wolf natural spawn weight; alone.")
    @Config.DefaultInt(8)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int manedWolfSpawnWeight = 8;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int manedWolfSpawnRolls = 0;

    @Config.Comment("Enable Rain Frogs on desert sand while it rains.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableRainFrogSpawning = true;
    @Config.Comment("Rain Frog natural spawn weight; groups 1-3.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int rainFrogSpawnWeight = 10;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int rainFrogSpawnRolls = 0;

    @Config.Comment("Enable Hammerhead Sharks in hot ocean biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableHammerheadSharkSpawning = true;
    @Config.Comment("Hammerhead Shark natural spawn weight; groups 2-3.")
    @Config.DefaultInt(8)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int hammerheadSharkSpawnWeight = 8;
    @Config.Comment("Extra 1-in-N natural spawn roll; 0 or 1 always passes.")
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int hammerheadSharkSpawnRolls = 1;

    @Config.Comment("Enable Endergrade spawning in addon End biomes; the main End biome is excluded like upstream.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableEndergradeSpawning = true;
    @Config.Comment("Endergrade natural spawn weight, group 2-6.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int endergradeSpawnWeight = 10;
    @Config.Comment("Extra Endergrade natural spawn roll; zero disables the roll.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int endergradeSpawnRolls = 0;

    @Config.Comment("Allow built-in Rattlesnake spawning in desert and badlands biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableRattlesnakeSpawning = true;

    @Config.Comment("Rattlesnake natural spawn weight. Zero disables the built-in entries; groups contain 1-2 snakes.")
    @Config.DefaultInt(12)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int rattlesnakeSpawnWeight = 12;

    @Config.Comment("Extra 1-in-N natural Rattlesnake spawn roll. Zero disables the extra roll, matching upstream.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int rattlesnakeSpawnRolls = 0;

    @Config.Comment("Enable Rhinoceroses in savanna biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableRhinocerosSpawning = true;
    @Config.Comment("Rhinoceros natural spawn weight; groups 3-5.")
    @Config.DefaultInt(24)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int rhinocerosSpawnWeight = 24;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int rhinocerosSpawnRolls = 0;

    @Config.Comment("Enable Anteaters in jungle biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableAnteaterSpawning = true;
    @Config.Comment("Anteater natural spawn weight; groups 1-3.")
    @Config.DefaultInt(7)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int anteaterSpawnWeight = 7;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int anteaterSpawnRolls = 0;

    @Config.Comment("Enable Gelada Monkeys in extreme hills, the nearest to the highland meadows they live in.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableGeladaMonkeySpawning = true;
    @Config.Comment("Gelada Monkey natural spawn weight; groups 9-16.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int geladaMonkeySpawnWeight = 5;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int geladaMonkeySpawnRolls = 0;

    @Config.Comment("Enable Bunfunguses in mushroom island biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableBunfungusSpawning = true;
    @Config.Comment("Bunfungus natural spawn weight; groups 1-1.")
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int bunfungusSpawnWeight = 3;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int bunfungusSpawnRolls = 0;

    @Config.Comment("Enable Jerboas in deserts at night.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableJerboaSpawning = true;
    @Config.Comment("Jerboa natural spawn weight; groups 1-3.")
    @Config.DefaultInt(12)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int jerboaSpawnWeight = 12;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 0, max = 1000)
    public static int jerboaSpawnRolls = 2;

    @Config.Comment("Enable Tusklins in snowy plains.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableTusklinSpawning = true;
    @Config.Comment("Tusklin natural spawn weight; groups 3-5.")
    @Config.DefaultInt(18)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int tusklinSpawnWeight = 18;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int tusklinSpawnRolls = 0;

    @Config.Comment("Enable Bison in plains.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableBisonSpawning = true;
    @Config.Comment("Bison natural spawn weight; groups 6-10.")
    @Config.DefaultInt(9)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int bisonSpawnWeight = 9;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int bisonSpawnRolls = 0;

    @Config.Comment("Enable Rocky Rollers in caves.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableRockyRollerSpawning = true;
    @Config.Comment("Rocky Roller natural spawn weight; groups 1-1.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int rockyRollerSpawnWeight = 10;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int rockyRollerSpawnRolls = 0;

    @Config.Comment("Enable Sugar Gliders in birch forests.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableSugarGliderSpawning = true;
    @Config.Comment("Sugar Glider natural spawn weight; groups 2-4.")
    @Config.DefaultInt(15)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int sugarGliderSpawnWeight = 15;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int sugarGliderSpawnRolls = 0;

    @Config.Comment("Enable Skunks in temperate forests.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableSkunkSpawning = true;
    @Config.Comment("Skunk natural spawn weight; groups 1-2.")
    @Config.DefaultInt(7)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int skunkSpawnWeight = 7;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int skunkSpawnRolls = 0;

    @Config.Comment("Enable Caimans in warm swamps.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCaimanSpawning = true;
    @Config.Comment("Caiman natural spawn weight; groups 2-4.")
    @Config.DefaultInt(29)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int caimanSpawnWeight = 29;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int caimanSpawnRolls = 0;

    @Config.Comment("Enable Froststalkers in icy plains and mountains.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableFroststalkerSpawning = true;
    @Config.Comment("Froststalker natural spawn weight; groups 5-7.")
    @Config.DefaultInt(20)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int froststalkerSpawnWeight = 20;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int froststalkerSpawnRolls = 0;

    @Config.Comment("Enable Anacondas in swamps.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableAnacondaSpawning = true;
    @Config.Comment("Anaconda natural spawn weight; groups 1-1.")
    @Config.DefaultInt(12)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int anacondaSpawnWeight = 12;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int anacondaSpawnRolls = 0;

    @Config.Comment("Enable Underminers in mineshafts.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableUnderminerSpawning = true;
    @Config.Comment("Underminer natural spawn weight; groups 1-1.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int underminerSpawnWeight = 10;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int underminerSpawnRolls = 1;

    @Config.Comment("Enable Blue Jays in forests and taigas.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableBlueJaySpawning = true;
    @Config.Comment("Blue Jay natural spawn weight; groups 2-4.")
    @Config.DefaultInt(16)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int blueJaySpawnWeight = 16;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int blueJaySpawnRolls = 0;

    @Config.Comment("Enable Seagulls on beaches.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableSeagullSpawning = true;
    @Config.Comment("Seagull natural spawn weight; groups 3-6.")
    @Config.DefaultInt(21)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int seagullSpawnWeight = 21;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int seagullSpawnRolls = 0;

    @Config.Comment("Enable Toucans in jungles.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableToucanSpawning = true;
    @Config.Comment("Toucan natural spawn weight; groups 5-5.")
    @Config.DefaultInt(23)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int toucanSpawnWeight = 23;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int toucanSpawnRolls = 0;

    @Config.Comment("Enable Potoos in dark forests.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enablePotooSpawning = true;
    @Config.Comment("Potoo natural spawn weight; groups 1-1.")
    @Config.DefaultInt(15)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int potooSpawnWeight = 15;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int potooSpawnRolls = 0;

    @Config.Comment("Enable Comb Jellies in cold and deep oceans.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCombJellySpawning = true;
    @Config.Comment("Comb Jelly natural spawn weight; groups 2-3.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int combJellySpawnWeight = 5;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int combJellySpawnRolls = 1;

    @Config.Comment("Enable Skelewags deep in the oceans.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableSkelewagSpawning = true;
    @Config.Comment("Skelewag natural spawn weight; groups 2-3.")
    @Config.DefaultInt(15)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int skelewagSpawnWeight = 15;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int skelewagSpawnRolls = 0;

    @Config.Comment("Enable Frilled Sharks in deep oceans.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableFrilledSharkSpawning = true;
    @Config.Comment("Frilled Shark natural spawn weight; groups 1-1.")
    @Config.DefaultInt(11)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int frilledSharkSpawnWeight = 11;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int frilledSharkSpawnRolls = 0;

    @Config.Comment("Enable Flying Fish in oceans that are not cold.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableFlyingFishSpawning = true;
    @Config.Comment("Flying Fish natural spawn weight; groups 3-6.")
    @Config.DefaultInt(8)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int flyingFishSpawnWeight = 8;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int flyingFishSpawnRolls = 0;

    @Config.Comment("Enable Triops in desert pools.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableTriopsSpawning = true;
    @Config.Comment("Triops natural spawn weight; groups 2-6.")
    @Config.DefaultInt(8)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int triopsSpawnWeight = 8;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int triopsSpawnRolls = 0;

    @Config.Comment("Enable Mudskippers on muddy swamp shores.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableMudskipperSpawning = true;
    @Config.Comment("Mudskipper natural spawn weight; groups 2-4.")
    @Config.DefaultInt(28)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int mudskipperSpawnWeight = 28;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int mudskipperSpawnRolls = 0;

    @Config.Comment("Enable Catfish in swamps and rivers.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCatfishSpawning = true;
    @Config.Comment("Catfish natural spawn weight; groups 1-3.")
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int catfishSpawnWeight = 4;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(2)
    @Config.RangeInt(min = 0, max = 1000)
    public static int catfishSpawnRolls = 2;

    @Config.Comment("Enable Devils Hole Pupfish in cave water.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableDevilsHolePupfishSpawning = true;
    @Config.Comment("Devils Hole Pupfish natural spawn weight; groups 5-12.")
    @Config.DefaultInt(23)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int devilsHolePupfishSpawnWeight = 23;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int devilsHolePupfishSpawnRolls = 0;

    @Config.Comment("Enable Giant Squids in deep oceans.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableGiantSquidSpawning = true;
    @Config.Comment("Giant Squid natural spawn weight; groups 1-2.")
    @Config.DefaultInt(3)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int giantSquidSpawnWeight = 3;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int giantSquidSpawnRolls = 0;

    @Config.Comment("Enable Mimic Octopuses on shallow ocean floors.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableMimicOctopusSpawning = true;
    @Config.Comment("Mimic Octopus natural spawn weight; groups 1-2.")
    @Config.DefaultInt(9)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int mimicOctopusSpawnWeight = 9;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int mimicOctopusSpawnRolls = 0;

    @Config.Comment("Enable Terrapins in rivers that are not cold.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableTerrapinSpawning = true;
    @Config.Comment("Terrapin natural spawn weight; groups 1-2.")
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int terrapinSpawnWeight = 4;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int terrapinSpawnRolls = 0;

    @Config.Comment("Enable Cosmic Cod schools in the End.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCosmicCodSpawning = true;
    @Config.Comment("Cosmic Cod natural spawn weight; schools of up to seven.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int cosmicCodSpawnWeight = 5;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int cosmicCodSpawnRolls = 0;

    @Config.Comment("Enable Flutters on moss blocks under the surface; 1.7.10 has no lush caves.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableFlutterSpawning = true;
    @Config.Comment("Flutter natural spawn weight; groups 2-4.")
    @Config.DefaultInt(13)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int flutterSpawnWeight = 13;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int flutterSpawnRolls = 0;
    @Config.Comment("Allow Flutter to spawn on mossy cobblestone and mossy stone bricks in dark caves as well as moss blocks.")
    @Config.DefaultBoolean(true)
    public static boolean flutterMossyStone = true;

    @Config.Comment("Enable Cosmaws in the End.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCosmawSpawning = true;
    @Config.Comment("Cosmaw natural spawn weight; groups 1-2.")
    @Config.DefaultInt(9)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int cosmawSpawnWeight = 9;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int cosmawSpawnRolls = 0;

    @Config.Comment("How many blocks apart rainbow glass runs through its colours; higher spreads the rainbow wider.")
    @Config.DefaultDouble(16)
    @Config.RangeDouble(min = 1, max = 10000)
    public static double rainbowGlassFidelity = 16;

    @Config.Comment("Let glass bottles be filled from lava sources into lava bottles, at the cost of a few seconds on fire.")
    @Config.DefaultBoolean(true)
    public static boolean lavaBottleEnabled = true;

    @Config.Comment("Enable Laviathans in Nether lava lakes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableLaviathanSpawning = true;
    @Config.Comment("Laviathan natural spawn weight; alone.")
    @Config.DefaultInt(15)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int laviathanSpawnWeight = 15;
    @Config.Comment("Extra 1-in-N spawn roll; 0/1 always passes.")
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int laviathanSpawnRolls = 1;

    @Config.Comment("Enable Farseers near the edge of the world.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableFarseerSpawning = true;
    @Config.Comment("Farseer natural spawn weight; alone.")
    @Config.DefaultInt(30)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int farseerSpawnWeight = 30;
    @Config.Comment("Extra 1-in-N spawn roll; 0/1 always passes.")
    @Config.DefaultInt(0)
    @Config.RangeInt(min = 0, max = 1000)
    public static int farseerSpawnRolls = 0;
    @Config.Comment("Let Farseers spawn only near the edge of the world, 29999984 blocks out on x or z, where modern's world border lies.")
    @Config.DefaultBoolean(true)
    public static boolean restrictFarseerSpawns = true;
    @Config.Comment("How near the edge of the world, in blocks, Farseers spawn.")
    @Config.DefaultInt(100)
    @Config.RangeInt(min = 0, max = 30000000)
    public static int farseerBorderSpawnDistance = 100;

    @Config.Comment("Enable Murmurs deep in overworld caves but oceans and mushroom islands.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableMurmurSpawning = true;
    @Config.Comment("Murmur natural spawn weight; alone.")
    @Config.DefaultInt(5)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int murmurSpawnWeight = 5;
    @Config.Comment("Extra 1-in-N spawn roll; 0/1 always passes.")
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int murmurSpawnRolls = 1;
    @Config.Comment("Minimum Murmur spawn depth below the column surface, in blocks.")
    @Config.DefaultInt(51)
    @Config.RangeInt(min = 1, max = 4096)
    public static int murmurMinimumDepth = 51;

    @Config.Comment("Enable Skreechers deep in dark stone caves; 1.7.10 has no deep dark.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableSkreecherSpawning = true;
    @Config.Comment("Skreecher natural spawn weight; alone.")
    @Config.DefaultInt(10)
    @Config.RangeInt(min = 0, max = 1000)
    @Config.RequiresMcRestart
    public static int skreecherSpawnWeight = 10;
    @Config.Comment("Extra 1-in-N spawn roll; zero or one always passes.")
    @Config.DefaultInt(1)
    @Config.RangeInt(min = 0, max = 1000)
    public static int skreecherSpawnRolls = 1;
    @Config.Comment("Let a clapping Skreecher set the monsters around it on its quarry, as Alex's Mobs' angers wardens.")
    @Config.DefaultBoolean(true)
    public static boolean skreecherAlarm = true;
    @Config.Comment("Keep Devils Hole Pupfish to one cave pool in the world, as in real life, hollowed out when its chunk generates.")
    @Config.DefaultBoolean(true)
    public static boolean restrictPupfishSpawns = true;
    @Config.Comment("How far from the origin, in blocks, the pupfish chunk may be.")
    @Config.DefaultInt(2000)
    @Config.RangeInt(min = 16, max = 1000000000)
    public static int pupfishChunkSpawnDistance = 2000;
    @Config.Comment("Blocks Devils Hole Pupfish nibble, as block[@meta].")
    @Config.DefaultStringList({ "minecraft:mossy_cobblestone", "minecraft:stonebrick@1", "etfuturum:moss_block",
        "etfuturum:moss_carpet" })
    public static String[] pupfishEatables = { "minecraft:mossy_cobblestone", "minecraft:stonebrick@1",
        "etfuturum:moss_block", "etfuturum:moss_carpet" };
    @Config.Comment("Blocks that fascinate Catfish, placed or held; 1.7.10 has no sea lanterns without Et Futurum.")
    @Config.DefaultStringList({ "minecraft:glowstone", "etfuturum:sea_lantern" })
    public static String[] catfishFascinations = { "minecraft:glowstone", "etfuturum:sea_lantern" };
    @Config.Comment("Blocks that make Catfish spit up what they swallowed, touched or used on them, as Alex's Mobs' sea pickles do.")
    @Config.DefaultStringList({ "minecraft:sponge", "etfuturum:sponge" })
    public static String[] catfishSpitBlocks = { "minecraft:sponge", "etfuturum:sponge" };
    @Config.Comment("Registry names of mobs a large Catfish never swallows, such as Chicken.")
    @Config.DefaultStringList({})
    public static String[] catfishIgnoreEating = {};
    @Config.Comment("Fruits Toucans eat and the saplings they plant for them, as item[@meta]|block[@meta]; an item without a meta matches any.")
    @Config.DefaultStringList({ "minecraft:apple|minecraft:sapling@0", "minecraft:golden_apple|minecraft:sapling@0",
        "mobrewind:banana|minecraft:sapling@3" })
    public static String[] toucanFruitMatches = { "minecraft:apple|minecraft:sapling@0",
        "minecraft:golden_apple|minecraft:sapling@0", "mobrewind:banana|minecraft:sapling@3" };
    @Config.Comment("Let Seagulls swoop on players in survival and steal food from their hotbar.")
    @Config.DefaultBoolean(true)
    public static boolean seagullStealing = true;
    @Config.Comment("Registry names of foods Seagulls never steal, such as minecraft:golden_apple.")
    @Config.DefaultStringList({})
    public static String[] seagullStealingBlacklist = {};
    @Config.Comment("How near a player in survival comes before an underminer fades from sight.")
    @Config.DefaultDouble(8)
    @Config.RangeDouble(min = 0, max = 64)
    public static double underminerDisappearDistance = 8;
    @Config.Comment("Mungal spores given to an Et Futurum rabbit may turn it into a Bunfungus.")
    @Config.DefaultBoolean(true)
    public static boolean bunfungusTransformation = true;

    @Config.Comment("Allow Mob Rewind to add Grizzly Bears to its built-in natural spawn biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableGrizzlyBearSpawning = true;

    @Config.Comment("Allow Mob Rewind to add Roadrunners to its built-in natural spawn biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableRoadrunnerSpawning = true;

    @Config.Comment("Allow Mob Rewind to add Gazelles to its built-in savanna spawns.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableGazelleSpawning = true;

    @Config.Comment("Allow Mob Rewind to add Crocodiles to its built-in swamp and warm-river spawns.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCrocodileSpawning = true;

    @Config.Comment("Allow Mob Rewind to add Flies to built-in ambient spawns throughout the Overworld.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableFlySpawning = true;

    @Config.Comment("Allow Mob Rewind to add Hummingbirds to built-in flower-forest, sunflower-plains, and jungle spawns.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableHummingbirdSpawning = true;

    @Config.Comment("Allow Mob Rewind to add Orcas to built-in cold-ocean water spawns.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableOrcaSpawning = true;

    @Config.Comment("Numeric potion ID used by Orca's Might. Change this if another legacy mod occupies the ID. Use 0 to 31, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(31)
    @Config.RequiresMcRestart
    public static int orcasMightPotionId = 31;

    @Config.Comment("Numeric potion ID used by Sunbird's Blessing. Change this if another legacy mod occupies the ID. Use 0 to 31, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(29)
    @Config.RequiresMcRestart
    public static int sunbirdBlessingPotionId = 29;

    @Config.Comment("Numeric potion ID used by Sunbird's Curse. Change this if another legacy mod occupies the ID. Use 0 to 31, or higher with the EndlessIDs potion module.")
    @Config.DefaultInt(30)
    @Config.RequiresMcRestart
    public static int sunbirdCursePotionId = 30;

    @Config.Comment("Allow Mob Rewind to add Sunbirds to built-in mountain spawns.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableSunbirdSpawning = true;

    @Config.Comment("Allow Mob Rewind to add Gorillas to built-in jungle spawns.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableGorillaSpawning = true;

    @Config.Comment("Allow Mob Rewind to add Crimson Mosquitoes to backported Crimson Forest biomes.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableCrimsonMosquitoSpawning = true;

    @Config.Comment("Allow jungle leaves to occasionally drop Bananas when broken without Silk Touch or shears.")
    @Config.DefaultBoolean(true)
    public static boolean bananasDropFromLeaves = true;

    @Config.Comment("Base 1-in-N chance for jungle leaves to drop a Banana. Each Fortune level removes 10% of N.")
    @Config.DefaultInt(200)
    @Config.RangeInt(min = 0, max = Integer.MAX_VALUE)
    public static int bananaDropChance = 200;

    @Config.Comment("Allow Mob Rewind to add Bone Serpents to its built-in Nether lava spawns.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableBoneSerpentSpawning = true;

    @Config.Comment("Prevent Bone Serpents from proactively hunting players and villagers. They still retaliate when attacked.")
    @Config.DefaultBoolean(false)
    public static boolean neutralBoneSerpents = false;

    @Config.Comment("Horizontal knockback strength used by Bone Serpent bites. Vanilla hostile-mob knockback is 0.4.")
    @Config.DefaultDouble(1.2D)
    @Config.RangeDouble(min = 0, max = 4)
    public static double boneSerpentAttackKnockback = 1.2D;

    @Config.Comment("Allow vanilla Spiders to target Flies, matching Alex's Mobs' default ecosystem behavior.")
    @Config.DefaultBoolean(true)
    public static boolean spidersAttackFlies = true;

    @Config.Comment("Allow Bone Serpents to occasionally hold a bitten player and carry them back into liquid.")
    @Config.DefaultBoolean(true)
    public static boolean enableBoneSerpentDragging = true;

    @Config.Comment("Chance that a successful Bone Serpent bite grabs an eligible player instead of knocking them away.")
    @Config.DefaultDouble(0.25D)
    @Config.RangeDouble(min = 0, max = 1)
    public static double boneSerpentDragChance = 0.25D;

    @Config.Comment("Chance for each left-click struggle attempt to escape a Bone Serpent's jaws.")
    @Config.DefaultDouble(0.2D)
    @Config.RangeDouble(min = 0, max = 1)
    public static double boneSerpentStruggleEscapeChance = 0.2D;

    @Config.Comment("Maximum number of ticks a Bone Serpent may hold a player.")
    @Config.DefaultInt(100)
    @Config.RangeInt(min = 20, max = 1200)
    public static int boneSerpentMaximumDragTicks = 100;

    @Config.Comment("Allow Grizzly Bears to drop the rare Bear Dust item on death.")
    @Config.DefaultBoolean(true)
    public static boolean enableBearDustDrops = true;

    @Config.Comment("Allow Roadrunner Boots to prevent Soul Sand's movement slowdown.")
    @Config.DefaultBoolean(true)
    public static boolean roadrunnerBootsIgnoreSoulSandSlowdown = true;

    private MobConfig() {}
}
