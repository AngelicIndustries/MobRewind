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

    @Config.Comment("Allow Mob Rewind to add Bone Serpents to its built-in Nether lava spawns.")
    @Config.DefaultBoolean(true)
    @Config.RequiresMcRestart
    public static boolean enableBoneSerpentSpawning = true;

    @Config.Comment("Prevent Bone Serpents from proactively hunting players and villagers. They still retaliate when attacked.")
    @Config.DefaultBoolean(false)
    public static boolean neutralBoneSerpents = false;

    @Config.Comment("Allow Grizzly Bears to drop the rare Bear Dust item on death.")
    @Config.DefaultBoolean(true)
    public static boolean enableBearDustDrops = true;

    @Config.Comment("Allow Roadrunner Boots to prevent Soul Sand's movement slowdown.")
    @Config.DefaultBoolean(true)
    public static boolean roadrunnerBootsIgnoreSoulSandSlowdown = true;

    private MobConfig() {}
}
