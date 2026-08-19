package org.fentanylsolutions.mobrewind;

import org.fentanylsolutions.mobrewind.api.crocodile.CrocodileFoodRegistry;
import org.fentanylsolutions.mobrewind.api.crocodile.CrocodileHabitatRegistry;
import org.fentanylsolutions.mobrewind.api.crocodile.CrocodilePreyRegistry;
import org.fentanylsolutions.mobrewind.api.fly.FlyFoodRegistry;
import org.fentanylsolutions.mobrewind.api.fly.FlyHabitatRegistry;
import org.fentanylsolutions.mobrewind.api.fly.FlyTargetRegistry;
import org.fentanylsolutions.mobrewind.api.gazelle.GazelleFoodRegistry;
import org.fentanylsolutions.mobrewind.api.gorilla.GorillaBreakableRegistry;
import org.fentanylsolutions.mobrewind.api.gorilla.GorillaFoodRegistry;
import org.fentanylsolutions.mobrewind.api.gorilla.GorillaSpawnHabitatRegistry;
import org.fentanylsolutions.mobrewind.api.hummingbird.HummingbirdFoodRegistry;
import org.fentanylsolutions.mobrewind.api.hummingbird.HummingbirdPollinationRegistry;
import org.fentanylsolutions.mobrewind.api.hummingbird.HummingbirdSpawnHabitatRegistry;
import org.fentanylsolutions.mobrewind.api.orca.OrcaBreakableRegistry;
import org.fentanylsolutions.mobrewind.api.roadrunner.RoadrunnerFoodRegistry;
import org.fentanylsolutions.mobrewind.api.sunbird.SunbirdScorchTargetRegistry;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.entity.FlyQaCommand;
import org.fentanylsolutions.mobrewind.common.entity.GorillaQaCommand;
import org.fentanylsolutions.mobrewind.common.entity.HummingbirdQaCommand;
import org.fentanylsolutions.mobrewind.common.entity.ModEntities;
import org.fentanylsolutions.mobrewind.common.entity.OrcaQaCommand;
import org.fentanylsolutions.mobrewind.common.entity.SunbirdQaCommand;
import org.fentanylsolutions.mobrewind.common.event.GorillaLeafDropHandler;
import org.fentanylsolutions.mobrewind.common.event.ModernBabyGrowthHandler;
import org.fentanylsolutions.mobrewind.common.event.RoadrunnerBootsHandler;
import org.fentanylsolutions.mobrewind.common.integration.OptionalIntegrations;
import org.fentanylsolutions.mobrewind.common.item.BoneSerpentLoot;
import org.fentanylsolutions.mobrewind.common.item.GazelleLoot;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.fentanylsolutions.mobrewind.common.network.MobRewindNetwork;
import org.fentanylsolutions.mobrewind.config.DebugConfig;
import org.fentanylsolutions.mobrewind.config.MobConfig;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;

public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        try {
            ConfigurationManager.registerConfig(DebugConfig.class);
            ConfigurationManager.registerConfig(MobConfig.class);
        } catch (ConfigException exception) {
            throw new IllegalStateException("Unable to register Mob Rewind configuration", exception);
        }
        RoadrunnerFoodRegistry.registerDefaults();
        GazelleFoodRegistry.registerDefaults();
        HummingbirdFoodRegistry.registerDefaults();
        HummingbirdPollinationRegistry.registerDefaults();
        HummingbirdSpawnHabitatRegistry.registerDefaults();
        FlyFoodRegistry.registerDefaults();
        FlyHabitatRegistry.registerDefaults();
        FlyTargetRegistry.registerDefaults();
        CrocodileFoodRegistry.registerDefaults();
        CrocodileHabitatRegistry.registerDefaults();
        CrocodilePreyRegistry.registerDefaults();
        OrcaBreakableRegistry.registerDefaults();
        SunbirdScorchTargetRegistry.registerDefaults();
        ModEffects.register();
        MobRewindNetwork.init();
        ModBlocks.register();
        ModItems.register();
        GorillaFoodRegistry.registerDefaults();
        GorillaBreakableRegistry.registerDefaults();
        GorillaSpawnHabitatRegistry.registerDefaults();
        GorillaLeafDropHandler.register();
        RoadrunnerFoodRegistry.registerBreedingFood(RoadrunnerFoodRegistry.item(ModItems.MAGGOT));
        ModernBabyGrowthHandler.register();
        RoadrunnerBootsHandler.register();
        ModEntities.register();
        MobRewind.LOG.info("I am {} at version {}", MobRewind.MODNAME, Tags.VERSION);
    }

    public void init(FMLInitializationEvent event) {
        OptionalIntegrations.register();
    }

    public void postInit(FMLPostInitializationEvent event) {
        BoneSerpentLoot.resolveBoneBlock();
        GazelleLoot.resolveMutton();
        ModEntities.registerSpawns();
    }

    public void serverStarting(FMLServerStartingEvent event) {
        if (MobRewind.isDebugMode()) {
            FlyQaCommand command = new FlyQaCommand();
            event.registerServerCommand(command);
            command.registerTickHandler();
            MobRewind.LOG.info("Registered debug-only /mobrewind_flyqa server command");
            HummingbirdQaCommand hummingbirdCommand = new HummingbirdQaCommand();
            event.registerServerCommand(hummingbirdCommand);
            hummingbirdCommand.registerTickHandler();
            MobRewind.LOG.info("Registered debug-only /mobrewind_hummingbirdqa server command");
            OrcaQaCommand orcaCommand = new OrcaQaCommand();
            event.registerServerCommand(orcaCommand);
            orcaCommand.registerTickHandler();
            MobRewind.LOG.info("Registered debug-only /mobrewind_orcaqa server command");
            SunbirdQaCommand sunbirdCommand = new SunbirdQaCommand();
            event.registerServerCommand(sunbirdCommand);
            sunbirdCommand.registerTickHandler();
            MobRewind.LOG.info("Registered debug-only /mobrewind_sunbirdqa server command");
            GorillaQaCommand gorillaCommand = new GorillaQaCommand();
            event.registerServerCommand(gorillaCommand);
            gorillaCommand.registerTickHandler();
            MobRewind.LOG.info("Registered debug-only /mobrewind_gorillaqa server command");
        }
    }

    public void spawnHummingbirdNectarParticle(double x, double y, double z, double motionX, double motionY,
        double motionZ) {}

    public void spawnSunbirdFeatherParticle(double x, double y, double z, double motionX, double motionY,
        double motionZ) {}
}
