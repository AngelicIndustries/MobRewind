package org.fentanylsolutions.mobrewind.config;

import org.fentanylsolutions.mobrewind.MobRewind;

import com.gtnewhorizon.gtnhlib.config.Config;

@Config(modid = MobRewind.MODID, category = "debug", configSubDirectory = MobRewind.MODID)
@Config.LangKeyPattern(pattern = "%mod.config.%cat.%field")
public final class DebugConfig {

    @Config.Comment("Enable verbose Mob Rewind debug logging.")
    @Config.DefaultBoolean(false)
    public static boolean debugMode = false;

    private DebugConfig() {}
}
