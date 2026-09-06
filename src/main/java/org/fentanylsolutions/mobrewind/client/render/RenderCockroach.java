/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelCockroach;
import org.fentanylsolutions.mobrewind.client.model.ModelSombrero;
import org.fentanylsolutions.mobrewind.common.entity.EntityCockroach;
import org.fentanylsolutions.mobrewind.common.item.ModItems;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderCockroach extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/cockroach.png"),
        HAT = new ResourceLocation("mobrewind:textures/armor/sombrero.png");
    private final ModelCockroach model;
    private final ModelSombrero sombrero = new ModelSombrero(false);

    public RenderCockroach() {
        super(new ModelCockroach(), .3F);
        model = (ModelCockroach) mainModel;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partial) {
        GL11.glScalef(.85F, .85F, .85F);
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partial) {
        EntityCockroach r = (EntityCockroach) entity;
        if (!r.hasMaracas() || r.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_CULL_FACE);
            if (r.isChild()) {
                GL11.glScalef(.65F, .65F, .65F);
                GL11.glTranslatef(0, .815F, .125F);
            }
            AdvancedModelBox[] hands = { model.right_leg_front, model.left_leg_front, model.right_leg_mid,
                model.left_leg_mid };
            for (int i = 0; i < 4; i++) {
                GL11.glPushMatrix();
                try {
                    hands[i].parentedPostRender(1 / 16F);
                    boolean right = i % 2 == 0;
                    GL11.glTranslatef((right ? -1 : 1) * (i < 2 ? .25F : .35F), 0, 0);
                    GL11.glScalef(1.4F, 1.4F, 1.4F);
                    GL11.glRotatef(right ? -90 : 90, 1, 0, 0);
                    GL11.glRotatef(right ? 60 : -120, 0, 0, 1);
                    // Modern GROUND transform followed by inverse of the ordinary legacy equipped-icon bias.
                    GL11.glTranslatef(0, .125F, 0);
                    GL11.glScalef(.5F, .5F, .5F);
                    GL11.glTranslatef(.4375F, -.4375F, .03125F);
                    GL11.glRotatef(25, 0, 0, 1);
                    GL11.glRotatef(-50, 0, 1, 0);
                    GL11.glScalef(2 / 3F, 2 / 3F, 2 / 3F);
                    GL11.glTranslatef(0, .3F, 0);
                    GL11.glColor4f(1, 1, 1, 1);
                    renderManager.itemRenderer.renderItem(r, new ItemStack(ModItems.MARACA), 0);
                } finally {
                    GL11.glPopMatrix();
                }
            }
            if (!r.isHeadless()) {
                GL11.glPushMatrix();
                try {
                    model.head.parentedPostRender(1 / 16F);
                    GL11.glTranslatef(0, -.4F, -.01F);
                    float dance = r.prevDanceProgress + (r.danceProgress - r.prevDanceProgress) * partial;
                    GL11.glTranslatef(0, dance * .045F, dance * -.09F);
                    GL11.glScalef(.8F, .8F, .8F);
                    GL11.glRotatef(12 * dance, 1, 0, 0);
                    // The source's standalone HumanoidModel defaults young=true: AgeableListModel scales
                    // its head by1.5/2 and then translates by16/16. Omitting this leaves the hat floating.
                    GL11.glScalef(.75F, .75F, .75F);
                    GL11.glTranslatef(0, 1, 0);
                    bindTexture(HAT);
                    GL11.glColor4f(1, 1, 1, 1);
                    sombrero.crown.render(1 / 16F);
                    sombrero.brim.render(1 / 16F);
                } finally {
                    GL11.glPopMatrix();
                }
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}
