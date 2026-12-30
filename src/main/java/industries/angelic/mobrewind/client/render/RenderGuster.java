/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import industries.angelic.mobrewind.client.model.ModelGuster;
import industries.angelic.mobrewind.common.entity.EntityGuster;

public final class RenderGuster extends RenderLiving {

    private static final ResourceLocation NORMAL = texture(""), RED = texture("_red"), SOUL = texture("_soul"),
        SILLY = texture("_silly"), EYES = texture("_eye"), SOUL_EYES = texture("_eye_soul");
    private GlStateSnapshot eyeState;

    private static ResourceLocation texture(String suffix) {
        return new ResourceLocation("mobrewind:textures/entity/guster" + suffix + ".png");
    }

    public RenderGuster() {
        super(new ModelGuster(), .25F);
        setRenderPassModel(AngelicaShaderCompat.eyes(mainModel));
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        EntityGuster g = (EntityGuster) entity;
        return g.isGooglyEyes() ? SILLY : g.getVariant() == 2 ? SOUL : g.getVariant() == 1 ? RED : NORMAL;
    }

    @Override
    protected void renderModel(EntityLivingBase e, float limb, float amount, float age, float yaw, float pitch,
        float scale) {
        if (e.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .01F);
            GL11.glDisable(GL11.GL_CULL_FACE);
            bindTexture(getEntityTexture(e));
            mainModel.render(e, limb, amount, age, yaw, pitch, scale);
        } finally {
            state.restore();
        }
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        if (eyeState != null) {
            eyeState.restore();
            eyeState = null;
        }
        if (pass != 0 || e.isInvisible() || ((EntityGuster) e).isGooglyEyes()) return -1;
        eyeState = GlStateSnapshot.capture();
        bindTexture(((EntityGuster) e).getVariant() == 2 ? SOUL_EYES : EYES);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
        GL11.glDepthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(1, 1, 1, 1);
        // A standard additive pass lets Angelica suspend its hurt overlay for the glow, with or without shaders.
        return 1;
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase e, int pass, float partial) {
        return -1;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            eyeState = null;
            state.restore();
        }
    }
}
