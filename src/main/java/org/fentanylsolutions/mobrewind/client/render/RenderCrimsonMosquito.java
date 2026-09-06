/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelCrimsonMosquito;
import org.fentanylsolutions.mobrewind.common.entity.EntityCrimsonMosquito;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderCrimsonMosquito extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("crimson_mosquito.png");
    private static final ResourceLocation TEXTURE_SICK = texture("crimson_mosquito_blue.png");
    private static final ResourceLocation TEXTURE_FLY = texture("crimson_mosquito_fly.png");
    private static final ResourceLocation TEXTURE_SICK_FLY = texture("crimson_mosquito_fly_blue.png");
    private static final ResourceLocation BLOOD = texture("crimson_mosquito_blood.png");
    private static final ResourceLocation BLOOD_SICK = texture("crimson_mosquito_blood_blue.png");
    private static final boolean ANGELICA_LOADED = Loader.isModLoaded("angelica");

    private boolean bloodShaderPassActive;

    public RenderCrimsonMosquito() {
        this(new ModelCrimsonMosquito());
    }

    private RenderCrimsonMosquito(ModelCrimsonMosquito model) {
        super(model, 0.6F);
        setRenderPassModel(model);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partialTicks);
        } finally {
            endBloodShaderPass();
            state.restore();
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTick) {
        EntityCrimsonMosquito mosquito = (EntityCrimsonMosquito) entity;
        float scale = mosquito.prevMosquitoScale
            + (mosquito.getMosquitoScale() - mosquito.prevMosquitoScale) * partialTick;
        scale *= 1.2F;
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    protected void rotateCorpse(EntityLivingBase living, float age, float yaw, float partialTick) {
        EntityCrimsonMosquito mosquito = (EntityCrimsonMosquito) living;
        if (mosquito.isSick() || mosquito.getFleeingEntityId() != -1) {
            double renderAge = mosquito.ticksExisted + partialTick;
            yaw += (float) (Math.cos(renderAge * 7D) * Math.PI * 0.9D);
            float amount = 0.025F * mosquito.getMosquitoScale();
            GL11.glTranslatef(
                (float) Math.sin(renderAge * 2.17D) * amount,
                (float) Math.sin(renderAge * 2.83D + 1.2D) * amount,
                (float) Math.sin(renderAge * 3.41D + 2.4D) * amount);
        }
        super.rotateCorpse(living, age, yaw, partialTick);
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase living, int pass, float partialTick) {
        if (pass != 0) {
            endBloodShaderPass();
            return -1;
        }
        endBloodShaderPass();
        EntityCrimsonMosquito mosquito = (EntityCrimsonMosquito) living;
        if (mosquito.getBloodLevel() <= 0) return -1;
        if (ANGELICA_LOADED) {
            AngelicaShaderCompat.beginEntityEyesPass();
            bloodShaderPassActive = true;
        }
        bindTexture(mosquito.isSick() ? BLOOD_SICK : BLOOD);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glDepthMask(!living.isInvisible());
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(1, 1, 1, 1);
        return 1;
    }

    private void endBloodShaderPass() {
        if (!bloodShaderPassActive) return;
        AngelicaShaderCompat.endSpecialRenderPass();
        bloodShaderPassActive = false;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        EntityCrimsonMosquito mosquito = (EntityCrimsonMosquito) entity;
        if (mosquito.isSick()) return mosquito.isFromFly() ? TEXTURE_SICK_FLY : TEXTURE_SICK;
        return mosquito.isFromFly() ? TEXTURE_FLY : TEXTURE;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(MobRewind.MODID, "textures/entity/" + name);
    }
}
