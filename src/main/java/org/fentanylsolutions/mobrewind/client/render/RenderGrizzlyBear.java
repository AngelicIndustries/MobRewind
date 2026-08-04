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
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelGrizzlyBear;
import org.fentanylsolutions.mobrewind.common.entity.EntityGrizzlyBear;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderGrizzlyBear extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("grizzly_bear.png");
    private static final ResourceLocation HONEY_TEXTURE = texture("grizzly_bear_honey.png");
    private static final ResourceLocation SNOW_TEXTURE = texture("grizzly_bear_snowy.png");

    private final ModelGrizzlyBear model;

    public RenderGrizzlyBear() {
        this(new ModelGrizzlyBear());
    }

    private RenderGrizzlyBear(ModelGrizzlyBear model) {
        super(model, 0.8F);
        this.model = model;
        setRenderPassModel(model);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        boolean polygonOffset = GL11.glIsEnabled(GL11.GL_POLYGON_OFFSET_FILL);
        float polygonOffsetFactor = GL11.glGetFloat(GL11.GL_POLYGON_OFFSET_FACTOR);
        float polygonOffsetUnits = GL11.glGetFloat(GL11.GL_POLYGON_OFFSET_UNITS);
        try {
            super.doRender(entity, x, y, z, yaw, partialTicks);
        } finally {
            GL11.glPolygonOffset(polygonOffsetFactor, polygonOffsetUnits);
            if (polygonOffset) GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            else GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
            state.restore();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partialTicks) {
        EntityGrizzlyBear bear = (EntityGrizzlyBear) entity;
        if (pass == 0 && bear.isHoneyed()) {
            bindTexture(HONEY_TEXTURE);
            configureOverlay(true);
            return 1;
        }
        if (pass == 1 && bear.isSnowy()) {
            bindTexture(SNOW_TEXTURE);
            configureOverlay(false);
            return 1;
        }
        restoreOverlayState();
        return -1;
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partialTicks) {
        ItemStack held = entity.getHeldItem();
        if (held == null) return;

        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            if (entity.isChild()) {
                GL11.glScalef(0.35F, 0.35F, 0.35F);
                GL11.glTranslatef(0, 2.75F, 0.125F);
            }
            model.rightArm.parentedPostRender(1 / 16F);
            GL11.glTranslatef(0.2F, 0.7F, -0.4F);
            GL11.glRotatef(10, 0, 1, 0);
            GL11.glRotatef(100, 1, 0, 0);
            if (entity.isChild()) GL11.glScalef(2.8F, 2.8F, 2.8F);
            // Modern item models apply a 0.5 ground-display transform. The 1.7
            // RenderItem path does not, which otherwise doubles and stretches flat food icons.
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            renderManager.itemRenderer.renderItem(entity, held, 0);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    private static void configureOverlay(boolean translucent) {
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(-1, -1);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(false);
        GL11.glColor4f(1, 1, 1, 1);
        if (translucent) {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        } else {
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
        }
    }

    private static void restoreOverlayState() {
        GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(MobRewind.MODID, "textures/entity/" + name);
    }
}
