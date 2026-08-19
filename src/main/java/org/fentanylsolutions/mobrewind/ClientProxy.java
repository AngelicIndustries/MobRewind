package org.fentanylsolutions.mobrewind;

import net.minecraft.client.Minecraft;

import org.fentanylsolutions.mobrewind.client.BoneSerpentStruggleInput;
import org.fentanylsolutions.mobrewind.client.particle.HummingbirdNectarFX;
import org.fentanylsolutions.mobrewind.client.particle.SunbirdFeatherFX;
import org.fentanylsolutions.mobrewind.client.render.CrocodileEggRenderer;
import org.fentanylsolutions.mobrewind.client.render.HummingbirdFeederRenderer;
import org.fentanylsolutions.mobrewind.client.render.RenderBoneSerpent;
import org.fentanylsolutions.mobrewind.client.render.RenderCrocodile;
import org.fentanylsolutions.mobrewind.client.render.RenderFly;
import org.fentanylsolutions.mobrewind.client.render.RenderGazelle;
import org.fentanylsolutions.mobrewind.client.render.RenderGorilla;
import org.fentanylsolutions.mobrewind.client.render.RenderGrizzlyBear;
import org.fentanylsolutions.mobrewind.client.render.RenderHummingbird;
import org.fentanylsolutions.mobrewind.client.render.RenderOrca;
import org.fentanylsolutions.mobrewind.client.render.RenderRoadrunner;
import org.fentanylsolutions.mobrewind.client.render.RenderSunbird;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;
import org.fentanylsolutions.mobrewind.common.entity.EntityFly;
import org.fentanylsolutions.mobrewind.common.entity.EntityGazelle;
import org.fentanylsolutions.mobrewind.common.entity.EntityGorilla;
import org.fentanylsolutions.mobrewind.common.entity.EntityGrizzlyBear;
import org.fentanylsolutions.mobrewind.common.entity.EntityHummingbird;
import org.fentanylsolutions.mobrewind.common.entity.EntityOrca;
import org.fentanylsolutions.mobrewind.common.entity.EntityRoadrunner;
import org.fentanylsolutions.mobrewind.common.entity.EntitySunbird;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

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
        BoneSerpentStruggleInput.register();
        SunbirdFeatherFX.registerTextureHandler();
        RenderingRegistry.registerEntityRenderingHandler(EntityGrizzlyBear.class, new RenderGrizzlyBear());
        RenderingRegistry.registerEntityRenderingHandler(EntityRoadrunner.class, new RenderRoadrunner());
        RenderingRegistry.registerEntityRenderingHandler(EntityBoneSerpent.class, new RenderBoneSerpent());
        RenderingRegistry.registerEntityRenderingHandler(EntityGazelle.class, new RenderGazelle());
        RenderingRegistry.registerEntityRenderingHandler(EntityCrocodile.class, new RenderCrocodile());
        RenderingRegistry.registerEntityRenderingHandler(EntityFly.class, new RenderFly());
        RenderingRegistry.registerEntityRenderingHandler(EntityHummingbird.class, new RenderHummingbird());
        RenderingRegistry.registerEntityRenderingHandler(EntityOrca.class, new RenderOrca());
        RenderingRegistry.registerEntityRenderingHandler(EntitySunbird.class, new RenderSunbird());
        RenderingRegistry.registerEntityRenderingHandler(EntityGorilla.class, new RenderGorilla());
        CrocodileEggRenderer eggRenderer = new CrocodileEggRenderer();
        ModBlocks.CROCODILE_EGG.setEggRenderType(eggRenderer.getRenderId());
        RenderingRegistry.registerBlockHandler(eggRenderer);
        HummingbirdFeederRenderer feederRenderer = new HummingbirdFeederRenderer();
        ModBlocks.HUMMINGBIRD_FEEDER.setFeederRenderType(feederRenderer.getRenderId());
        RenderingRegistry.registerBlockHandler(feederRenderer);
    }
}
