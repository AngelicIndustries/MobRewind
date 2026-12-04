/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelCosmaw;

/** Alex's Mobs' cosmaw renderer: glowing, holding what it caught in its mouth. */
@SideOnly(Side.CLIENT)
public final class RenderCosmaw extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/cosmaw.png"),
        GLOW = new ResourceLocation("mobrewind:textures/entity/cosmaw_glow.png");
    private boolean eyes;

    public RenderCosmaw() {
        super(new ModelCosmaw(), .9F);
        setRenderPassModel(mainModel);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glTranslatef(0, -.5F, 0);
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        endEyes();
        if (pass != 0 || e.isInvisible()) return -1;
        if (Loader.isModLoaded("angelica")) {
            AngelicaShaderCompat.beginEntityEyesPass();
            eyes = true;
        }
        bindTexture(GLOW);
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

    /** What it holds, between its jaws at the end of its mouth arm. */
    @Override
    protected void renderEquippedItems(EntityLivingBase entity, float partial) {
        ItemStack stack = entity.getHeldItem();
        if (stack == null || entity.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            ModelCosmaw model = (ModelCosmaw) mainModel;
            model.root.postRender(1 / 16F);
            model.body.postRender(1 / 16F);
            model.mouthArm1.postRender(1 / 16F);
            model.mouthArm2.postRender(1 / 16F);
            GL11.glTranslatef(0, .1F, -1.35F);
            GL11.glRotatef(-45, 1, 0, 0);
            GL11.glRotatef(-180, 0, 1, 0);
            GL11.glRotatef(135, 0, 0, 1);
            GL11.glScalef(1.5F, 1.5F, 1.5F);
            renderManager.itemRenderer.renderItem(entity, stack, 0);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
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
}
