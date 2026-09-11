package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.common.entity.EntityColossoteusSonar;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

/** Code-generated rings stand in for the modern vanilla sonic-boom particle (not an imported asset). */
public final class RenderColossoteusSonar extends Render {

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y + 1, z);
            GL11.glRotatef(-yaw, 0, 1, 0);
            GL11.glRotatef(
                entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partial,
                1,
                0,
                0);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            float alpha = Math.min(.8F, (EntityColossoteusSonar.LIFETIME - entity.ticksExisted) / 12F);
            Tessellator mesh = Tessellator.instance;
            for (int ring = 0; ring < 3; ring++) {
                double radius = .6 + ring * .25 + Math.sin((entity.ticksExisted + partial) * .3) * .08;
                mesh.startDrawing(GL11.GL_QUAD_STRIP);
                mesh.setColorRGBA_F(.5F, .9F, 1, Math.max(0, alpha - ring * .15F));
                mesh.setBrightness(240);
                mesh.setNormal(0, 0, 1);
                for (int i = 0; i <= 32; i++) {
                    double angle = i * Math.PI / 16, cos = Math.cos(angle), sin = Math.sin(angle);
                    mesh.addVertex(cos * radius, sin * radius, ring * .5);
                    mesh.addVertex(cos * (radius - .08), sin * (radius - .08), ring * .5);
                }
                mesh.draw();
            }
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
