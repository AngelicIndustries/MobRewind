package org.fentanylsolutions.mobrewind;

import org.fentanylsolutions.mobrewind.client.BoneSerpentStruggleInput;
import org.fentanylsolutions.mobrewind.client.render.CrocodileEggRenderer;
import org.fentanylsolutions.mobrewind.client.render.RenderBoneSerpent;
import org.fentanylsolutions.mobrewind.client.render.RenderCrocodile;
import org.fentanylsolutions.mobrewind.client.render.RenderFly;
import org.fentanylsolutions.mobrewind.client.render.RenderGazelle;
import org.fentanylsolutions.mobrewind.client.render.RenderGrizzlyBear;
import org.fentanylsolutions.mobrewind.client.render.RenderRoadrunner;
import org.fentanylsolutions.mobrewind.common.block.ModBlocks;
import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;
import org.fentanylsolutions.mobrewind.common.entity.EntityFly;
import org.fentanylsolutions.mobrewind.common.entity.EntityGazelle;
import org.fentanylsolutions.mobrewind.common.entity.EntityGrizzlyBear;
import org.fentanylsolutions.mobrewind.common.entity.EntityRoadrunner;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        BoneSerpentStruggleInput.register();
        RenderingRegistry.registerEntityRenderingHandler(EntityGrizzlyBear.class, new RenderGrizzlyBear());
        RenderingRegistry.registerEntityRenderingHandler(EntityRoadrunner.class, new RenderRoadrunner());
        RenderingRegistry.registerEntityRenderingHandler(EntityBoneSerpent.class, new RenderBoneSerpent());
        RenderingRegistry.registerEntityRenderingHandler(EntityGazelle.class, new RenderGazelle());
        RenderingRegistry.registerEntityRenderingHandler(EntityCrocodile.class, new RenderCrocodile());
        RenderingRegistry.registerEntityRenderingHandler(EntityFly.class, new RenderFly());
        CrocodileEggRenderer eggRenderer = new CrocodileEggRenderer();
        ModBlocks.CROCODILE_EGG.setEggRenderType(eggRenderer.getRenderId());
        RenderingRegistry.registerBlockHandler(eggRenderer);
    }
}
