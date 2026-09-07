/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelGuster;
import org.fentanylsolutions.mobrewind.common.entity.EntityGust;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

public final class RenderGust extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/guster.png");
    private final ModelGuster model = new ModelGuster();

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y + .5, z);
            GL11.glRotatef(180, 1, 0, 0);
            GL11.glRotatef(
                e.prevRotationYaw + MathHelper.wrapAngleTo180_float(e.rotationYaw - e.prevRotationYaw) * partial - 90,
                0,
                1,
                0);
            GL11.glScalef(.5F, .5F, .5F);
            bindTexture(TEXTURE);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .01F);
            GL11.glColor4f(1, 1, 1, 1);
            model.animateGust((EntityGust) e, 0, 0, e.ticksExisted + partial);
            model.hideEyes();
            model.root.render(1 / 16F);
        } finally {
            model.showEyes();
            GL11.glPopMatrix();
            state.restore();
        }
    }
}
