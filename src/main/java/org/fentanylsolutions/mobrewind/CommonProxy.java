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
import org.fentanylsolutions.mobrewind.api.mosquito.CrimsonMosquitoSpawnHabitatRegistry;
import org.fentanylsolutions.mobrewind.api.mosquito.CrimsonMosquitoTargetRegistry;
import org.fentanylsolutions.mobrewind.api.orca.OrcaBreakableRegistry;
import org.fentanylsolutions.mobrewind.api.roadrunner.RoadrunnerFoodRegistry;
import org.fentanylsolutions.mobrewind.api.roadrunner.RoadrunnerPreyRegistry;
import org.fentanylsolutions.mobrewind.api.sunbird.SunbirdScorchTargetRegistry;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.effect.ModEffects;
import org.fentanylsolutions.mobrewind.common.entity.CrimsonMosquitoQaCommand;
import org.fentanylsolutions.mobrewind.common.entity.EntityRattlesnake;
import org.fentanylsolutions.mobrewind.common.entity.FlyQaCommand;
import org.fentanylsolutions.mobrewind.common.entity.GorillaQaCommand;
import org.fentanylsolutions.mobrewind.common.entity.HummingbirdQaCommand;
import org.fentanylsolutions.mobrewind.common.entity.ModEntities;
import org.fentanylsolutions.mobrewind.common.entity.OrcaQaCommand;
import org.fentanylsolutions.mobrewind.common.entity.PreviousMobQaCommand;
import org.fentanylsolutions.mobrewind.common.entity.RattlesnakeQaCommand;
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

    public void spawnTigerShock(net.minecraft.entity.Entity entity) {}

    public void phageParticles(net.minecraft.entity.Entity entity, boolean burst) {}

    public void voidWormParticles(net.minecraft.entity.Entity entity, boolean burst) {}

    public void carverParticles(net.minecraft.entity.player.EntityPlayer player, net.minecraft.util.Vec3 anchor,
        boolean start) {}

    public void platypusParticles(org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus p) {}

    public void preInit(FMLPreInitializationEvent event) {
        try {
            ConfigurationManager.registerConfig(DebugConfig.class);
            ConfigurationManager.registerConfig(MobConfig.class);
        } catch (ConfigException exception) {
            throw new IllegalStateException("Unable to register Mob Rewind configuration", exception);
        }
        RoadrunnerFoodRegistry.registerDefaults();
        RoadrunnerPreyRegistry.register(EntityRattlesnake.class);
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
        org.fentanylsolutions.mobrewind.api.orca.OrcaPreyRegistry.registerPrey(
            e -> e instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale
                && ((org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale) e).isChild());
        org.fentanylsolutions.mobrewind.common.entity.BeachedCachalotSpawner.register();
        org.fentanylsolutions.mobrewind.api.orca.OrcaPreyRegistry
            .registerPrey(org.fentanylsolutions.mobrewind.common.entity.EntityMoose.class);
        org.fentanylsolutions.mobrewind.common.event.MoosePredatorHandler.register();
        org.fentanylsolutions.mobrewind.common.event.FrontierCapHandler.register();
        org.fentanylsolutions.mobrewind.common.event.SpikedTurtleShellHandler.register();
        org.fentanylsolutions.mobrewind.common.event.MantisShrimpEcologyHandler.register();
        SunbirdScorchTargetRegistry.registerDefaults();
        ModEffects.register();
        MobRewindNetwork.init();
        ModBlocks.register();
        ModItems.register();
        org.fentanylsolutions.mobrewind.common.block.LeafcutterWorldData.register();
        org.fentanylsolutions.mobrewind.common.block.EnderiophageWorldData.register();
        org.fentanylsolutions.mobrewind.common.entity.BaldEagleDeliveries.register();
        org.fentanylsolutions.mobrewind.common.entity.TigerDeliveries.register();
        org.fentanylsolutions.mobrewind.common.entity.TarantulaHawkWorldData.register();
        org.fentanylsolutions.mobrewind.common.entity.VoidWormLoot.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new org.fentanylsolutions.mobrewind.common.effect.HawkStingLifecycle());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new org.fentanylsolutions.mobrewind.common.event.TarantulaHawkEvents());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new org.fentanylsolutions.mobrewind.common.event.TigerEvents());
        org.fentanylsolutions.mobrewind.common.entity.FalconryChunkLease.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new org.fentanylsolutions.mobrewind.common.event.EnderFluEvents());
        cpw.mods.fml.common.registry.GameRegistry
            .registerWorldGenerator(new org.fentanylsolutions.mobrewind.common.block.LeafcutterColonyGenerator(), 20);
        org.fentanylsolutions.mobrewind.api.mungus.MungusRegistry.registerDefaults();
        org.fentanylsolutions.mobrewind.api.mungus.MungusRegistry
            .registerBreedable(s -> s.getItem() == ModItems.MUNGAL_SPORES);
        org.fentanylsolutions.mobrewind.common.item.SealRewards.registerDefaults();
        org.fentanylsolutions.mobrewind.api.orca.OrcaPreyRegistry
            .registerPrey(org.fentanylsolutions.mobrewind.common.entity.EntitySeal.class);
        GorillaFoodRegistry.registerDefaults();
        GorillaBreakableRegistry.registerDefaults();
        GorillaSpawnHabitatRegistry.registerDefaults();
        CrimsonMosquitoTargetRegistry.registerDefaults();
        CrimsonMosquitoSpawnHabitatRegistry.registerDefaults();
        GorillaLeafDropHandler.register();
        org.fentanylsolutions.mobrewind.common.event.SnowLeopardEcologyHandler.register();
        org.fentanylsolutions.mobrewind.common.event.ElephantInteractionHandler.register();
        RoadrunnerFoodRegistry.registerBreedingFood(RoadrunnerFoodRegistry.item(ModItems.MAGGOT));
        RoadrunnerFoodRegistry.registerBreedingFood(RoadrunnerFoodRegistry.item(ModItems.MOSQUITO_LARVA));
        ModernBabyGrowthHandler.register();
        RoadrunnerBootsHandler.register();
        ModEntities.register();
        MobRewind.LOG.info("I am {} at version {}", MobRewind.MODNAME, Tags.VERSION);
    }

    public void init(FMLInitializationEvent event) {
        OptionalIntegrations.register();
    }

    public void postInit(FMLPostInitializationEvent event) {
        org.fentanylsolutions.mobrewind.common.enchantment.StraddleEnchantments.register();
        org.fentanylsolutions.mobrewind.common.item.SnappingTurtleDispenser.register();
        org.fentanylsolutions.mobrewind.common.integration.SealEFRIntegration.register();
        org.fentanylsolutions.mobrewind.api.centipede.CentipedeRegistry
            .addPrey(e -> e instanceof org.fentanylsolutions.mobrewind.common.entity.EntityCockroach);
        org.fentanylsolutions.mobrewind.api.endergrade.EndergradeRegistry.resolveDependencies();
        net.minecraft.item.Item chorus = org.fentanylsolutions.mobrewind.api.endergrade.EndergradeRegistry
            .chorusFruit();
        if (chorus != null) cpw.mods.fml.common.registry.GameRegistry.addShapelessRecipe(
            new net.minecraft.item.ItemStack(ModItems.CHORUS_ON_A_STICK),
            net.minecraft.init.Items.fishing_rod,
            chorus);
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
            CrimsonMosquitoQaCommand mosquitoCommand = new CrimsonMosquitoQaCommand();
            event.registerServerCommand(mosquitoCommand);
            mosquitoCommand.registerTickHandler();
            MobRewind.LOG.info("Registered debug-only /mobrewind_mosquitoqa server command");
            RattlesnakeQaCommand rattlesnakeCommand = new RattlesnakeQaCommand();
            event.registerServerCommand(rattlesnakeCommand);
            rattlesnakeCommand.registerTickHandler();
            event.registerServerCommand(new PreviousMobQaCommand());
            org.fentanylsolutions.mobrewind.common.entity.EndergradeQaCommand endergrade = new org.fentanylsolutions.mobrewind.common.entity.EndergradeQaCommand();
            event.registerServerCommand(endergrade);
            endergrade.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.AquaticQaCommand aquatic = new org.fentanylsolutions.mobrewind.common.entity.AquaticQaCommand();
            event.registerServerCommand(aquatic);
            aquatic.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.BoatQaCommand boats = new org.fentanylsolutions.mobrewind.common.entity.BoatQaCommand();
            event.registerServerCommand(boats);
            boats.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.KomodoQaCommand komodo = new org.fentanylsolutions.mobrewind.common.entity.KomodoQaCommand();
            event.registerServerCommand(komodo);
            komodo.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.CapuchinQaCommand capuchin = new org.fentanylsolutions.mobrewind.common.entity.CapuchinQaCommand();
            event.registerServerCommand(capuchin);
            capuchin.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.CentipedeQaCommand centipede = new org.fentanylsolutions.mobrewind.common.entity.CentipedeQaCommand();
            event.registerServerCommand(centipede);
            centipede.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.ToadQaCommand toad = new org.fentanylsolutions.mobrewind.common.entity.ToadQaCommand();
            event.registerServerCommand(toad);
            toad.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.MooseQaCommand moose = new org.fentanylsolutions.mobrewind.common.entity.MooseQaCommand();
            event.registerServerCommand(moose);
            moose.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.MimicubeQaCommand mimicube = new org.fentanylsolutions.mobrewind.common.entity.MimicubeQaCommand();
            event.registerServerCommand(mimicube);
            mimicube.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.RaccoonQaCommand raccoon = new org.fentanylsolutions.mobrewind.common.entity.RaccoonQaCommand();
            event.registerServerCommand(raccoon);
            raccoon.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.BlobfishQaCommand blobfish = new org.fentanylsolutions.mobrewind.common.entity.BlobfishQaCommand();
            event.registerServerCommand(blobfish);
            blobfish.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.SealQaCommand seal = new org.fentanylsolutions.mobrewind.common.entity.SealQaCommand();
            event.registerServerCommand(seal);
            seal.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.CockroachQaCommand cockroach = new org.fentanylsolutions.mobrewind.common.entity.CockroachQaCommand();
            event.registerServerCommand(cockroach);
            org.fentanylsolutions.mobrewind.common.entity.ShoebillQaCommand shoebill = new org.fentanylsolutions.mobrewind.common.entity.ShoebillQaCommand();
            event.registerServerCommand(shoebill);
            shoebill.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.ElephantQaCommand elephant = new org.fentanylsolutions.mobrewind.common.entity.ElephantQaCommand();
            event.registerServerCommand(elephant);
            elephant.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.SoulVultureQaCommand soulVulture = new org.fentanylsolutions.mobrewind.common.entity.SoulVultureQaCommand();
            event.registerServerCommand(soulVulture);
            soulVulture.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.SnowLeopardQaCommand snowLeopard = new org.fentanylsolutions.mobrewind.common.entity.SnowLeopardQaCommand();
            event.registerServerCommand(snowLeopard);
            snowLeopard.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.SpectreQaCommand spectre = new org.fentanylsolutions.mobrewind.common.entity.SpectreQaCommand();
            event.registerServerCommand(spectre);
            spectre.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.CrowQaCommand crow = new org.fentanylsolutions.mobrewind.common.entity.CrowQaCommand();
            event.registerServerCommand(crow);
            crow.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.SnappingTurtleQaCommand turtle = new org.fentanylsolutions.mobrewind.common.entity.SnappingTurtleQaCommand();
            event.registerServerCommand(turtle);
            turtle.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.MungusQaCommand mungus = new org.fentanylsolutions.mobrewind.common.entity.MungusQaCommand();
            event.registerServerCommand(mungus);
            mungus.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.MantisShrimpQaCommand mantis = new org.fentanylsolutions.mobrewind.common.entity.MantisShrimpQaCommand();
            event.registerServerCommand(mantis);
            mantis.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.GusterQaCommand guster = new org.fentanylsolutions.mobrewind.common.entity.GusterQaCommand();
            event.registerServerCommand(guster);
            guster.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.WarpedMoscoQaCommand mosco = new org.fentanylsolutions.mobrewind.common.entity.WarpedMoscoQaCommand();
            event.registerServerCommand(mosco);
            mosco.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.StraddlerQaCommand straddler = new org.fentanylsolutions.mobrewind.common.entity.StraddlerQaCommand();
            event.registerServerCommand(straddler);
            straddler.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.EmuQaCommand emu = new org.fentanylsolutions.mobrewind.common.entity.EmuQaCommand();
            event.registerServerCommand(emu);
            emu.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.PlatypusQaCommand platypus = new org.fentanylsolutions.mobrewind.common.entity.PlatypusQaCommand();
            event.registerServerCommand(platypus);
            platypus.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.DropbearQaCommand dropbear = new org.fentanylsolutions.mobrewind.common.entity.DropbearQaCommand();
            event.registerServerCommand(dropbear);
            dropbear.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.TasmanianQaCommand tasmanian = new org.fentanylsolutions.mobrewind.common.entity.TasmanianQaCommand();
            event.registerServerCommand(tasmanian);
            tasmanian.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.KangarooQaCommand kangaroo = new org.fentanylsolutions.mobrewind.common.entity.KangarooQaCommand();
            event.registerServerCommand(kangaroo);
            kangaroo.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.CachalotQaCommand cachalot = new org.fentanylsolutions.mobrewind.common.entity.CachalotQaCommand();
            org.fentanylsolutions.mobrewind.common.entity.LeafcutterQaCommand leafcutter = new org.fentanylsolutions.mobrewind.common.entity.LeafcutterQaCommand();
            event.registerServerCommand(leafcutter);
            leafcutter.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.EnderiophageQaCommand phage = new org.fentanylsolutions.mobrewind.common.entity.EnderiophageQaCommand();
            event.registerServerCommand(phage);
            phage.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.EnderiophageClientQaCommand phageClient = new org.fentanylsolutions.mobrewind.common.entity.EnderiophageClientQaCommand();
            event.registerServerCommand(phageClient);
            phageClient.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.BaldEagleQaCommand eagleQa = new org.fentanylsolutions.mobrewind.common.entity.BaldEagleQaCommand();
            org.fentanylsolutions.mobrewind.common.entity.TigerQaCommand tigerQa = new org.fentanylsolutions.mobrewind.common.entity.TigerQaCommand();
            event.registerServerCommand(tigerQa);
            tigerQa.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.TarantulaHawkQaCommand hawkQa = new org.fentanylsolutions.mobrewind.common.entity.TarantulaHawkQaCommand();
            event.registerServerCommand(hawkQa);
            hawkQa.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.VoidWormQaCommand wormQa = new org.fentanylsolutions.mobrewind.common.entity.VoidWormQaCommand();
            event.registerServerCommand(wormQa);
            wormQa.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.VoidWormClientQaCommand wormClient = new org.fentanylsolutions.mobrewind.common.entity.VoidWormClientQaCommand();
            event.registerServerCommand(wormClient);
            wormClient.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.HawkClientQaCommand hawkClient = new org.fentanylsolutions.mobrewind.common.entity.HawkClientQaCommand();
            event.registerServerCommand(hawkClient);
            hawkClient.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.TigerClientQaCommand tigerClient = new org.fentanylsolutions.mobrewind.common.entity.TigerClientQaCommand();
            event.registerServerCommand(tigerClient);
            tigerClient.registerTickHandler();
            event.registerServerCommand(eagleQa);
            eagleQa.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.BaldEagleClientQaCommand eagleClient = new org.fentanylsolutions.mobrewind.common.entity.BaldEagleClientQaCommand();
            event.registerServerCommand(eagleClient);
            eagleClient.registerTickHandler();
            event.registerServerCommand(cachalot);
            cachalot.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.CachalotClientQaCommand cachalotClient = new org.fentanylsolutions.mobrewind.common.entity.CachalotClientQaCommand();
            event.registerServerCommand(cachalotClient);
            cachalotClient.registerTickHandler();
            org.fentanylsolutions.mobrewind.common.entity.KangarooWindowQaCommand window = new org.fentanylsolutions.mobrewind.common.entity.KangarooWindowQaCommand();
            event.registerServerCommand(window);
            window.registerTickHandler();
            cockroach.registerTickHandler();
        }
    }

    public void spawnHummingbirdNectarParticle(double x, double y, double z, double motionX, double motionY,
        double motionZ) {}

    public void spawnSunbirdFeatherParticle(double x, double y, double z, double motionX, double motionY,
        double motionZ) {}

    public void spawnEndergradeParticle(double x, double y, double z, double mx, double my, double mz) {}

    public void spawnHemolymphParticle(double x, double y, double z, double mx, double my, double mz) {}

    public void spawnGusterParticle(boolean spin, int variant, double x, double y, double z, double mx, double my,
        double mz) {}

    public void spawnSoulVultureParticle(boolean flame, double x, double y, double z, double mx, double my,
        double mz) {}
}
