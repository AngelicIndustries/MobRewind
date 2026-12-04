/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelSquidGrapple;
import industries.angelic.mobrewind.common.entity.EntitySquidGrapple;

/** Alex's Mobs' squid grapple: a tentacle tip on a drooping tentacle back to its owner's hand. */
@SideOnly(Side.CLIENT)
public final class RenderSquidGrapple extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/giant_squid.png");
    private static final ModelSquidGrapple MODEL = new ModelSquidGrapple();
    private static final float[] LIGHT = { .70980394F, .34117648F, .33333334F },
        DARK = { .7490196F, .38431373F, .34901962F };

    private static double lerp(float partial, double from, double to) {
        return from + (to - from) * partial;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partial, 0, 1, 0);
        GL11.glRotatef(
            180 + entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partial,
            1,
            0,
            0);
        GL11.glTranslatef(0, -1.5F, -.25F);
        bindEntityTexture(entity);
        MODEL.setupAnim((EntitySquidGrapple) entity, 0, 0, partial, 0, 0);
        MODEL.renderPose(1 / 16F);
        GL11.glPopMatrix();
        Entity owner = ((EntitySquidGrapple) entity).getOwner();
        if (!(owner instanceof EntityLivingBase)) return;
        double[] hand = RopeStrip.holdPosition((EntityLivingBase) owner, partial);
        double ox = lerp(partial, entity.lastTickPosX, entity.posX),
            oy = lerp(partial, entity.lastTickPosY, entity.posY), oz = lerp(partial, entity.lastTickPosZ, entity.posZ);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        int light = entity.getBrightnessForRender(partial);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        RopeStrip.draw((float) (hand[0] - ox), (float) (hand[1] - oy), (float) (hand[2] - oz), .2F, LIGHT, DARK);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
