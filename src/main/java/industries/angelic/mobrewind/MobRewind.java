package industries.angelic.mobrewind;

import java.util.Calendar;
import java.util.Collections;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.MissingModsException;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.versioning.VersionParser;
import industries.angelic.mobrewind.config.DebugConfig;

@Mod(
    modid = MobRewind.MODID,
    version = Tags.VERSION,
    name = MobRewind.MODNAME,
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:gtnhlib@[0.11.30,);required-after:angellib@[1.0.0,);required-after:salamander;required-after:behavioral;"
        + "after:etfuturum",
    guiFactory = MobRewind.MODGROUP + "." + MobRewind.MODID + ".client.gui.GuiFactory",
    customProperties = { @Mod.CustomProperty(k = "license", v = "LGPL-3.0-only"),
        @Mod.CustomProperty(k = "issueTrackerUrl", v = "https://github.com/AngelicIndustries/MobRewind/issues"),
        @Mod.CustomProperty(k = "iconFile", v = "assets/mobrewind/logo.png"),
        @Mod.CustomProperty(k = "backgroundFile", v = "assets/mobrewind/background.png") })
public class MobRewind {

    public static final String MODID = "mobrewind";
    public static final String MODNAME = "Mob Rewind";
    public static final String MODGROUP = "industries.angelic";
    public static final Logger LOG = LogManager.getLogger(MODID);
    private static final boolean APRIL_FOOLS = isAprilFoolsDate();

    private static boolean environmentDebugMode;

    @Mod.Instance(MODID)
    public static MobRewind instance;

    @SidedProxy(
        clientSide = MODGROUP + "." + MODID + ".ClientProxy",
        serverSide = MODGROUP + "." + MODID + ".CommonProxy")
    public static CommonProxy proxy;

    public MobRewind() {
        // Forge compares snapshot hashes lexically. Test for the shared API instead.
        try {
            ClassLoader loader = MobRewind.class.getClassLoader();
            Class.forName("industries.angelic.behavioral.entity.PotionSlots", false, loader)
                .getMethod("forRegistry", String.class, int.class);
        } catch (ReflectiveOperationException e) {
            LOG.error("Mob Rewind needs Behavioral 53108de-snapshot or a compatible newer build.");
            throw new MissingModsException(
                Collections.singleton(VersionParser.parseVersionReference("behavioral@[53108de-snapshot]")));
        }
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        environmentDebugMode = System.getenv("MCMODDING_DEBUG_MODE") != null;
        LOG.info("MCMODDING_DEBUG_MODE env var: {}", environmentDebugMode);
        proxy.preInit(event);
        LOG.info("debugMode config option: {}", DebugConfig.debugMode);
        LOG.info("isDebugMode: {}", isDebugMode());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
    }

    public static boolean isDebugMode() {
        return environmentDebugMode || DebugConfig.debugMode;
    }

    public static void debug(String message, Object... parameters) {
        if (isDebugMode()) {
            LOG.info("DEBUG: " + message, parameters);
        }
    }

    public static boolean isAprilFools() {
        return APRIL_FOOLS;
    }

    private static boolean isAprilFoolsDate() {
        Calendar calendar = Calendar.getInstance();
        return calendar.get(Calendar.MONTH) == Calendar.APRIL && calendar.get(Calendar.DAY_OF_MONTH) == 1;
    }
}
