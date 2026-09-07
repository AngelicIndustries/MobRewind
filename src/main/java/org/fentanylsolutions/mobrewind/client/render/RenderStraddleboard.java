/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelStraddleboard;
import org.fentanylsolutions.mobrewind.common.entity.EntityStraddleboard;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

public final class RenderStraddleboard extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/straddleboard.png");
    private static final ResourceLocation OVERLAY = new ResourceLocation(
        "mobrewind:textures/entity/straddleboard_overlay.png");
    private final ModelStraddleboard model = new ModelStraddleboard();

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityStraddleboard b = (EntityStraddleboard) entity;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glRotatef(
                -(b.prevRotationYaw + MathHelper.wrapAngleTo180_float(b.rotationYaw - b.prevRotationYaw) * partial),
                0,
                1,
                0);
            GL11.glRotatef(b.prevRotationPitch + (b.rotationPitch - b.prevRotationPitch) * partial, 1, 0, 0);
            float roll = b.prevBoardRot + (b.getBoardRot() - b.prevBoardRot) * partial;
            GL11.glRotatef(roll, 0, 0, 1);
            GL11.glRotatef(180, 1, 0, 0);
            GL11.glTranslatef(0, -1.5F - Math.abs(roll * .007F) - (b.riddenByEntity == null ? .25F : 0), 0);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            model.animateBoard(b, b.ticksExisted + partial);
            int color = b.getColor();
            bindTexture(OVERLAY);
            GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
            model.render(b, 0, 0, 0, 0, 0, 1 / 16F);
            bindTexture(TEXTURE);
            GL11.glColor4f(1, 1, 1, 1);
            model.render(b, 0, 0, 0, 0, 0, 1 / 16F);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}
