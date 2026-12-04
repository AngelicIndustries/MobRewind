/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelFart;
import industries.angelic.mobrewind.common.entity.EntityFart;

/** Alex's Mobs' stink ray cloud: a green puff that swells and fades as it drifts. */
@SideOnly(Side.CLIENT)
public final class RenderFart extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/fart.png");
    private static final ModelFart MODEL = new ModelFart();

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        float alpha = 1 - Math.min(entity.ticksExisted + partial, 30) / 30;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + .15, z);
        GL11.glRotatef(entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partial - 180, 0, 1, 0);
        GL11.glRotatef(entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partial, 1, 0, 0);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        GL11.glAlphaFunc(GL11.GL_GREATER, .003921569F);
        GL11.glColor4f(1, 1, 1, alpha);
        bindEntityTexture(entity);
        MODEL.setupAnim((EntityFart) entity, 0, 0, partial, 0, 0);
        MODEL.renderPose(1 / 16F);
        GL11.glDepthMask(true);
        GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
