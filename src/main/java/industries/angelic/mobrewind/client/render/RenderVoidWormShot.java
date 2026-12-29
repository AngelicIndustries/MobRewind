/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import industries.angelic.behavioral.client.AnimationClock;
import industries.angelic.mobrewind.client.model.ModelVoidWormShot;
import industries.angelic.mobrewind.common.entity.EntityVoidWormShot;

public final class RenderVoidWormShot extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "mobrewind:textures/entity/void_worm/void_worm_shot.png");
    private final ModelVoidWormShot model = new ModelVoidWormShot();

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        EntityVoidWormShot shot = (EntityVoidWormShot) e;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glRotatef(180, 1, 0, 0);
            GL11.glRotatef(
                e.prevRotationYaw + MathHelper.wrapAngleTo180_float(e.rotationYaw - e.prevRotationYaw) * partial,
                0,
                1,
                0);
            GL11.glRotatef(e.prevRotationPitch + (e.rotationPitch - e.prevRotationPitch) * partial, 1, 0, 0);
            GL11.glTranslatef(0, -1.5F, 0);
            model.animate(shot, AnimationClock.sample(shot, "flight", shot.getShotAge(), partial));
            float progress = (shot.prevStopHomingProgress
                + (shot.getStopHomingProgress() - shot.prevStopHomingProgress) * partial) / 40;
            bindTexture(TEXTURE);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(Math.max(.2F, progress), Math.max(.2F, progress), 1, 1);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            for (com.github.alexthe666.citadel.client.model.basic.BasicModelPart root : model.parts())
                root.render(.0625F);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}
