/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' ice shard renderer: an arrow's crossed planes with its own texture, as Alex's Mobs draws it. */
@SideOnly(Side.CLIENT)
public final class RenderIceShard extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/ice_shard.png");

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        bindEntityTexture(e);
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glRotatef(e.prevRotationYaw + (e.rotationYaw - e.prevRotationYaw) * partial - 90, 0, 1, 0);
        GL11.glRotatef(e.prevRotationPitch + (e.rotationPitch - e.prevRotationPitch) * partial, 0, 0, 1);
        Tessellator t = Tessellator.instance;
        float scale = .05625F;
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glRotatef(45, 1, 0, 0);
        GL11.glScalef(scale, scale, scale);
        GL11.glTranslatef(-4, 0, 0);
        GL11.glNormal3f(scale, 0, 0);
        t.startDrawingQuads();
        t.addVertexWithUV(-7, -2, -2, 0, .15625);
        t.addVertexWithUV(-7, -2, 2, .15625, .15625);
        t.addVertexWithUV(-7, 2, 2, .15625, .3125);
        t.addVertexWithUV(-7, 2, -2, 0, .3125);
        t.draw();
        GL11.glNormal3f(-scale, 0, 0);
        t.startDrawingQuads();
        t.addVertexWithUV(-7, 2, -2, 0, .15625);
        t.addVertexWithUV(-7, 2, 2, .15625, .15625);
        t.addVertexWithUV(-7, -2, 2, .15625, .3125);
        t.addVertexWithUV(-7, -2, -2, 0, .3125);
        t.draw();
        for (int i = 0; i < 4; i++) {
            GL11.glRotatef(90, 1, 0, 0);
            GL11.glNormal3f(0, 0, scale);
            t.startDrawingQuads();
            t.addVertexWithUV(-8, -2, 0, 0, 0);
            t.addVertexWithUV(8, -2, 0, .5, 0);
            t.addVertexWithUV(8, 2, 0, .5, .15625);
            t.addVertexWithUV(-8, 2, 0, 0, .15625);
            t.draw();
        }
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }
}
