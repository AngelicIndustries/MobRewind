package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelSnowLeopard;
import org.fentanylsolutions.mobrewind.common.entity.EntitySnowLeopard;
import org.lwjgl.opengl.GL11;

public final class RenderSnowLeopard extends RenderLiving {

    private static final ResourceLocation NORMAL = new ResourceLocation("mobrewind:textures/entity/snow_leopard.png"),
        SLEEPING = new ResourceLocation("mobrewind:textures/entity/snow_leopard_sleeping.png");

    public RenderSnowLeopard() {
        super(new ModelSnowLeopard(), .4F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntitySnowLeopard) e).isSleeping() ? SLEEPING : NORMAL;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.9F, .9F, .9F);
    }
}
