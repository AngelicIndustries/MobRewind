/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelTarantulaHawk;
import org.fentanylsolutions.mobrewind.client.model.ModelTarantulaHawkBaby;
import org.fentanylsolutions.mobrewind.common.entity.EntityTarantulaHawk;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

public final class RenderTarantulaHawk extends RenderLiving {

    private static final ResourceLocation NORMAL = texture("tarantula_hawk"), ANGRY = texture("tarantula_hawk_angry"),
        NETHER = texture("tarantula_hawk_nether"), NETHER_ANGRY = texture("tarantula_hawk_nether_angry"),
        BABY = texture("tarantula_hawk_baby");
    private final ModelTarantulaHawk adult = new ModelTarantulaHawk();
    private final ModelTarantulaHawkBaby grub = new ModelTarantulaHawkBaby();

    public RenderTarantulaHawk() {
        super(new ModelTarantulaHawk(), .5F);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/tarantula_hawk/" + name + ".png");
    }

    protected ResourceLocation getEntityTexture(Entity e) {
        EntityTarantulaHawk a = (EntityTarantulaHawk) e;
        return a.isChild() ? BABY : a.isNether() ? a.isAngry() ? NETHER_ANGRY : NETHER : a.isAngry() ? ANGRY : NORMAL;
    }

    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        mainModel = e.isChild() ? grub : adult;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }

    protected void preRenderCallback(EntityLivingBase e, float partial) {
        EntityTarantulaHawk a = (EntityTarantulaHawk) e;
        if (!a.isChild()) {
            GL11.glScalef(.9F, .9F, .9F);
            GL11.glRotatef((a.prevDragProgress + (a.dragProgress - a.prevDragProgress) * partial) * 36, 0, 1, 0);
        }
    }

    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float partial) {
        if (((EntityTarantulaHawk) e).isScared()) yaw += (float) Math.cos(e.ticksExisted * 3.25) * Math.PI * .4F;
        super.rotateCorpse(e, age, yaw, partial);
    }
}
