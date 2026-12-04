/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelCombJelly;
import industries.angelic.mobrewind.common.entity.EntityCombJelly;

/**
 * Alex's Mobs' comb jelly renderer: a see-through glowing bell, sized to the jelly, with its comb rows over it and a
 * rainbow sliding along them. The rainbow goes on as vanilla's armor glint does, only where the rows are drawn.
 */
@SideOnly(Side.CLIENT)
public final class RenderCombJelly extends RenderLiving {

    private static final ResourceLocation[] VARIANTS = { texture("comb_jelly_blue"), texture("comb_jelly_green"),
        texture("comb_jelly_red") };
    private static final ResourceLocation OVERLAY = texture("comb_jelly_overlay"),
        RAINBOW = texture("rainbow_jelly_overlays/glint_rainbow");

    public RenderCombJelly() {
        super(new ModelCombJelly(0), .3F);
        setRenderPassModel(new ModelCombJelly(.05F));
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return VARIANTS[Math.floorMod(((EntityCombJelly) e).getVariant(), VARIANTS.length)];
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            resetTextureMatrix();
            state.restore();
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        float scale = ((EntityCombJelly) e).getJellyScale();
        GL11.glScalef(scale, scale, scale);
    }

    /** It doesn't roll over when it dies, as Alex's Mobs'. */
    @Override
    protected float getDeathMaxRotation(EntityLivingBase e) {
        return 0;
    }

    /** See-through and glowing, as Alex's Mobs' translucent emissive render type. */
    @Override
    protected void renderModel(EntityLivingBase e, float swing, float amount, float age, float yaw, float pitch,
        float scale) {
        bindEntityTexture(e);
        translucentGlow();
        mainModel.render(e, swing, amount, age, yaw, pitch, scale);
    }

    private static void translucentGlow() {
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GL11.glAlphaFunc(GL11.GL_GREATER, .003921569F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** First the comb rows, writing depth where they show; then the rainbow, only on them. */
    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        if (pass == 0) {
            bindTexture(OVERLAY);
            translucentGlow();
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            GL11.glDepthMask(true);
            return 1;
        }
        if (pass == 1) {
            bindTexture(RAINBOW);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            GL11.glDepthFunc(GL11.GL_EQUAL);
            GL11.glDepthMask(false);
            GL11.glColor4f(.5F, .5F, .5F, 1);
            // Alex's Mobs' setupRainbowTexturing(2, 16): the rainbow slides along and repeats twice across.
            long time = Minecraft.getSystemTime() * 16;
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glLoadIdentity();
            GL11.glTranslatef(0, (time % 30000L) / 30000F, 0);
            GL11.glScalef(2, 2, 2);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            return 1;
        }
        if (pass == 2) {
            resetTextureMatrix();
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(true);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
        return -1;
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase e, int pass, float partial) {
        return -1;
    }

    private static void resetTextureMatrix() {
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }
}
