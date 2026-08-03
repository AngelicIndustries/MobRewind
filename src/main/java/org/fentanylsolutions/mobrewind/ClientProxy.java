package org.fentanylsolutions.mobrewind;

import org.fentanylsolutions.mobrewind.client.render.RenderGrizzlyBear;
import org.fentanylsolutions.mobrewind.common.entity.EntityGrizzlyBear;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        RenderingRegistry.registerEntityRenderingHandler(EntityGrizzlyBear.class, new RenderGrizzlyBear());
    }
}
