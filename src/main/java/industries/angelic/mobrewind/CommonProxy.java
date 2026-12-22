package industries.angelic.mobrewind;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import industries.angelic.mobrewind.api.crocodile.CrocodileFoodRegistry;
import industries.angelic.mobrewind.api.crocodile.CrocodileHabitatRegistry;
import industries.angelic.mobrewind.api.crocodile.CrocodilePreyRegistry;
import industries.angelic.mobrewind.api.fly.FlyFoodRegistry;
import industries.angelic.mobrewind.api.fly.FlyHabitatRegistry;
import industries.angelic.mobrewind.api.fly.FlyTargetRegistry;
import industries.angelic.mobrewind.api.gazelle.GazelleFoodRegistry;
import industries.angelic.mobrewind.api.gorilla.GorillaBreakableRegistry;
import industries.angelic.mobrewind.api.gorilla.GorillaFoodRegistry;
import industries.angelic.mobrewind.api.gorilla.GorillaSpawnHabitatRegistry;
import industries.angelic.mobrewind.api.hummingbird.HummingbirdFoodRegistry;
import industries.angelic.mobrewind.api.hummingbird.HummingbirdPollinationRegistry;
import industries.angelic.mobrewind.api.hummingbird.HummingbirdSpawnHabitatRegistry;
import industries.angelic.mobrewind.api.mosquito.CrimsonMosquitoSpawnHabitatRegistry;
import industries.angelic.mobrewind.api.mosquito.CrimsonMosquitoTargetRegistry;
import industries.angelic.mobrewind.api.orca.OrcaBreakableRegistry;
import industries.angelic.mobrewind.api.roadrunner.RoadrunnerFoodRegistry;
import industries.angelic.mobrewind.api.roadrunner.RoadrunnerPreyRegistry;
import industries.angelic.mobrewind.api.sunbird.SunbirdScorchTargetRegistry;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.effect.ModEffects;
import industries.angelic.mobrewind.common.entity.CrimsonMosquitoQaCommand;
import industries.angelic.mobrewind.common.entity.EntityRattlesnake;
import industries.angelic.mobrewind.common.entity.FlyQaCommand;
import industries.angelic.mobrewind.common.entity.GorillaQaCommand;
import industries.angelic.mobrewind.common.entity.HummingbirdQaCommand;
import industries.angelic.mobrewind.common.entity.ModEntities;
import industries.angelic.mobrewind.common.entity.OrcaQaCommand;
import industries.angelic.mobrewind.common.entity.PreviousMobQaCommand;
import industries.angelic.mobrewind.common.entity.RattlesnakeQaCommand;
import industries.angelic.mobrewind.common.entity.SunbirdQaCommand;
import industries.angelic.mobrewind.common.event.GorillaLeafDropHandler;
import industries.angelic.mobrewind.common.event.ModernBabyGrowthHandler;
import industries.angelic.mobrewind.common.event.RoadrunnerBootsHandler;
import industries.angelic.mobrewind.common.integration.OptionalIntegrations;
import industries.angelic.mobrewind.common.item.BoneSerpentLoot;
import industries.angelic.mobrewind.common.item.GazelleLoot;
import industries.angelic.mobrewind.common.item.ModItems;
import industries.angelic.mobrewind.common.network.MobRewindNetwork;
import industries.angelic.mobrewind.config.DebugConfig;
import industries.angelic.mobrewind.config.MobConfig;

public class CommonProxy {

    public void spawnTigerShock(net.minecraft.entity.Entity entity) {}

    public void phageParticles(net.minecraft.entity.Entity entity, boolean burst) {}

    public void voidWormParticles(net.minecraft.entity.Entity entity, boolean burst) {}

    public void carverParticles(net.minecraft.entity.player.EntityPlayer player, net.minecraft.util.Vec3 anchor,
        boolean start) {}

    public void platypusParticles(industries.angelic.mobrewind.common.entity.EntityPlatypus p) {}

    public void manedWolfStench(industries.angelic.mobrewind.common.entity.EntityManedWolf wolf) {}

    public void bunfungusParticles(industries.angelic.mobrewind.common.entity.EntityBunfungus bunfungus) {}

