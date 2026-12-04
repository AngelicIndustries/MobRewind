package industries.angelic.mobrewind;

import net.minecraft.client.Minecraft;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import industries.angelic.mobrewind.client.BoneSerpentStruggleInput;
import industries.angelic.mobrewind.client.ClientRenderQa;
import industries.angelic.mobrewind.client.particle.HummingbirdNectarFX;
import industries.angelic.mobrewind.client.particle.SunbirdFeatherFX;
import industries.angelic.mobrewind.client.render.HummingbirdFeederRenderer;
import industries.angelic.mobrewind.client.render.RenderBoneSerpent;
import industries.angelic.mobrewind.client.render.RenderCrimsonMosquito;
import industries.angelic.mobrewind.client.render.RenderCrocodile;
import industries.angelic.mobrewind.client.render.RenderFly;
import industries.angelic.mobrewind.client.render.RenderGazelle;
import industries.angelic.mobrewind.client.render.RenderGorilla;
import industries.angelic.mobrewind.client.render.RenderGrizzlyBear;
import industries.angelic.mobrewind.client.render.RenderHummingbird;
import industries.angelic.mobrewind.client.render.RenderMosquitoSpit;
import industries.angelic.mobrewind.client.render.RenderOrca;
import industries.angelic.mobrewind.client.render.RenderRattlesnake;
import industries.angelic.mobrewind.client.render.RenderRoadrunner;
import industries.angelic.mobrewind.client.render.RenderSunbird;
import industries.angelic.mobrewind.client.render.ReptileEggRenderer;
import industries.angelic.mobrewind.common.block.ModBlocks;
import industries.angelic.mobrewind.common.entity.EntityBoneSerpent;
import industries.angelic.mobrewind.common.entity.EntityCrimsonMosquito;
import industries.angelic.mobrewind.common.entity.EntityCrocodile;
import industries.angelic.mobrewind.common.entity.EntityFly;
import industries.angelic.mobrewind.common.entity.EntityGazelle;
import industries.angelic.mobrewind.common.entity.EntityGorilla;
import industries.angelic.mobrewind.common.entity.EntityGrizzlyBear;
import industries.angelic.mobrewind.common.entity.EntityHummingbird;
import industries.angelic.mobrewind.common.entity.EntityMosquitoSpit;
import industries.angelic.mobrewind.common.entity.EntityOrca;
import industries.angelic.mobrewind.common.entity.EntityRattlesnake;
import industries.angelic.mobrewind.common.entity.EntityRoadrunner;
import industries.angelic.mobrewind.common.entity.EntitySunbird;

public class ClientProxy extends CommonProxy {

    @Override
    public void spawnTigerShock(net.minecraft.entity.Entity entity) {
        industries.angelic.mobrewind.client.particle.TigerParticles.spawn(entity);
    }

    public void phageParticles(net.minecraft.entity.Entity entity, boolean burst) {
        industries.angelic.mobrewind.client.particle.PhageParticles.spawn(entity, burst);
    }

    @Override
    public void bunfungusParticles(industries.angelic.mobrewind.common.entity.EntityBunfungus bunfungus) {
        industries.angelic.mobrewind.client.particle.BunfungusParticles.spawn(bunfungus);
    }

    @Override
    public void manedWolfStench(industries.angelic.mobrewind.common.entity.EntityManedWolf wolf) {
        industries.angelic.mobrewind.client.particle.SmellyParticles.spawn(wolf);
    }

    @Override
    public void smelly(net.minecraft.world.World world, double x, double y, double z, double motionX, double motionY,
        double motionZ) {
        industries.angelic.mobrewind.client.particle.SmellyParticles.spawnAt(world, x, y, z, motionX, motionY, motionZ);
    }

    @Override
    public void voidWormParticles(net.minecraft.entity.Entity entity, boolean burst) {
        industries.angelic.mobrewind.client.particle.VoidWormParticles.portal(entity, burst);
    }

