/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelPlatypus;
import org.fentanylsolutions.mobrewind.common.entity.EntityPlatypus;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderPlatypus extends RenderLiving {

    private static final ResourceLocation NORMAL = texture("platypus"), PERRY = texture("platypus_perry"),
        FEDORA = texture("platypus_fedora");

    public RenderPlatypus() {
        super(new ModelPlatypus(), .45F);
        setRenderPassModel(mainModel);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ((EntityPlatypus) entity).isPerry() ? PERRY : NORMAL;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partial) {
        GL11.glScalef(.9F, .9F, .9F);
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partial) {
        EntityPlatypus p = (EntityPlatypus) entity;
        if (pass != 0 || !p.hasFedora() || p.isInvisible()) return -1;
        bindTexture(FEDORA);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
        GL11.glColor4f(1, 1, 1, 1);
        return 1;
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase entity, int pass, float partial) {
        // Native hurt/colour passes own their GL state; do not re-enable texturing here.
        return pass == 0 && ((EntityPlatypus) entity).hasFedora() && !entity.isInvisible() ? 1 : -1;
    }
}
