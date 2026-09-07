/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

/** Source arrow-like cross and end cap, not a mosquito spit cube. */
public final class RenderHemolymph extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/hemolymph.png");

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        // The modern projectile integrates client motion; legacy tracker interpolation starts at the muzzle.
        // Do not draw the owner's nearly one-block-long cross through the first-person near plane.
        if (mc.thePlayer != null && mc.gameSettings.thirdPersonView == 0
            && ((org.fentanylsolutions.mobrewind.common.entity.EntityHemolymph) e).getShooter() == mc.thePlayer
            && e.getDistanceSq(
                mc.thePlayer.posX,
                mc.thePlayer.boundingBox.minY + mc.thePlayer.getEyeHeight(),
                mc.thePlayer.posZ) < 1)
            return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glRotatef(
                e.prevRotationYaw + MathHelper.wrapAngleTo180_float(e.rotationYaw - e.prevRotationYaw) * partial - 90,
                0,
                1,
                0);
            GL11.glRotatef(e.prevRotationPitch + (e.rotationPitch - e.prevRotationPitch) * partial, 0, 0, 1);
            GL11.glRotatef(45, 1, 0, 0);
            GL11.glScalef(.05625F, .05625F, .05625F);
            GL11.glTranslatef(-4, 0, 0);
            bindTexture(TEXTURE);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glColor4f(1, 1, 1, 1);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setNormal(-1, 0, 0);
            t.addVertexWithUV(-7, -2, -2, 0, .15625);
            t.addVertexWithUV(-7, -2, 2, .15625, .15625);
            t.addVertexWithUV(-7, 2, 2, .15625, .3125);
            t.addVertexWithUV(-7, 2, -2, 0, .3125);
            t.setNormal(1, 0, 0);
            t.addVertexWithUV(-7, 2, -2, 0, .15625);
            t.addVertexWithUV(-7, 2, 2, .15625, .15625);
            t.addVertexWithUV(-7, -2, 2, .15625, .3125);
            t.addVertexWithUV(-7, -2, -2, 0, .3125);
            t.draw();
            for (int i = 0; i < 4; i++) {
                GL11.glRotatef(90, 1, 0, 0);
                t.startDrawingQuads();
                t.setNormal(0, 1, 0);
                t.addVertexWithUV(-8, -2, 0, 0, 0);
                t.addVertexWithUV(8, -2, 0, .5, 0);
                t.addVertexWithUV(8, 2, 0, .5, .15625);
                t.addVertexWithUV(-8, 2, 0, 0, .15625);
                t.draw();
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}
