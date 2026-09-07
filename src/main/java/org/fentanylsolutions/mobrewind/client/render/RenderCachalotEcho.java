/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.common.entity.EntityCachalotEcho;
import org.lwjgl.opengl.GL11;

public final class RenderCachalotEcho extends Render {

    private static final ResourceLocation[] NORMAL = new ResourceLocation[4], GREEN = new ResourceLocation[4];
    static {
        for (int i = 0; i < 4; i++) {
            NORMAL[i] = new ResourceLocation("mobrewind:textures/entity/cachalot/whale_echo_" + i + ".png");
            GREEN[i] = new ResourceLocation("mobrewind:textures/entity/cachalot/whale_echo_" + i + "_green.png");
        }
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityCachalotEcho echo = (EntityCachalotEcho) entity;
        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y + .25, z);
            GL11.glRotatef(
                echo.prevRotationYaw
                    + net.minecraft.util.MathHelper.wrapAngleTo180_float(echo.rotationYaw - echo.prevRotationYaw)
                        * partial
                    - 90,
                0,
                1,
                0);
            GL11.glRotatef(echo.prevRotationPitch + (echo.rotationPitch - echo.prevRotationPitch) * partial, 1, 0, 0);
            GL11.glTranslated(0, 0, .4);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glColor4f(1, 1, 1, 1);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            int arcs = Math.max(1, Math.min(4, echo.getEchoAge() / 5));
            for (int i = 0; i < arcs; i++) {
                int age = (i + 1) * 5, index = echo.isFasterAnimation() ? (age < 3 ? 0 : age < 6 ? 1 : age < 9 ? 2 : 3)
                    : (age < 5 ? 0 : age < 10 ? 1 : age < 15 ? 2 : 3);
                bindTexture(echo.isFasterAnimation() && echo.isGreen() ? GREEN[index] : NORMAL[index]);
                Tessellator t = Tessellator.instance;
                t.startDrawingQuads();
                t.setNormal(1, 1, 0);
                t.addVertexWithUV(-1, 0, -1 - i * .5, 0, 0);
                t.addVertexWithUV(-1, 0, 1 - i * .5, 0, 1);
                t.addVertexWithUV(1, 0, 1 - i * .5, 1, 1);
                t.addVertexWithUV(1, 0, -1 - i * .5, 1, 0);
                t.draw();
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return NORMAL[0];
    }
}
