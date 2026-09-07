/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelVoidWorm;
import org.fentanylsolutions.mobrewind.client.model.ModelVoidWormBody;
import org.fentanylsolutions.mobrewind.client.model.ModelVoidWormTail;
import org.fentanylsolutions.mobrewind.common.entity.EntityVoidWorm;
import org.fentanylsolutions.mobrewind.common.entity.EntityVoidWormPart;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.common.Loader;

/** Source meshes, injury skins and fading emissive layers; each segment is tracked and culled independently. */
public final class RenderVoidWorm extends RenderLiving {

    private final ModelBase headModel = new ModelVoidWorm(0), bodyModel = new ModelVoidWormBody(0),
        tailModel = new ModelVoidWormTail(0);
    private GlStateSnapshot glowState;
    private boolean eyes;
    private static final ResourceLocation HEAD = texture("head"), BODY = texture("body"), TAIL = texture("tail"),
        BODY_HURT = texture("body_hurt"), TAIL_HURT = texture("tail_hurt"), HEAD_GLOW = texture("head_glow"),
        BODY_GLOW = texture("body_glow"), TAIL_GLOW = texture("tail_glow");

    public RenderVoidWorm() {
        super(new ModelVoidWorm(0), 1);
    }

    private static ResourceLocation texture(String suffix) {
        return new ResourceLocation("mobrewind:textures/entity/void_worm/void_worm_" + suffix + ".png");
    }

    private static boolean hidden(Entity e) {
        return e instanceof EntityVoidWorm ? ((EntityVoidWorm) e).getPortalTicks() > 0
            : ((EntityVoidWormPart) e).getPortalTicks() > 0;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        if (e instanceof EntityVoidWorm && e.isEntityAlive()) BossStatus.setBossStatus((EntityVoidWorm) e, true);
        if (hidden(e)) return;
        mainModel = e instanceof EntityVoidWorm ? headModel : ((EntityVoidWormPart) e).isTail() ? tailModel : bodyModel;
        setRenderPassModel(mainModel);
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            GL11.glDisable(GL11.GL_CULL_FACE);
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            endGlow();
            state.restore();
        }
    }

    @Override
    public void doRenderShadowAndFire(Entity e, double x, double y, double z, float yaw, float partial) {
        if (!hidden(e)) super.doRenderShadowAndFire(e, x, y, z, yaw, partial);
    }

    @Override
    protected void renderModel(EntityLivingBase e, float limb, float amount, float age, float yaw, float pitch,
        float scale) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glAlphaFunc(GL11.GL_GREATER, .01F);
            super.renderModel(e, limb, amount, age, yaw, pitch, scale);
        } finally {
            state.restore();
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        if (e instanceof EntityVoidWormPart) {
            float s = ((EntityVoidWormPart) e).getWormScale();
            GL11.glScalef(s, s, s);
        }
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        endGlow();
        if (pass != 0 || e.isInvisible()) return -1;
        float alpha = e instanceof EntityVoidWormPart
            ? Math.max(0, Math.min(1, (e.getHealth() - 5) / (e.getMaxHealth() - 5)))
            : 1;
        if (alpha <= 0) return -1;
        glowState = GlStateSnapshot.capture();
        if (Loader.isModLoaded("angelica")) {
            AngelicaShaderCompat.beginEntityEyesPass();
            eyes = true;
        }
        bindTexture(
            e instanceof EntityVoidWorm ? HEAD_GLOW : ((EntityVoidWormPart) e).isTail() ? TAIL_GLOW : BODY_GLOW);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_LIGHTING);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(1, 1, 1, alpha);
        return 1;
    }

    private void endGlow() {
        if (eyes) {
            AngelicaShaderCompat.endSpecialRenderPass();
            eyes = false;
        }
        if (glowState != null) {
            glowState.restore();
            glowState = null;
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        if (e instanceof EntityVoidWorm) return HEAD;
        EntityVoidWormPart p = (EntityVoidWormPart) e;
        return p.isTail() ? p.isHurt() ? TAIL_HURT : TAIL : p.isHurt() ? BODY_HURT : BODY;
    }
}
