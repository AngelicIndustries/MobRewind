package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelEnderiophage;
import org.fentanylsolutions.mobrewind.common.entity.EntityEnderiophage;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.common.Loader;

/** Translucent Capsid shell plus source emissive overlays, with complete legacy/shader state restoration. */
public final class RenderEnderiophage extends RenderLiving {

    private static final ResourceLocation[] SKINS = { texture("enderiophage"), texture("enderiophage_overworld"),
        texture("enderiophage_nether") };
    private static final ResourceLocation[] GLOW = { texture("enderiophage_glow"),
        texture("enderiophage_overworld_glow"), texture("enderiophage_nether_glow") };
    private boolean eyes;

    public RenderEnderiophage() {
        super(new ModelEnderiophage(), .5F);
        setRenderPassModel(mainModel);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/" + name + ".png");
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            endEyes();
            state.restore();
        }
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
        EntityEnderiophage p = (EntityEnderiophage) e;
        float s = .8F * (p.prevEnderiophageScale + (p.getPhageScale() - p.prevEnderiophageScale) * partial);
        GL11.glScalef(s, s, s);
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        endEyes();
        if (pass != 0 || e.isInvisible()) return -1;
        if (Loader.isModLoaded("angelica")) {
            AngelicaShaderCompat.beginEntityEyesPass();
            eyes = true;
        }
        bindTexture(GLOW[((EntityEnderiophage) e).getVariant()]);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_LIGHTING);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(1, 1, 1, 1);
        return 1;
    }

    private void endEyes() {
        if (eyes) {
            AngelicaShaderCompat.endSpecialRenderPass();
            eyes = false;
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return SKINS[((EntityEnderiophage) e).getVariant()];
    }
}
