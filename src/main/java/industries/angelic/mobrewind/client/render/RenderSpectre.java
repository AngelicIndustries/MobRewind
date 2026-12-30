/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import industries.angelic.mobrewind.client.model.ModelSpectre;

public final class RenderSpectre extends RenderLiving {

    private static final ResourceLocation BONE = texture("_bone"), MEMBRANE = texture(""), GLOW = texture("_glow"),
        LEAD = texture("_lead");

    private static ResourceLocation texture(String suffix) {
        return new ResourceLocation("mobrewind:textures/entity/spectre" + suffix + ".png");
    }

    public RenderSpectre() {
        super(new ModelSpectre(), .5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return BONE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(1.3F, 1.3F, 1.3F);
    }

    public static float membraneAlpha(float age) {
        return (float) Math.sin(age * .1F) * .1F + .65F;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partial) {
        if (entity.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            ModelSpectre model = (ModelSpectre) mainModel;
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glDepthMask(false);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            GL11.glColor4f(1, 1, 1, 1);
            bindTexture(GLOW);
            AngelicaShaderCompat.emissive(() -> model.root.render(1 / 16F));
            GL11.glDepthMask(true);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1, 1, 1, membraneAlpha(entity.ticksExisted + partial));
            bindTexture(MEMBRANE);
            model.root.render(1 / 16F);
            if (((EntityLiving) entity).getLeashed()) {
                GL11.glDisable(GL11.GL_BLEND);
                GL11.glEnable(GL11.GL_ALPHA_TEST);
                GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
                GL11.glColor4f(1, 1, 1, 1);
                bindTexture(LEAD);
                model.root.render(1 / 16F);
            }
        } finally {
            state.restore();
        }
    }

    @Override
    protected void func_110827_b(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            SmallMobLeashRenderer.render(e, x, y, z, partial, e.height * .5, 0);
        } finally {
            state.restore();
        }
    }
}