    /** A stench puff at a point, moving off with the given motion, as skunk spray gives off. */
    public void smelly(net.minecraft.world.World world, double x, double y, double z, double motionX, double motionY,
        double motionZ) {}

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
        industries.angelic.mobrewind.api.orca.OrcaPreyRegistry.registerPrey(
            e -> e instanceof industries.angelic.mobrewind.common.entity.EntityCachalotWhale
                && ((industries.angelic.mobrewind.common.entity.EntityCachalotWhale) e).isChild());
        industries.angelic.mobrewind.common.entity.BeachedCachalotSpawner.register();
        industries.angelic.mobrewind.api.orca.OrcaPreyRegistry
            .registerPrey(industries.angelic.mobrewind.common.entity.EntityMoose.class);
        industries.angelic.mobrewind.common.event.MoosePredatorHandler.register();
        industries.angelic.mobrewind.common.event.FrontierCapHandler.register();
        industries.angelic.mobrewind.common.event.SpikedTurtleShellHandler.register();
        industries.angelic.mobrewind.common.event.MantisShrimpEcologyHandler.register();
        SunbirdScorchTargetRegistry.registerDefaults();
        industries.angelic.mobrewind.common.entity.MobLocomotion.register();
        ModEffects.register();
        MobRewindNetwork.init();
        ModBlocks.register();
        ModItems.register();
        industries.angelic.mobrewind.common.block.LeafcutterWorldData.register();
        industries.angelic.mobrewind.common.block.EnderiophageWorldData.register();
        industries.angelic.mobrewind.common.entity.BaldEagleDeliveries.register();
        industries.angelic.mobrewind.common.entity.TigerDeliveries.register();
        industries.angelic.mobrewind.common.entity.TarantulaHawkWorldData.register();
        industries.angelic.mobrewind.common.entity.VoidWormLoot.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new industries.angelic.mobrewind.common.effect.HawkStingLifecycle());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new industries.angelic.mobrewind.common.event.TarantulaHawkEvents());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new industries.angelic.mobrewind.common.event.TigerEvents());
        industries.angelic.mobrewind.common.entity.FalconryChunkLease.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new industries.angelic.mobrewind.common.event.EnderFluEvents());
        cpw.mods.fml.common.registry.GameRegistry
            .registerWorldGenerator(new industries.angelic.mobrewind.common.block.LeafcutterColonyGenerator(), 20);
        cpw.mods.fml.common.registry.GameRegistry
            .registerWorldGenerator(new industries.angelic.mobrewind.common.entity.PupfishChunk(), 20);
        industries.angelic.mobrewind.common.event.GiantSquidEvents.register();
        industries.angelic.mobrewind.api.mungus.MungusRegistry.registerDefaults();
        industries.angelic.mobrewind.api.mungus.MungusRegistry
            .registerBreedable(s -> s.getItem() == ModItems.MUNGAL_SPORES);
        industries.angelic.mobrewind.common.item.SealRewards.registerDefaults();
        industries.angelic.mobrewind.api.orca.OrcaPreyRegistry
            .registerPrey(industries.angelic.mobrewind.common.entity.EntitySeal.class);
        GorillaFoodRegistry.registerDefaults();
        GorillaBreakableRegistry.registerDefaults();
        GorillaSpawnHabitatRegistry.registerDefaults();
        CrimsonMosquitoTargetRegistry.registerDefaults();
        CrimsonMosquitoSpawnHabitatRegistry.registerDefaults();
        GorillaLeafDropHandler.register();
        industries.angelic.mobrewind.common.event.SnowLeopardEcologyHandler.register();
        industries.angelic.mobrewind.common.event.ElephantInteractionHandler.register();
        RoadrunnerFoodRegistry.registerBreedingFood(RoadrunnerFoodRegistry.item(ModItems.MAGGOT));
        RoadrunnerFoodRegistry.registerBreedingFood(RoadrunnerFoodRegistry.item(ModItems.MOSQUITO_LARVA));
        ModernBabyGrowthHandler.register();
        RoadrunnerBootsHandler.register();
        industries.angelic.mobrewind.common.event.AlexsArmorHandler.register();
        industries.angelic.mobrewind.common.rainbow.Rainbows.register();
        industries.angelic.mobrewind.common.event.Lassos.register();
        ModEntities.register();
        MobRewind.LOG.info("I am {} at version {}", MobRewind.MODNAME, Tags.VERSION);
    }

    public void init(FMLInitializationEvent event) {
        OptionalIntegrations.register();
        cpw.mods.fml.common.network.NetworkRegistry.INSTANCE
            .registerGuiHandler(MobRewind.instance, new industries.angelic.mobrewind.common.MobRewindGuiHandler());
    }

    public void postInit(FMLPostInitializationEvent event) {
        industries.angelic.mobrewind.common.enchantment.StraddleEnchantments.register();
        industries.angelic.mobrewind.common.item.SnappingTurtleDispenser.register();
        industries.angelic.mobrewind.common.integration.SealEFRIntegration.register();
        industries.angelic.mobrewind.api.centipede.CentipedeRegistry
            .addPrey(e -> e instanceof industries.angelic.mobrewind.common.entity.EntityCockroach);
        industries.angelic.mobrewind.api.endergrade.EndergradeRegistry.resolveDependencies();
        net.minecraft.item.Item chorus = industries.angelic.mobrewind.api.endergrade.EndergradeRegistry.chorusFruit();
        if (chorus != null) cpw.mods.fml.common.registry.GameRegistry.addShapelessRecipe(
            new net.minecraft.item.ItemStack(ModItems.CHORUS_ON_A_STICK),
            net.minecraft.init.Items.fishing_rod,
            chorus);
        // Alex's Mobs wants a crossbow and copper ingots; 1.7.10 has no crossbow, and copper only with a mod.
        cpw.mods.fml.common.registry.GameRegistry.addRecipe(
            new net.minecraftforge.oredict.ShapedOreRecipe(
                new net.minecraft.item.ItemStack(ModItems.SQUID_GRAPPLE),
                "TTT",
                "CBC",
                " C ",
                'T',
                ModItems.LOST_TENTACLE,
                'B',
                net.minecraft.init.Items.bow,
                'C',
                net.minecraftforge.oredict.OreDictionary.getOres("ingotCopper")
                    .isEmpty() ? "ingotIron" : "ingotCopper"));
        industries.angelic.mobrewind.common.transmutation.Transmutables.resolve();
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
            industries.angelic.mobrewind.common.entity.EndergradeQaCommand endergrade = new industries.angelic.mobrewind.common.entity.EndergradeQaCommand();
            event.registerServerCommand(endergrade);
            endergrade.registerTickHandler();
            industries.angelic.mobrewind.common.entity.AquaticQaCommand aquatic = new industries.angelic.mobrewind.common.entity.AquaticQaCommand();
            event.registerServerCommand(aquatic);
            aquatic.registerTickHandler();
            industries.angelic.mobrewind.common.entity.KomodoQaCommand komodo = new industries.angelic.mobrewind.common.entity.KomodoQaCommand();
            event.registerServerCommand(komodo);
            komodo.registerTickHandler();
            industries.angelic.mobrewind.common.entity.CapuchinQaCommand capuchin = new industries.angelic.mobrewind.common.entity.CapuchinQaCommand();
            event.registerServerCommand(capuchin);
            capuchin.registerTickHandler();
            industries.angelic.mobrewind.common.entity.CentipedeQaCommand centipede = new industries.angelic.mobrewind.common.entity.CentipedeQaCommand();
            event.registerServerCommand(centipede);
            centipede.registerTickHandler();
            industries.angelic.mobrewind.common.entity.ToadQaCommand toad = new industries.angelic.mobrewind.common.entity.ToadQaCommand();
            event.registerServerCommand(toad);
            toad.registerTickHandler();
            industries.angelic.mobrewind.common.entity.MooseQaCommand moose = new industries.angelic.mobrewind.common.entity.MooseQaCommand();
            event.registerServerCommand(moose);
            moose.registerTickHandler();
            industries.angelic.mobrewind.common.entity.MimicubeQaCommand mimicube = new industries.angelic.mobrewind.common.entity.MimicubeQaCommand();
            event.registerServerCommand(mimicube);
            mimicube.registerTickHandler();
            industries.angelic.mobrewind.common.entity.RaccoonQaCommand raccoon = new industries.angelic.mobrewind.common.entity.RaccoonQaCommand();
            event.registerServerCommand(raccoon);
            raccoon.registerTickHandler();
            industries.angelic.mobrewind.common.entity.BlobfishQaCommand blobfish = new industries.angelic.mobrewind.common.entity.BlobfishQaCommand();
            event.registerServerCommand(blobfish);
            blobfish.registerTickHandler();
            industries.angelic.mobrewind.common.entity.SealQaCommand seal = new industries.angelic.mobrewind.common.entity.SealQaCommand();
            event.registerServerCommand(seal);
            seal.registerTickHandler();
            industries.angelic.mobrewind.common.entity.CockroachQaCommand cockroach = new industries.angelic.mobrewind.common.entity.CockroachQaCommand();
            event.registerServerCommand(cockroach);
            industries.angelic.mobrewind.common.entity.ShoebillQaCommand shoebill = new industries.angelic.mobrewind.common.entity.ShoebillQaCommand();
            event.registerServerCommand(shoebill);
            shoebill.registerTickHandler();
            industries.angelic.mobrewind.common.entity.ElephantQaCommand elephant = new industries.angelic.mobrewind.common.entity.ElephantQaCommand();
            event.registerServerCommand(elephant);
            elephant.registerTickHandler();
            industries.angelic.mobrewind.common.entity.SoulVultureQaCommand soulVulture = new industries.angelic.mobrewind.common.entity.SoulVultureQaCommand();
            event.registerServerCommand(soulVulture);
            soulVulture.registerTickHandler();
            industries.angelic.mobrewind.common.entity.SnowLeopardQaCommand snowLeopard = new industries.angelic.mobrewind.common.entity.SnowLeopardQaCommand();
            event.registerServerCommand(snowLeopard);
            snowLeopard.registerTickHandler();
            industries.angelic.mobrewind.common.entity.SpectreQaCommand spectre = new industries.angelic.mobrewind.common.entity.SpectreQaCommand();
            event.registerServerCommand(spectre);
            spectre.registerTickHandler();
            industries.angelic.mobrewind.common.entity.CrowQaCommand crow = new industries.angelic.mobrewind.common.entity.CrowQaCommand();
            event.registerServerCommand(crow);
            crow.registerTickHandler();
            industries.angelic.mobrewind.common.entity.SnappingTurtleQaCommand turtle = new industries.angelic.mobrewind.common.entity.SnappingTurtleQaCommand();
            event.registerServerCommand(turtle);
            turtle.registerTickHandler();
            industries.angelic.mobrewind.common.entity.MungusQaCommand mungus = new industries.angelic.mobrewind.common.entity.MungusQaCommand();
            event.registerServerCommand(mungus);
            mungus.registerTickHandler();
            industries.angelic.mobrewind.common.entity.MantisShrimpQaCommand mantis = new industries.angelic.mobrewind.common.entity.MantisShrimpQaCommand();
            event.registerServerCommand(mantis);
            mantis.registerTickHandler();
            industries.angelic.mobrewind.common.entity.GusterQaCommand guster = new industries.angelic.mobrewind.common.entity.GusterQaCommand();
            event.registerServerCommand(guster);
            guster.registerTickHandler();
            industries.angelic.mobrewind.common.entity.WarpedMoscoQaCommand mosco = new industries.angelic.mobrewind.common.entity.WarpedMoscoQaCommand();
            event.registerServerCommand(mosco);
            mosco.registerTickHandler();
            industries.angelic.mobrewind.common.entity.StraddlerQaCommand straddler = new industries.angelic.mobrewind.common.entity.StraddlerQaCommand();
            event.registerServerCommand(straddler);
            straddler.registerTickHandler();
            industries.angelic.mobrewind.common.entity.EmuQaCommand emu = new industries.angelic.mobrewind.common.entity.EmuQaCommand();
            event.registerServerCommand(emu);
            emu.registerTickHandler();
            industries.angelic.mobrewind.common.entity.PlatypusQaCommand platypus = new industries.angelic.mobrewind.common.entity.PlatypusQaCommand();
            event.registerServerCommand(platypus);
            platypus.registerTickHandler();
            industries.angelic.mobrewind.common.entity.DropbearQaCommand dropbear = new industries.angelic.mobrewind.common.entity.DropbearQaCommand();
            event.registerServerCommand(dropbear);
            dropbear.registerTickHandler();
            industries.angelic.mobrewind.common.entity.TasmanianQaCommand tasmanian = new industries.angelic.mobrewind.common.entity.TasmanianQaCommand();
            event.registerServerCommand(tasmanian);
            tasmanian.registerTickHandler();
            industries.angelic.mobrewind.common.entity.KangarooQaCommand kangaroo = new industries.angelic.mobrewind.common.entity.KangarooQaCommand();
            event.registerServerCommand(kangaroo);
            kangaroo.registerTickHandler();
            industries.angelic.mobrewind.common.entity.CachalotQaCommand cachalot = new industries.angelic.mobrewind.common.entity.CachalotQaCommand();
            industries.angelic.mobrewind.common.entity.LeafcutterQaCommand leafcutter = new industries.angelic.mobrewind.common.entity.LeafcutterQaCommand();
            event.registerServerCommand(leafcutter);
            leafcutter.registerTickHandler();
            industries.angelic.mobrewind.common.entity.EnderiophageQaCommand phage = new industries.angelic.mobrewind.common.entity.EnderiophageQaCommand();
            event.registerServerCommand(phage);
            phage.registerTickHandler();
            industries.angelic.mobrewind.common.entity.EnderiophageClientQaCommand phageClient = new industries.angelic.mobrewind.common.entity.EnderiophageClientQaCommand();
            event.registerServerCommand(phageClient);
            phageClient.registerTickHandler();
            industries.angelic.mobrewind.common.entity.BaldEagleQaCommand eagleQa = new industries.angelic.mobrewind.common.entity.BaldEagleQaCommand();
            industries.angelic.mobrewind.common.entity.TigerQaCommand tigerQa = new industries.angelic.mobrewind.common.entity.TigerQaCommand();
            event.registerServerCommand(tigerQa);
            tigerQa.registerTickHandler();
            industries.angelic.mobrewind.common.entity.TarantulaHawkQaCommand hawkQa = new industries.angelic.mobrewind.common.entity.TarantulaHawkQaCommand();
            event.registerServerCommand(hawkQa);
            hawkQa.registerTickHandler();
            industries.angelic.mobrewind.common.entity.VoidWormQaCommand wormQa = new industries.angelic.mobrewind.common.entity.VoidWormQaCommand();
            event.registerServerCommand(wormQa);
            wormQa.registerTickHandler();
            industries.angelic.mobrewind.common.entity.VoidWormClientQaCommand wormClient = new industries.angelic.mobrewind.common.entity.VoidWormClientQaCommand();
            event.registerServerCommand(wormClient);
            wormClient.registerTickHandler();
            industries.angelic.mobrewind.common.entity.HawkClientQaCommand hawkClient = new industries.angelic.mobrewind.common.entity.HawkClientQaCommand();
            event.registerServerCommand(hawkClient);
            hawkClient.registerTickHandler();
            industries.angelic.mobrewind.common.entity.TigerClientQaCommand tigerClient = new industries.angelic.mobrewind.common.entity.TigerClientQaCommand();
            event.registerServerCommand(tigerClient);
            tigerClient.registerTickHandler();
            event.registerServerCommand(eagleQa);
            eagleQa.registerTickHandler();
            industries.angelic.mobrewind.common.entity.BaldEagleClientQaCommand eagleClient = new industries.angelic.mobrewind.common.entity.BaldEagleClientQaCommand();
            event.registerServerCommand(eagleClient);
            eagleClient.registerTickHandler();
            event.registerServerCommand(cachalot);
            cachalot.registerTickHandler();
            industries.angelic.mobrewind.common.entity.CachalotClientQaCommand cachalotClient = new industries.angelic.mobrewind.common.entity.CachalotClientQaCommand();
            event.registerServerCommand(cachalotClient);
            cachalotClient.registerTickHandler();
            industries.angelic.mobrewind.common.entity.KangarooWindowQaCommand window = new industries.angelic.mobrewind.common.entity.KangarooWindowQaCommand();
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

    public void spawnInkParticle(double x, double y, double z, double mx, double my, double mz) {}

    public void spawnStaticSpark(double x, double y, double z, double mx, double my, double mz) {}

    /** A rainbow jelly look the server sent for an entity this client sees. */
    public void applyRainbow(int entityId, int type) {}

    /** Who holds an entity this client sees on a vine lasso, as the server sent it. */
    public void applyLasso(int entityId, int ownerId) {}

    /** A transmutation table's offers, shown on the client's open table. */
    public void showTransmutables(net.minecraft.item.ItemStack a, net.minecraft.item.ItemStack b,
        net.minecraft.item.ItemStack c) {}

    /** A client screen by {@link industries.angelic.mobrewind.common.MobRewindGuiHandler} id. */
    public Object clientGui(int id, net.minecraft.entity.player.EntityPlayer player, net.minecraft.world.World world,
        int x, int y, int z) {
        return null;
    }

    public void spawnGusterParticle(boolean spin, int variant, double x, double y, double z, double mx, double my,
        double mz) {}

    public void spawnSoulVultureParticle(boolean flame, double x, double y, double z, double mx, double my,
        double mz) {}
}
