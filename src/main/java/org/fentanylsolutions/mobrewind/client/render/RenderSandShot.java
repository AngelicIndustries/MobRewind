/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelMosquitoSpit;
import org.fentanylsolutions.mobrewind.common.entity.EntityGuster;
import org.fentanylsolutions.mobrewind.common.entity.EntitySandShot;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

public final class RenderSandShot extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/sand_shot.png");
    private final ModelMosquitoSpit model = new ModelMosquitoSpit();

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y + .15, z);
            GL11.glRotatef(
                e.prevRotationYaw + MathHelper.wrapAngleTo180_float(e.rotationYaw - e.prevRotationYaw) * partial - 90,
                0,
                1,
                0);
            GL11.glRotatef(
                e.prevRotationPitch + MathHelper.wrapAngleTo180_float(e.rotationPitch - e.prevRotationPitch) * partial,
                0,
                0,
                1);
            GL11.glScalef(1.2F, 1.2F, 1.2F);
            bindTexture(TEXTURE);
            int color = EntityGuster.getColorForVariant(((EntitySandShot) e).getVariant());
            GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
            model.render(e, 0, 0, 0, 0, 0, 1 / 16F);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}
