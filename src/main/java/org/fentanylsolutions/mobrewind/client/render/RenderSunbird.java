/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelSunbird;
import org.fentanylsolutions.mobrewind.common.entity.EntitySunbird;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderSunbird extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("sunbird.png");
    private static final ResourceLocation GLOW = texture("sunbird_glow.png");
    private static final ResourceLocation SHINE = texture("sunbird_shine.png");
    private static final boolean ANGELICA_LOADED = Loader.isModLoaded("angelica");
    private int lastTraceEntity = -1;
    private int lastTraceTick = -1;
    private boolean glowShaderPassActive;

    public RenderSunbird() {
        this(new ModelSunbird());
    }

    private RenderSunbird(ModelSunbird model) {
        super(model, 0.5F);
        setRenderPassModel(model);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        EntitySunbird sunbird = (EntitySunbird) entity;
        boolean hitTrace = sunbird.isHitTraceActive();
        if ((hitTrace || sunbird.isTraceSunbird() && sunbird.ticksExisted <= 1200)
            && (lastTraceEntity != sunbird.getEntityId() || lastTraceTick != sunbird.ticksExisted)) {
            lastTraceEntity = sunbird.getEntityId();
            lastTraceTick = sunbird.ticksExisted;
            MobRewind.LOG.info(
                (hitTrace ? "[SUNHIT17]" : "[SUNTRACE17]")
                    + " RENDER id={} name={} tick={} renderPos=({},{},{}) renderYaw={} partial={} entityPos=({},{},{}) lastTickPos=({},{},{}) yaw=(prev={},travel={},prevBody={},body={},prevHead={},head={}) pitch={}->{} birdPitch={}->{} scorch={}",
                sunbird.getEntityId(),
                sunbird.getCustomNameTag(),
                sunbird.ticksExisted,
                x,
                y,
                z,
                yaw,
                partialTicks,
                sunbird.posX,
                sunbird.posY,
                sunbird.posZ,
                sunbird.lastTickPosX,
                sunbird.lastTickPosY,
                sunbird.lastTickPosZ,
                sunbird.prevRotationYaw,
                sunbird.rotationYaw,
                sunbird.prevRenderYawOffset,
                sunbird.renderYawOffset,
                sunbird.prevRotationYawHead,
                sunbird.rotationYawHead,
                sunbird.prevRotationPitch,
                sunbird.rotationPitch,
                sunbird.prevBirdPitch,
                sunbird.birdPitch,
                sunbird.getScorchProgress(partialTicks));
        }

        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partialTicks);
            endGlowShaderPass();
            renderShine(sunbird, x, y, z, partialTicks);
        } finally {
            endGlowShaderPass();
            state.restore();
        }
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partialTick) {
        if (pass != 0) {
            endGlowShaderPass();
            return -1;
        }
        endGlowShaderPass();
        float alpha = ((EntitySunbird) entity).getScorchProgress(partialTick);
        if (alpha <= 0) return -1;
        if (ANGELICA_LOADED) {
            AngelicaShaderCompat.beginEntityEyesPass();
            glowShaderPassActive = true;
        }
        bindTexture(GLOW);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glDepthMask(!entity.isInvisible());
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(1, 1, 1, alpha);
        return 1;
    }

    private void endGlowShaderPass() {
        if (!glowShaderPassActive) return;
        AngelicaShaderCompat.endSpecialRenderPass();
        glowShaderPassActive = false;
    }

    private void renderShine(EntitySunbird sunbird, double x, double y, double z, float partialTick) {
        float progress = sunbird.getScorchProgress(partialTick);
        float age = sunbird.ticksExisted + partialTick;
        float size = (12 + (float) Math.sin(age * 0.3F)) * progress;
        if (size <= 0) return;
        GL11.glPushMatrix();
        boolean shaderPassActive = false;
        try {
            if (ANGELICA_LOADED) {
                // The modern source renders this billboard with the entity-glint shader. Without an explicit
                // condition Angelica classifies it as ordinary entity geometry, and shader packs can write the
                // transparent 12-block quad into auxiliary buffers as a bright square.
                AngelicaShaderCompat.beginGlintPass();
                shaderPassActive = true;
            }
            GL11.glTranslated(x, y + sunbird.height * 0.5D, z);
            GL11.glRotatef(-renderManager.playerViewY, 0, 1, 0);
            GL11.glRotatef(renderManager.playerViewX, 1, 0, 0);
            GL11.glRotatef(age * 8, 0, 0, 1);
            bindTexture(SHINE);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            Tessellator tessellator = Tessellator.instance;
            float half = size * 0.5F;
            tessellator.startDrawingQuads();
            tessellator.setBrightness(0xF000F0);
            tessellator.setNormal(0, 0, 1);
            tessellator.setColorRGBA(255, 255, 255, 100);
            tessellator.addVertexWithUV(-half, -half, 0, 0, 1);
            tessellator.addVertexWithUV(half, -half, 0, 1, 1);
            tessellator.addVertexWithUV(half, half, 0, 1, 0);
            tessellator.addVertexWithUV(-half, half, 0, 0, 0);
            tessellator.draw();
        } finally {
            if (shaderPassActive) AngelicaShaderCompat.endSpecialRenderPass();
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(MobRewind.MODID, "textures/entity/" + name);
    }
}
