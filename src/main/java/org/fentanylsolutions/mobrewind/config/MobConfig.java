package org.fentanylsolutions.mobrewind.config;

import org.fentanylsolutions.mobrewind.MobRewind;

import com.gtnewhorizon.gtnhlib.config.Config;

@Config(modid = MobRewind.MODID, category = "mobs", configSubDirectory = MobRewind.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
@Config.Sync
public final class MobConfig {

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

    @Config.Comment("Numeric potion ID used by Orca's Might. Change this if another legacy mod occupies the ID.")
    @Config.DefaultInt(31)
    @Config.RangeInt(min = 0, max = 31)
    @Config.RequiresMcRestart
    public static int orcasMightPotionId = 31;

    @Config.Comment("Numeric potion ID used by Sunbird's Blessing. Change this if another legacy mod occupies the ID.")
    @Config.DefaultInt(29)
    @Config.RangeInt(min = 0, max = 31)
    @Config.RequiresMcRestart
    public static int sunbirdBlessingPotionId = 29;

    @Config.Comment("Numeric potion ID used by Sunbird's Curse. Change this if another legacy mod occupies the ID.")
    @Config.DefaultInt(30)
    @Config.RangeInt(min = 0, max = 31)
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
