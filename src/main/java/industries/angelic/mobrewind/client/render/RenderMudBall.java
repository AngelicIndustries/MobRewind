/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' mud ball renderer: a flat blob of mud turned to the camera. */
@SideOnly(Side.CLIENT)
public final class RenderMudBall extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/mud_ball.png");

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glScalef(.7F, .7F, .7F);
            GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
            GL11.glRotatef(-renderManager.playerViewX, 1, 0, 0);
            bindEntityTexture(e);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setNormal(0, 1, 0);
            t.addVertexWithUV(-.5, -.25, 0, 0, 1);
            t.addVertexWithUV(.5, -.25, 0, 1, 1);
            t.addVertexWithUV(.5, .75, 0, 1, 0);
            t.addVertexWithUV(-.5, .75, 0, 0, 0);
            t.draw();
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }
}