    @Override
    public void carverParticles(net.minecraft.entity.player.EntityPlayer player, net.minecraft.util.Vec3 anchor,
        boolean start) {
        industries.angelic.mobrewind.client.particle.VoidWormParticles.carve(player, anchor, start);
    }

    @Override
    public void platypusParticles(industries.angelic.mobrewind.common.entity.EntityPlatypus p) {
        industries.angelic.mobrewind.client.particle.PlatypusParticles.spawn(p);
    }

    @Override
    public void showTransmutables(net.minecraft.item.ItemStack a, net.minecraft.item.ItemStack b,
        net.minecraft.item.ItemStack c) {
        industries.angelic.mobrewind.client.gui.GuiTransmutationTable.setResults(a, b, c);
    }

    @Override
    public Object clientGui(int id, net.minecraft.entity.player.EntityPlayer player, net.minecraft.world.World world,
        int x, int y, int z) {
        net.minecraft.tileentity.TileEntity tile = world.getTileEntity(x, y, z);
        if (id == industries.angelic.mobrewind.common.MobRewindGuiHandler.TRANSMUTATION_TABLE
            && tile instanceof industries.angelic.mobrewind.common.block.TileEntityTransmutationTable)
            return new industries.angelic.mobrewind.client.gui.GuiTransmutationTable(
                player.inventory,
                (industries.angelic.mobrewind.common.block.TileEntityTransmutationTable) tile);
        return null;
    }

    @Override
    public void applyLasso(int entityId, int ownerId) {
        net.minecraft.world.World world = Minecraft.getMinecraft().theWorld;
        net.minecraft.entity.Entity entity = world == null ? null : world.getEntityByID(entityId);
        if (entity != null) industries.angelic.mobrewind.common.event.Lassos.applyOnClient(entity, ownerId);
    }

    @Override
    public void applyRainbow(int entityId, int type) {
        net.minecraft.world.World world = Minecraft.getMinecraft().theWorld;
        net.minecraft.entity.Entity entity = world == null ? null : world.getEntityByID(entityId);
        if (entity != null) entity.getEntityData()
            .setInteger(industries.angelic.mobrewind.common.rainbow.Rainbows.TAG, type);
    }

