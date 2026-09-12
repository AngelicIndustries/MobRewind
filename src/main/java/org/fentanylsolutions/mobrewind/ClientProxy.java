package org.fentanylsolutions.mobrewind;

import net.minecraft.client.Minecraft;

import org.fentanylsolutions.mobrewind.client.BoneSerpentStruggleInput;
import org.fentanylsolutions.mobrewind.client.ClientRenderQa;
import org.fentanylsolutions.mobrewind.client.particle.HummingbirdNectarFX;
import org.fentanylsolutions.mobrewind.client.particle.SunbirdFeatherFX;
import org.fentanylsolutions.mobrewind.client.render.CrocodileEggRenderer;
import org.fentanylsolutions.mobrewind.client.render.HummingbirdFeederRenderer;
import org.fentanylsolutions.mobrewind.client.render.RenderBoneSerpent;
import org.fentanylsolutions.mobrewind.client.render.RenderCrimsonMosquito;
import org.fentanylsolutions.mobrewind.client.render.RenderCrocodile;
import org.fentanylsolutions.mobrewind.client.render.RenderFly;
import org.fentanylsolutions.mobrewind.client.render.RenderGazelle;
import org.fentanylsolutions.mobrewind.client.render.RenderGorilla;
import org.fentanylsolutions.mobrewind.client.render.RenderGrizzlyBear;
import org.fentanylsolutions.mobrewind.client.render.RenderHummingbird;
import org.fentanylsolutions.mobrewind.client.render.RenderMosquitoSpit;
import org.fentanylsolutions.mobrewind.client.render.RenderOrca;
import org.fentanylsolutions.mobrewind.client.render.RenderRattlesnake;
import org.fentanylsolutions.mobrewind.client.render.RenderRoadrunner;
import org.fentanylsolutions.mobrewind.client.render.RenderSunbird;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrimsonMosquito;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;
import org.fentanylsolutions.mobrewind.common.entity.EntityFly;
import org.fentanylsolutions.mobrewind.common.entity.EntityGazelle;
import org.fentanylsolutions.mobrewind.common.entity.EntityGorilla;
import org.fentanylsolutions.mobrewind.common.entity.EntityGrizzlyBear;
import org.fentanylsolutions.mobrewind.common.entity.EntityHummingbird;
import org.fentanylsolutions.mobrewind.common.entity.EntityMosquitoSpit;
import org.fentanylsolutions.mobrewind.common.entity.EntityOrca;
import org.fentanylsolutions.mobrewind.common.entity.EntityRattlesnake;
import org.fentanylsolutions.mobrewind.common.entity.EntityRoadrunner;
import org.fentanylsolutions.mobrewind.common.entity.EntitySunbird;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void spawnTigerShock(net.minecraft.entity.Entity entity) {
        org.fentanylsolutions.mobrewind.client.particle.TigerParticles.spawn(entity);
    }

    public void phageParticles(net.minecraft.entity.Entity entity, boolean burst) {
        org.fentanylsolutions.mobrewind.client.particle.PhageParticles.spawn(entity, burst);
    }

    @Override
    public void voidWormParticles(net.minecraft.entity.Entity entity, boolean burst) {
        org.fentanylsolutions.mobrewind.client.particle.VoidWormParticles.portal(entity, burst);
    }

    @Override
    public void carverParticles(net.minecraft.entity.player.EntityPlayer player, net.minecraft.util.Vec3 anchor,
        boolean start) {
        org.fentanylsolutions.mobrewind.client.particle.VoidWormParticles.carve(player, anchor, start);
    }

    @Override
    public void platypusParticles(org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus p) {
        org.fentanylsolutions.mobrewind.client.particle.PlatypusParticles.spawn(p);
    }

    @Override
    public void spawnHemolymphParticle(double x, double y, double z, double mx, double my, double mz) {
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new org.fentanylsolutions.mobrewind.client.particle.HemolymphFX(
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
            new org.fentanylsolutions.mobrewind.client.particle.GusterSandFX(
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
        org.fentanylsolutions.mobrewind.client.particle.SoulVultureParticles.spawn(flame, x, y, z, mx, my, mz);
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
            org.fentanylsolutions.mobrewind.common.entity.EntityColossoteus.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderColossoteus());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityColossoteusSonar.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderColossoteusSonar());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityColossoteusFossil.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderColossoteusFossil());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityVoidWorm.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderVoidWorm());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityVoidWormPart.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderVoidWorm());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityVoidWormShot.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderVoidWormShot());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityVoidPortal.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderVoidPortal());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityVoidWormLoot.class,
            new net.minecraft.client.renderer.entity.RenderItem());
        org.fentanylsolutions.mobrewind.client.render.VoidWormEffigyRenderer effigy = new org.fentanylsolutions.mobrewind.client.render.VoidWormEffigyRenderer();
        RenderingRegistry.registerBlockHandler(effigy);
        org.fentanylsolutions.mobrewind.common.block.ModBlocks.VOID_WORM_EFFIGY.setRenderer(effigy.getRenderId());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
            org.fentanylsolutions.mobrewind.common.block.TileEntityVoidWormBeak.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderVoidWormBeak());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            org.fentanylsolutions.mobrewind.common.item.ModItems.MYSTERIOUS_WORM,
            new org.fentanylsolutions.mobrewind.client.render.MysteriousWormRenderer());
        org.fentanylsolutions.mobrewind.client.render.ShatteredCarverRenderer shattered = new org.fentanylsolutions.mobrewind.client.render.ShatteredCarverRenderer();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(shattered);
        org.fentanylsolutions.mobrewind.client.VoidWormMusic.register();
        org.fentanylsolutions.mobrewind.client.ColossoteusCameraShake.register();
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            org.fentanylsolutions.mobrewind.common.item.ModItems.SHATTERED_DIMENSIONAL_CARVER,
            shattered);
        org.fentanylsolutions.mobrewind.client.particle.PhageParticles.register();
        org.fentanylsolutions.mobrewind.client.render.LeafcutterLeafColors.register();
        org.fentanylsolutions.mobrewind.client.particle.VoidWormParticles.register();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS
            .register(new org.fentanylsolutions.mobrewind.client.particle.TigerParticles());
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityTiger.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderTiger());
        org.fentanylsolutions.mobrewind.client.EnderiophageClientQa.register();
        org.fentanylsolutions.mobrewind.client.FalconryClient.register();
        org.fentanylsolutions.mobrewind.client.BaldEagleClientQa.register();
        org.fentanylsolutions.mobrewind.client.TigerClientQa.register();
        org.fentanylsolutions.mobrewind.client.HawkClientQa.register();
        org.fentanylsolutions.mobrewind.client.VoidWormClientQa.register();
        cpw.mods.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderTarantulaHawk());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            org.fentanylsolutions.mobrewind.common.item.ModItems.FALCONRY_GLOVE,
            new org.fentanylsolutions.mobrewind.client.render.FalconryGloveRenderer());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderBaldEagle());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderEnderiophage());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophageRocket.class,
            new net.minecraft.client.renderer.entity.RenderSnowball(
                org.fentanylsolutions.mobrewind.common.item.ModItems.ENDERIOPHAGE_ROCKET));
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(
            org.fentanylsolutions.mobrewind.common.block.TileEntityCapsid.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderCapsid());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityEmu.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderEmu());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityEmuEgg.class,
            new net.minecraft.client.renderer.entity.RenderSnowball(
                org.fentanylsolutions.mobrewind.common.item.ModItems.EMU_EGG));
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityStraddler.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderStraddler());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityStradpole.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderStradpole());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityGuster.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderGuster());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityWarpedMosco.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderWarpedMosco());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityHemolymph.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderHemolymph());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            org.fentanylsolutions.mobrewind.common.item.ModItems.HEMOLYMPH_BLASTER,
            new org.fentanylsolutions.mobrewind.client.render.HemolymphBlasterRenderer());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityGust.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderGust());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntitySandShot.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderSandShot());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityMantisShrimp.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderMantisShrimp());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityMungus.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderMungus());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderAlligatorSnappingTurtle());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityCrow.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderCrow());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntitySpectre.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderSpectre());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntitySnowLeopard.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderSnowLeopard());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntitySoulVulture.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderSoulVulture());
        org.fentanylsolutions.mobrewind.client.particle.SoulVultureParticles.register();
        org.fentanylsolutions.mobrewind.client.particle.PlatypusParticles.register();
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityLeafcutterAnt.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderLeafcutterAnt());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderCachalotWhale());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityCachalotEcho.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderCachalotEcho());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderKangaroo());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityTasmanianDevil.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderTasmanianDevil());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityDropBear.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderDropBear());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderPlatypus());
        org.fentanylsolutions.mobrewind.client.render.PlatypusEggRenderer platypusEgg = new org.fentanylsolutions.mobrewind.client.render.PlatypusEggRenderer();
        org.fentanylsolutions.mobrewind.common.block.ModBlocks.PLATYPUS_EGG.setEggRenderType(platypusEgg.getRenderId());
        RenderingRegistry.registerBlockHandler(platypusEgg);
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityShoebill.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderShoebill());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityElephant.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderElephant());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityCockroach.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderCockroach());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityCockroachEgg.class,
            new net.minecraft.client.renderer.entity.RenderSnowball(
                org.fentanylsolutions.mobrewind.common.item.ModItems.COCKROACH_OOTHECA));
        org.fentanylsolutions.mobrewind.client.CockroachMusic.register();
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntitySeal.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderSeal());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityRaccoon.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderRaccoon());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderBlobfish());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityMimicube.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderMimicube());
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(
            org.fentanylsolutions.mobrewind.common.item.ModItems.BLOOD_SPRAYER,
            new org.fentanylsolutions.mobrewind.client.render.BloodSprayerRenderer());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityMoose.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderMoose());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityWarpedToad.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderWarpedToad());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityCaveCentipede.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderCaveCentipede());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityCapuchinMonkey.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderCapuchinMonkey());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityTossedItem.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderTossedItem());
        org.fentanylsolutions.mobrewind.client.render.BananaPeelRenderer peel = new org.fentanylsolutions.mobrewind.client.render.BananaPeelRenderer();
        RenderingRegistry.registerBlockHandler(peel);
        org.fentanylsolutions.mobrewind.common.block.ModBlocks.BANANA_PEEL.setRenderId(peel.getRenderId());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityKomodoDragon.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderKomodoDragon());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityEndergrade.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderEndergrade());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityHammerheadShark.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderHammerheadShark());
        BoneSerpentStruggleInput.register();
        org.fentanylsolutions.mobrewind.client.StraddleboardInput.register();
        org.fentanylsolutions.mobrewind.client.StraddleboardClientQa.register();
        org.fentanylsolutions.mobrewind.client.ClingingClientQa.register();
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityStraddleboard.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderStraddleboard());
        ClientRenderQa.register();
        org.fentanylsolutions.mobrewind.client.KangarooWindowClientQa.register();
        org.fentanylsolutions.mobrewind.client.CachalotClientQa.register();
        org.fentanylsolutions.mobrewind.client.BloodSprayerClientQa.register();
        org.fentanylsolutions.mobrewind.client.HemolymphClientQa.register();
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntityLobster.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderLobster());
        RenderingRegistry.registerEntityRenderingHandler(
            org.fentanylsolutions.mobrewind.common.entity.EntitySharkToothArrow.class,
            new org.fentanylsolutions.mobrewind.client.render.RenderSharkToothArrow());
        SunbirdFeatherFX.registerTextureHandler();
        RenderingRegistry.registerEntityRenderingHandler(EntityGrizzlyBear.class, new RenderGrizzlyBear());
        RenderingRegistry.registerEntityRenderingHandler(EntityRoadrunner.class, new RenderRoadrunner());
        RenderingRegistry.registerEntityRenderingHandler(EntityRattlesnake.class, new RenderRattlesnake());
        RenderingRegistry.registerEntityRenderingHandler(EntityBoneSerpent.class, new RenderBoneSerpent());
        RenderingRegistry.registerEntityRenderingHandler(EntityGazelle.class, new RenderGazelle());
        RenderingRegistry.registerEntityRenderingHandler(EntityCrocodile.class, new RenderCrocodile());
        RenderingRegistry.registerEntityRenderingHandler(EntityFly.class, new RenderFly());
        RenderingRegistry.registerEntityRenderingHandler(EntityHummingbird.class, new RenderHummingbird());
        RenderingRegistry.registerEntityRenderingHandler(EntityOrca.class, new RenderOrca());
        RenderingRegistry.registerEntityRenderingHandler(EntitySunbird.class, new RenderSunbird());
        RenderingRegistry.registerEntityRenderingHandler(EntityGorilla.class, new RenderGorilla());
        RenderingRegistry.registerEntityRenderingHandler(EntityCrimsonMosquito.class, new RenderCrimsonMosquito());
        RenderingRegistry.registerEntityRenderingHandler(EntityMosquitoSpit.class, new RenderMosquitoSpit());
        CrocodileEggRenderer eggRenderer = new CrocodileEggRenderer();
        ModBlocks.CROCODILE_EGG.setEggRenderType(eggRenderer.getRenderId());
        RenderingRegistry.registerBlockHandler(eggRenderer);
        HummingbirdFeederRenderer feederRenderer = new HummingbirdFeederRenderer();
        ModBlocks.HUMMINGBIRD_FEEDER.setFeederRenderType(feederRenderer.getRenderId());
        RenderingRegistry.registerBlockHandler(feederRenderer);
    }
}
