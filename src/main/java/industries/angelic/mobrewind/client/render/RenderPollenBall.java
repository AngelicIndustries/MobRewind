/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelPollenBall;

/** Alex's Mobs' pollen ball renderer: its little cube, glowing. */
@SideOnly(Side.CLIENT)
public final class RenderPollenBall extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/pollen_ball.png");
    private final ModelPollenBall model = new ModelPollenBall();

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + .175, z);
        GL11.glRotatef(
            180 - (entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partial),
            0,
            1,
            0);
        GL11.glScalef(-1, -1, 1);
        bindEntityTexture(entity);
        GL11.glDisable(GL11.GL_LIGHTING);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        model.render(entity, 0, 0, 0, 0, 0, .0625F);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
