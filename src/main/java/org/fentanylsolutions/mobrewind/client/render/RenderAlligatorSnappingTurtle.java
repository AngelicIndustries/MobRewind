/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelAlligatorSnappingTurtle;
import org.fentanylsolutions.mobrewind.common.entity.EntityAlligatorSnappingTurtle;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

public final class RenderAlligatorSnappingTurtle extends RenderLiving {

    private static final ResourceLocation BASE = new ResourceLocation(
        "mobrewind:textures/entity/alligator_snapping_turtle.png");
    private static final ResourceLocation MOSS = new ResourceLocation(
        "mobrewind:textures/entity/alligator_snapping_turtle_moss.png");

    public RenderAlligatorSnappingTurtle() {
        super(new ModelAlligatorSnappingTurtle(), .75F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return BASE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        float scale = ((EntityAlligatorSnappingTurtle) e).getTurtleScale();
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }

    @Override
    protected void renderModel(EntityLivingBase e, float limb, float amount, float age, float yaw, float pitch,
        float scale) {
        super.renderModel(e, limb, amount, age, yaw, pitch, scale);
        int moss = ((EntityAlligatorSnappingTurtle) e).getMoss();
        if (moss <= 0 || e.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            bindTexture(MOSS);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glColor4f(1, 1, 1, Math.min(1, moss * .15F));
            mainModel.render(e, limb, amount, age, yaw, pitch, scale);
        } finally {
            state.restore();
        }
    }
}
