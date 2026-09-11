package org.fentanylsolutions.mobrewind.config;

import org.fentanylsolutions.mobrewind.MobRewind;

import com.gtnewhorizon.gtnhlib.config.Config;

@Config(modid = MobRewind.MODID, category = "debug", configSubDirectory = MobRewind.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
public final class DebugConfig {

    @Config.Comment("Enable verbose Mob Rewind debug logging.")
    @Config.DefaultBoolean(false)
    public static boolean debugMode = false;

    @Config.Comment("Trace one existing Colossoteus by server UUID, without renaming it or changing saved AI state. Empty disables this selector.")
    @Config.DefaultString("")
    public static String colossoteusTraceUuid = "";

    @Config.Comment("Temporary: trace EVERY Colossoteus without naming or UUID selection. For AI tuning; leave off in normal play.")
    @Config.DefaultBoolean(false)
    public static boolean colossoteusTraceAll = false;

    private DebugConfig() {}
}
