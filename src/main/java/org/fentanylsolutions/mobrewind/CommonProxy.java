package org.fentanylsolutions.mobrewind;

import org.fentanylsolutions.mobrewind.api.crocodile.CrocodileFoodRegistry;
import org.fentanylsolutions.mobrewind.api.crocodile.CrocodileHabitatRegistry;
import org.fentanylsolutions.mobrewind.api.crocodile.CrocodilePreyRegistry;
import org.fentanylsolutions.mobrewind.api.gazelle.GazelleFoodRegistry;
import org.fentanylsolutions.mobrewind.api.roadrunner.RoadrunnerFoodRegistry;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.entity.ModEntities;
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
        CrocodileFoodRegistry.registerDefaults();
        CrocodileHabitatRegistry.registerDefaults();
        CrocodilePreyRegistry.registerDefaults();
        MobRewindNetwork.init();
        ModBlocks.register();
        ModItems.register();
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

    public void serverStarting(FMLServerStartingEvent event) {}
}
