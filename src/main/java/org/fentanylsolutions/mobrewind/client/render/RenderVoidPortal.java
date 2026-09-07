/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.common.entity.EntityVoidPortal;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

public final class RenderVoidPortal extends Render {

    private static final ResourceLocation[][] IDLE = new ResourceLocation[2][3], GROW = new ResourceLocation[2][10];
    static {
        for (int layer = 0; layer < 2; layer++) {
            String path = "mobrewind:textures/entity/void_worm/portal/" + (layer == 1 ? "shattered/" : "");
            for (int i = 0; i < 3; i++) IDLE[layer][i] = new ResourceLocation(path + "portal_idle_" + i + ".png");
            for (int i = 0; i < 10; i++) GROW[layer][i] = new ResourceLocation(path + "portal_grow_" + i + ".png");
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return texture((EntityVoidPortal) e, false);
    }

    private ResourceLocation texture(EntityVoidPortal e, boolean shattered) {
        int layer = shattered ? 1 : 0;
        int progress = Math.min(e.getPortalAge(), e.getLifespan());
        return progress < 20 ? GROW[layer][Math.max(0, Math.min(9, progress / 2))]
            : IDLE[layer][e.getPortalAge() % 9 / 3];
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityVoidPortal portal = (EntityVoidPortal) entity;
        if (!portal.isPublished()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            RenderVoidWormBeak.orient(portal.getAttachmentFacing());
            GL11.glTranslated(.5, 0, .5);
            GL11.glScalef(2, 2, 2);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1, 1, 1, 1);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            bindTexture(texture(portal, false));
            quad(0);
            if (portal.isShattered()) {
                bindTexture(texture(portal, true));
                quad(.01);
                quad(-.01);
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    private void quad(double y) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setNormal(0, 1, 0);
        t.setBrightness(15728880);
        t.setColorRGBA_F(1, 1, 1, 1);
        t.addVertexWithUV(-1, y, -1, 0, 0);
        t.addVertexWithUV(-1, y, 1, 0, 1);
        t.addVertexWithUV(1, y, 1, 1, 1);
        t.addVertexWithUV(1, y, -1, 1, 0);
        t.draw();
    }
}
