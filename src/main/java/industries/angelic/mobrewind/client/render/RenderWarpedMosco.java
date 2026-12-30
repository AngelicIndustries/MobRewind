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

import industries.angelic.mobrewind.client.model.ModelWarpedMosco;

public final class RenderWarpedMosco extends RenderLiving {

    private static final ResourceLocation NORMAL = texture(""), EYES = texture("_glow");
    private GlStateSnapshot eyeState;

    private static ResourceLocation texture(String suffix) {
        return new ResourceLocation("mobrewind:textures/entity/warped_mosco" + suffix + ".png");
    }

    public RenderWarpedMosco() {
        super(new ModelWarpedMosco(), 1F);
        setRenderPassModel(AngelicaShaderCompat.eyes(mainModel));
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return NORMAL;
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
        if (pass != 0 || e.isInvisible()) return -1;
        eyeState = GlStateSnapshot.capture();
        bindTexture(EYES);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(true);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(.5F, 1, 1, .5F + ((float) Math.cos((e.ticksExisted + partial) * .2F) + 1) * .2F);
        // Despite the source helper's name, this is a translucent fullbright layer, not additive eyes.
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
