/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelCrocodile;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderCrocodile extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("crocodile_0.png");
    private static final ResourceLocation DESERT_TEXTURE = texture("crocodile_1.png");
    private static final ResourceLocation CROWN_TEXTURE = texture("crocodile_crown.png");

    public RenderCrocodile() {
        this(new ModelCrocodile());
    }

    private RenderCrocodile(ModelCrocodile model) {
        super(model, 0.8F);
        setRenderPassModel(model);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partialTicks);
        } finally {
            state.restore();
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTick) {
        GL11.glScalef(0.9F, 0.9F, 0.9F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ((EntityCrocodile) entity).isDesert() ? DESERT_TEXTURE : TEXTURE;
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partialTicks) {
        if (pass == 0 && ((EntityCrocodile) entity).isCrowned()) {
            bindTexture(CROWN_TEXTURE);
            configureCrownPass();
            return 1;
        }
        restoreCrownState();
        return -1;
    }

    private static void configureCrownPass() {
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(true);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static void restoreCrownState() {
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDepthMask(true);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(MobRewind.MODID, "textures/entity/" + name);
    }
}
