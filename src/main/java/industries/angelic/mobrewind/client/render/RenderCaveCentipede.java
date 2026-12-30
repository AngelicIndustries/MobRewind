/* Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.geckolib.renderer.base.GlStateSnapshot;

import industries.angelic.mobrewind.client.model.ModelCaveCentipede;
import industries.angelic.mobrewind.common.entity.EntityCaveCentipede;
import industries.angelic.mobrewind.common.entity.EntityCaveCentipedePart;

public final class RenderCaveCentipede extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "mobrewind:textures/entity/cave_centipede.png");
    private static final ResourceLocation EYES = new ResourceLocation(
        "mobrewind:textures/entity/cave_centipede_eyes.png");
    private final ModelCaveCentipede body = new ModelCaveCentipede(1), tail = new ModelCaveCentipede(2);

    public RenderCaveCentipede() {
        super(new ModelCaveCentipede(0), .5F);
        setRenderPassModel(AngelicaShaderCompat.eyes(mainModel));
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase entity) {
        return 180;
    }

    @Override
    protected void rotateCorpse(EntityLivingBase entity, float age, float yaw, float partial) {
        GL11.glRotatef(180 - yaw, 0, 1, 0);
        if (entity.deathTime > 0) {
            float f = deathProgress(entity, partial);
            GL11.glTranslatef(0, f, 0);
            GL11.glRotatef(f * 180, 0, 0, 1);
        } else if (((EntityLiving) entity).hasCustomNameTag() && ("Dinnerbone"
            .equals(net.minecraft.util.StringUtils.stripControlCodes(((EntityLiving) entity).getCustomNameTag()))
            || "Grumm".equals(
                net.minecraft.util.StringUtils.stripControlCodes(((EntityLiving) entity).getCustomNameTag())))) {
                    GL11.glTranslatef(0, entity.height + .1F, 0);
                    GL11.glRotatef(180, 0, 0, 1);
                }
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partial) {
        if (pass != 0 || entity.isInvisible()) return -1;
        bindTexture(EYES);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDepthMask(!entity.isInvisible());
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(1, 1, 1, 1);
        return 1;
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partial);
            // RenderLiving unconditionally re-enables the lightmap on exit. GUI previews had it disabled;
            // restore the caller's lighting before drawing the separately rendered transient body parts.
            state.restore();
            EntityCaveCentipede head = (EntityCaveCentipede) entity;
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(true);
            if (head.isInvisible()) return;
            double hx = mix(head.lastTickPosX, head.posX, partial), hy = mix(head.lastTickPosY, head.posY, partial),
                hz = mix(head.lastTickPosZ, head.posZ, partial);
            float amount = head.prevLimbSwingAmount + (head.limbSwingAmount - head.prevLimbSwingAmount) * partial,
                swing = head.limbSwing - head.limbSwingAmount * (1 - partial);
            for (EntityCaveCentipedePart part : head.getSegments()) if (part.isActive()) {
                double px = x + mix(part.lastTickPosX, part.posX, partial) - hx,
                    py = y + mix(part.lastTickPosY, part.posY, partial) - hy,
                    pz = z + mix(part.lastTickPosZ, part.posZ, partial) - hz;
                GL11.glPushMatrix();
                try {
                    GL11.glTranslated(px, py, pz);
                    GL11.glRotatef(
                        180 - part.prevRotationYaw
                            - MathHelper.wrapAngleTo180_float(part.rotationYaw - part.prevRotationYaw) * partial,
                        0,
                        1,
                        0);
                    GL11.glRotatef(
                        part.prevRotationPitch + (part.rotationPitch - part.prevRotationPitch) * partial,
                        1,
                        0,
                        0);
                    if (head.deathTime > 0) {
                        float f = deathProgress(head, partial);
                        GL11.glTranslatef(0, f * 1.15F, 0);
                        GL11.glRotatef(f * 180, 0, 0, 1);
                    }
                    GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                    GL11.glScalef(-1, -1, 1);
                    GL11.glTranslatef(0, -1.5078125F, 0);
                    bindTexture(TEXTURE);
                    GL11.glColor4f(1, head.hurtTime > 0 ? .5F : 1, head.hurtTime > 0 ? .5F : 1, 1);
                    (part.isTail() ? tail : body)
                        .render(part, swing, amount, head.ticksExisted + partial, 0, 0, .0625F);
                    GL11.glColor4f(1, 1, 1, 1);
                } finally {
                    GL11.glPopMatrix();
                }
                if (RenderManager.debugBoundingBox) {
                    GL11.glDisable(GL11.GL_TEXTURE_2D);
                    GL11.glDisable(GL11.GL_LIGHTING);
                    RenderGlobal.drawOutlinedBoundingBox(
                        AxisAlignedBB.getBoundingBox(px - .45, py, pz - .45, px + .45, py + .9, pz + .45),
                        0xFFFFFF);
                    GL11.glEnable(GL11.GL_TEXTURE_2D);
                    GL11.glEnable(GL11.GL_LIGHTING);
                }
            }
        } finally {
            state.restore();
        }
    }

    private static float deathProgress(EntityLivingBase e, float partial) {
        return Math.min(1, MathHelper.sqrt_float((e.deathTime + partial - 1) / 20F * 1.6F));
    }

    private static double mix(double a, double b, float partial) {
        return a + (b - a) * partial;
    }
}