    @Override
    public void spawnStaticSpark(double x, double y, double z, double mx, double my, double mz) {
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new industries.angelic.mobrewind.client.particle.StaticSparkFX(
                Minecraft.getMinecraft().theWorld,
                x,
                y,
                z,
                mx,
                my,
                mz));
    }

    @Override
    public void spawnInkParticle(double x, double y, double z, double mx, double my, double mz) {
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new industries.angelic.mobrewind.client.particle.InkFX(
                Minecraft.getMinecraft().theWorld,
                x,
                y,
                z,
                mx,
                my,
                mz));
    }

    @Override
    public void spawnHemolymphParticle(double x, double y, double z, double mx, double my, double mz) {
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new industries.angelic.mobrewind.client.particle.HemolymphFX(
                Minecraft.getMinecraft().theWorld,
                x,
                y,
                z,
                mx,
                my,
                mz));
    }

    @Override
    public void spawnGusterParticle(boolean spin, int variant, double x, double y, double z, double mx, double my,
        double mz) {
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new industries.angelic.mobrewind.client.particle.GusterSandFX(
                Minecraft.getMinecraft().theWorld,
                spin,
                variant,
                x,
                y,
                z,
                mx,
                my,
                mz));
    }

    @Override
    public void spawnSoulVultureParticle(boolean flame, double x, double y, double z, double mx, double my, double mz) {
        industries.angelic.mobrewind.client.particle.SoulVultureParticles.spawn(flame, x, y, z, mx, my, mz);
    }

    @Override
    public void spawnEndergradeParticle(double x, double y, double z, double mx, double my, double mz) {
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum")) EndergradeParticles.spawn(x, y, z, mx, my, mz);
        else Minecraft.getMinecraft().theWorld.spawnParticle("fireworksSpark", x, y, z, mx, my, mz);
    }

    private static final class EndergradeParticles {

        static void spawn(double x, double y, double z, double mx, double my, double mz) {
            net.minecraft.client.particle.EntityFX fx = new ganymedes01.etfuturum.client.particle.EndRodFX(
                Minecraft.getMinecraft().theWorld,
                x,
                y,
                z);
            fx.motionX = mx;
            fx.motionY = my;
            fx.motionZ = mz;
            Minecraft.getMinecraft().effectRenderer.addEffect(fx);
        }
    }

    @Override
    public void spawnHummingbirdNectarParticle(double x, double y, double z, double motionX, double motionY,
        double motionZ) {
        Minecraft.getMinecraft().effectRenderer
            .addEffect(new HummingbirdNectarFX(Minecraft.getMinecraft().theWorld, x, y, z, motionX, motionY, motionZ));
    }

    @Override
    public void spawnSunbirdFeatherParticle(double x, double y, double z, double motionX, double motionY,
        double motionZ) {
        Minecraft.getMinecraft().effectRenderer
            .addEffect(new SunbirdFeatherFX(Minecraft.getMinecraft().theWorld, x, y, z, motionX, motionY, motionZ));
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityColossoteus.class,
            new industries.angelic.mobrewind.client.render.RenderColossoteus());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityColossoteusSonar.class,
            new industries.angelic.mobrewind.client.render.RenderColossoteusSonar());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityColossoteusFossil.class,
            new industries.angelic.mobrewind.client.render.RenderColossoteusFossil());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityVoidWorm.class,
            new industries.angelic.mobrewind.client.render.RenderVoidWorm());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityVoidWormPart.class,
            new industries.angelic.mobrewind.client.render.RenderVoidWorm());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityVoidWormShot.class,
            new industries.angelic.mobrewind.client.render.RenderVoidWormShot());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityVoidPortal.class,
            new industries.angelic.mobrewind.client.render.RenderVoidPortal());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityVoidWormLoot.class,
            new net.minecraft.client.renderer.entity.RenderItem());
        industries.angelic.mobrewind.client.render.VoidWormEffigyRenderer effigy = new industries.angelic.mobrewind.client.render.VoidWormEffigyRenderer();
        RenderingRegistry.registerBlockHandler(effigy);
        industries.angelic.mobrewind.common.block.ModBlocks.VOID_WORM_EFFIGY.setRenderer(effigy.getRenderId());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
            industries.angelic.mobrewind.common.block.TileEntityVoidWormBeak.class,
            new industries.angelic.mobrewind.client.render.RenderVoidWormBeak());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            industries.angelic.mobrewind.common.item.ModItems.MYSTERIOUS_WORM,
            new industries.angelic.mobrewind.client.render.MysteriousWormRenderer());
        industries.angelic.mobrewind.client.render.ShatteredCarverRenderer shattered = new industries.angelic.mobrewind.client.render.ShatteredCarverRenderer();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(shattered);
        industries.angelic.mobrewind.client.AlexsArmorClient.register();
        industries.angelic.mobrewind.client.render.RenderVineLasso.register();
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityFart.class,
            new industries.angelic.mobrewind.client.render.RenderFart());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySquidGrapple.class,
            new industries.angelic.mobrewind.client.render.RenderSquidGrapple());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityTendonSegment.class,
            new industries.angelic.mobrewind.client.render.RenderTendonSegment());
        industries.angelic.mobrewind.client.VoidWormMusic.register();
        industries.angelic.mobrewind.client.ColossoteusCameraShake.register();
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            industries.angelic.mobrewind.common.item.ModItems.SHATTERED_DIMENSIONAL_CARVER,
            shattered);
        industries.angelic.mobrewind.client.particle.PhageParticles.register();
        industries.angelic.mobrewind.client.render.LeafcutterLeafColors.register();
        industries.angelic.mobrewind.client.particle.VoidWormParticles.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new industries.angelic.mobrewind.client.particle.TigerParticles());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new industries.angelic.mobrewind.client.particle.SmellyParticles());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new industries.angelic.mobrewind.client.particle.BunfungusParticles());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityTiger.class,
            new industries.angelic.mobrewind.client.render.RenderTiger());
        industries.angelic.mobrewind.client.EnderiophageClientQa.register();
        industries.angelic.mobrewind.client.FalconryClient.register();
        industries.angelic.mobrewind.client.BaldEagleClientQa.register();
        industries.angelic.mobrewind.client.TigerClientQa.register();
        industries.angelic.mobrewind.client.HawkClientQa.register();
        industries.angelic.mobrewind.client.VoidWormClientQa.register();
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityTarantulaHawk.class,
            new industries.angelic.mobrewind.client.render.RenderTarantulaHawk());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            industries.angelic.mobrewind.common.item.ModItems.FALCONRY_GLOVE,
            new industries.angelic.mobrewind.client.render.FalconryGloveRenderer());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityBaldEagle.class,
            new industries.angelic.mobrewind.client.render.RenderBaldEagle());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityEnderiophage.class,
            new industries.angelic.mobrewind.client.render.RenderEnderiophage());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityEnderiophageRocket.class,
            new net.minecraft.client.renderer.entity.RenderSnowball(
                industries.angelic.mobrewind.common.item.ModItems.ENDERIOPHAGE_ROCKET));
        industries.angelic.mobrewind.client.render.RenderTransmutationTable transmutationTable = new industries.angelic.mobrewind.client.render.RenderTransmutationTable();
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
            industries.angelic.mobrewind.common.block.TileEntityTransmutationTable.class,
            transmutationTable);
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            net.minecraft.item.Item
                .getItemFromBlock(industries.angelic.mobrewind.common.block.ModBlocks.TRANSMUTATION_TABLE),
            transmutationTable);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
            industries.angelic.mobrewind.common.block.TileEntityCapsid.class,
            new industries.angelic.mobrewind.client.render.RenderCapsid());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityEmu.class,
            new industries.angelic.mobrewind.client.render.RenderEmu());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityEmuEgg.class,
            new net.minecraft.client.renderer.entity.RenderSnowball(
                industries.angelic.mobrewind.common.item.ModItems.EMU_EGG));
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityStraddler.class,
            new industries.angelic.mobrewind.client.render.RenderStraddler());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityStradpole.class,
            new industries.angelic.mobrewind.client.render.RenderStradpole());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityGuster.class,
            new industries.angelic.mobrewind.client.render.RenderGuster());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityWarpedMosco.class,
            new industries.angelic.mobrewind.client.render.RenderWarpedMosco());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityHemolymph.class,
            new industries.angelic.mobrewind.client.render.RenderHemolymph());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            industries.angelic.mobrewind.common.item.ModItems.HEMOLYMPH_BLASTER,
            new industries.angelic.mobrewind.client.render.HemolymphBlasterRenderer());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityGust.class,
            new industries.angelic.mobrewind.client.render.RenderGust());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySandShot.class,
            new industries.angelic.mobrewind.client.render.RenderSandShot());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityMantisShrimp.class,
            new industries.angelic.mobrewind.client.render.RenderMantisShrimp());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityMungus.class,
            new industries.angelic.mobrewind.client.render.RenderMungus());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityAlligatorSnappingTurtle.class,
            new industries.angelic.mobrewind.client.render.RenderAlligatorSnappingTurtle());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCrow.class,
            new industries.angelic.mobrewind.client.render.RenderCrow());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySpectre.class,
            new industries.angelic.mobrewind.client.render.RenderSpectre());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySnowLeopard.class,
            new industries.angelic.mobrewind.client.render.RenderSnowLeopard());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySoulVulture.class,
            new industries.angelic.mobrewind.client.render.RenderSoulVulture());
        industries.angelic.mobrewind.client.particle.SoulVultureParticles.register();
        industries.angelic.mobrewind.client.particle.PlatypusParticles.register();
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityLeafcutterAnt.class,
            new industries.angelic.mobrewind.client.render.RenderLeafcutterAnt());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCachalotWhale.class,
            new industries.angelic.mobrewind.client.render.RenderCachalotWhale());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCachalotEcho.class,
            new industries.angelic.mobrewind.client.render.RenderCachalotEcho());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityKangaroo.class,
            new industries.angelic.mobrewind.client.render.RenderKangaroo());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityTasmanianDevil.class,
            new industries.angelic.mobrewind.client.render.RenderTasmanianDevil());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityDropBear.class,
            new industries.angelic.mobrewind.client.render.RenderDropBear());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityPlatypus.class,
            new industries.angelic.mobrewind.client.render.RenderPlatypus());
        industries.angelic.mobrewind.client.render.PlatypusEggRenderer platypusEgg = new industries.angelic.mobrewind.client.render.PlatypusEggRenderer();
        industries.angelic.mobrewind.common.block.ModBlocks.PLATYPUS_EGG.setEggRenderType(platypusEgg.getRenderId());
        RenderingRegistry.registerBlockHandler(platypusEgg);
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityShoebill.class,
            new industries.angelic.mobrewind.client.render.RenderShoebill());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityElephant.class,
            new industries.angelic.mobrewind.client.render.RenderElephant());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCockroach.class,
            new industries.angelic.mobrewind.client.render.RenderCockroach());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCockroachEgg.class,
            new net.minecraft.client.renderer.entity.RenderSnowball(
                industries.angelic.mobrewind.common.item.ModItems.COCKROACH_OOTHECA));
        industries.angelic.mobrewind.client.CockroachMusic.register();
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySeal.class,
            new industries.angelic.mobrewind.client.render.RenderSeal());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityRaccoon.class,
            new industries.angelic.mobrewind.client.render.RenderRaccoon());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityBlobfish.class,
            new industries.angelic.mobrewind.client.render.RenderBlobfish());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityMimicube.class,
            new industries.angelic.mobrewind.client.render.RenderMimicube());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            industries.angelic.mobrewind.common.item.ModItems.BLOOD_SPRAYER,
            new industries.angelic.mobrewind.client.render.BloodSprayerRenderer());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityMoose.class,
            new industries.angelic.mobrewind.client.render.RenderMoose());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityWarpedToad.class,
            new industries.angelic.mobrewind.client.render.RenderWarpedToad());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCaveCentipede.class,
            new industries.angelic.mobrewind.client.render.RenderCaveCentipede());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCapuchinMonkey.class,
            new industries.angelic.mobrewind.client.render.RenderCapuchinMonkey());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityTossedItem.class,
            new industries.angelic.mobrewind.client.render.RenderTossedItem());
        industries.angelic.mobrewind.client.render.BananaPeelRenderer peel = new industries.angelic.mobrewind.client.render.BananaPeelRenderer();
        RenderingRegistry.registerBlockHandler(peel);
        industries.angelic.mobrewind.common.block.ModBlocks.BANANA_PEEL.setRenderId(peel.getRenderId());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityKomodoDragon.class,
            new industries.angelic.mobrewind.client.render.RenderKomodoDragon());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityEndergrade.class,
            new industries.angelic.mobrewind.client.render.RenderEndergrade());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityHammerheadShark.class,
            new industries.angelic.mobrewind.client.render.RenderHammerheadShark());
        BoneSerpentStruggleInput.register();
        industries.angelic.mobrewind.client.StraddleboardInput.register();
        industries.angelic.mobrewind.client.StraddleboardClientQa.register();
        industries.angelic.mobrewind.client.ClingingClientQa.register();
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityStraddleboard.class,
            new industries.angelic.mobrewind.client.render.RenderStraddleboard());
        ClientRenderQa.register();
        industries.angelic.mobrewind.client.KangarooWindowClientQa.register();
        industries.angelic.mobrewind.client.CachalotClientQa.register();
        industries.angelic.mobrewind.client.BloodSprayerClientQa.register();
        industries.angelic.mobrewind.client.HemolymphClientQa.register();
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityLobster.class,
            new industries.angelic.mobrewind.client.render.RenderLobster());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySharkToothArrow.class,
            new industries.angelic.mobrewind.client.render.RenderSharkToothArrow());
        SunbirdFeatherFX.registerTextureHandler();
        RenderingRegistry.registerEntityRenderingHandler(EntityGrizzlyBear.class, new RenderGrizzlyBear());
        RenderingRegistry.registerEntityRenderingHandler(EntityRoadrunner.class, new RenderRoadrunner());
        RenderingRegistry.registerEntityRenderingHandler(EntityRattlesnake.class, new RenderRattlesnake());
        RenderingRegistry.registerEntityRenderingHandler(EntityBoneSerpent.class, new RenderBoneSerpent());
        RenderingRegistry.registerEntityRenderingHandler(EntityGazelle.class, new RenderGazelle());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityBananaSlug.class,
            new industries.angelic.mobrewind.client.render.RenderBananaSlug());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityLaviathan.class,
            new industries.angelic.mobrewind.client.render.RenderLaviathan());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityLaviathanSeat.class,
            new industries.angelic.mobrewind.client.render.RenderLaviathanSeat());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityFarseer.class,
            new industries.angelic.mobrewind.client.render.RenderFarseer());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityMurmur.class,
            new industries.angelic.mobrewind.client.render.RenderMurmur());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityMurmurHead.class,
            new industries.angelic.mobrewind.client.render.RenderMurmurHead());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySkreecher.class,
            new industries.angelic.mobrewind.client.render.RenderSkreecher());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCosmaw.class,
            new industries.angelic.mobrewind.client.render.RenderCosmaw());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityFlutter.class,
            new industries.angelic.mobrewind.client.render.RenderFlutter());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityPollenBall.class,
            new industries.angelic.mobrewind.client.render.RenderPollenBall());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCosmicCod.class,
            new industries.angelic.mobrewind.client.render.RenderCosmicCod());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityTerrapin.class,
            new industries.angelic.mobrewind.client.render.RenderTerrapin());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityMimicOctopus.class,
            new industries.angelic.mobrewind.client.render.RenderMimicOctopus());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityGiantSquid.class,
            new industries.angelic.mobrewind.client.render.RenderGiantSquid());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityDevilsHolePupfish.class,
            new industries.angelic.mobrewind.client.render.RenderDevilsHolePupfish());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCatfish.class,
            new industries.angelic.mobrewind.client.render.RenderCatfish());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityMudskipper.class,
            new industries.angelic.mobrewind.client.render.RenderMudskipper());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityMudBall.class,
            new industries.angelic.mobrewind.client.render.RenderMudBall());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityTriops.class,
            new industries.angelic.mobrewind.client.render.RenderTriops());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityFlyingFish.class,
            new industries.angelic.mobrewind.client.render.RenderFlyingFish());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityFrilledShark.class,
            new industries.angelic.mobrewind.client.render.RenderFrilledShark());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySkelewag.class,
            new industries.angelic.mobrewind.client.render.RenderSkelewag());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySeaBear.class,
            new industries.angelic.mobrewind.client.render.RenderSeaBear());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCombJelly.class,
            new industries.angelic.mobrewind.client.render.RenderCombJelly());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityPotoo.class,
            new industries.angelic.mobrewind.client.render.RenderPotoo());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityToucan.class,
            new industries.angelic.mobrewind.client.render.RenderToucan());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySeagull.class,
            new industries.angelic.mobrewind.client.render.RenderSeagull());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityBlueJay.class,
            new industries.angelic.mobrewind.client.render.RenderBlueJay());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new industries.angelic.mobrewind.client.render.BlueJaySongHighlight());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityUnderminer.class,
            new industries.angelic.mobrewind.client.render.RenderUnderminer());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new industries.angelic.mobrewind.client.render.RenderUnderminer.Cracks());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityAnaconda.class,
            new industries.angelic.mobrewind.client.render.RenderAnaconda());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityFroststalker.class,
            new industries.angelic.mobrewind.client.render.RenderFroststalker());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityIceShard.class,
            new industries.angelic.mobrewind.client.render.RenderIceShard());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityCaiman.class,
            new industries.angelic.mobrewind.client.render.RenderCaiman());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySkunk.class,
            new industries.angelic.mobrewind.client.render.RenderSkunk());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntitySugarGlider.class,
            new industries.angelic.mobrewind.client.render.RenderSugarGlider());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityRockyRoller.class,
            new industries.angelic.mobrewind.client.render.RenderRockyRoller());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityBison.class,
            new industries.angelic.mobrewind.client.render.RenderBison());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityTusklin.class,
            new industries.angelic.mobrewind.client.render.RenderTusklin());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityJerboa.class,
            new industries.angelic.mobrewind.client.render.RenderJerboa());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityBunfungus.class,
            new industries.angelic.mobrewind.client.render.RenderBunfungus());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityGeladaMonkey.class,
            new industries.angelic.mobrewind.client.render.RenderGeladaMonkey());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityAnteater.class,
            new industries.angelic.mobrewind.client.render.RenderAnteater());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityRhinoceros.class,
            new industries.angelic.mobrewind.client.render.RenderRhinoceros());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityManedWolf.class,
            new industries.angelic.mobrewind.client.render.RenderManedWolf());
        RenderingRegistry.registerEntityRenderingHandler(
            industries.angelic.mobrewind.common.entity.EntityRainFrog.class,
            new industries.angelic.mobrewind.client.render.RenderRainFrog());
        RenderingRegistry.registerEntityRenderingHandler(EntityCrocodile.class, new RenderCrocodile());
        RenderingRegistry.registerEntityRenderingHandler(EntityFly.class, new RenderFly());
        RenderingRegistry.registerEntityRenderingHandler(EntityHummingbird.class, new RenderHummingbird());
        RenderingRegistry.registerEntityRenderingHandler(EntityOrca.class, new RenderOrca());
        RenderingRegistry.registerEntityRenderingHandler(EntitySunbird.class, new RenderSunbird());
        RenderingRegistry.registerEntityRenderingHandler(EntityGorilla.class, new RenderGorilla());
        RenderingRegistry.registerEntityRenderingHandler(EntityCrimsonMosquito.class, new RenderCrimsonMosquito());
        RenderingRegistry.registerEntityRenderingHandler(EntityMosquitoSpit.class, new RenderMosquitoSpit());
        ReptileEggRenderer eggRenderer = new ReptileEggRenderer();
        ModBlocks.CROCODILE_EGG.setEggRenderType(eggRenderer.getRenderId());
        ModBlocks.CAIMAN_EGG.setEggRenderType(eggRenderer.getRenderId());
        ModBlocks.TERRAPIN_EGG.setEggRenderType(eggRenderer.getRenderId());
        RenderingRegistry.registerBlockHandler(eggRenderer);
        HummingbirdFeederRenderer feederRenderer = new HummingbirdFeederRenderer();
        ModBlocks.HUMMINGBIRD_FEEDER.setFeederRenderType(feederRenderer.getRenderId());
        RenderingRegistry.registerBlockHandler(feederRenderer);
    }
}
