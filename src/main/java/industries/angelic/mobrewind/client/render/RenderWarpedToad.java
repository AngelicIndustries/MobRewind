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

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelWarpedToad;
import industries.angelic.mobrewind.common.entity.EntityWarpedToad;

@SideOnly(Side.CLIENT)
public final class RenderWarpedToad extends RenderLiving {

    private static final ResourceLocation NORMAL = new ResourceLocation("mobrewind:textures/entity/warped_toad.png"),
        BLINK = new ResourceLocation("mobrewind:textures/entity/warped_toad_blink.png"),
        PEPE = new ResourceLocation("mobrewind:textures/entity/warped_toad_pepe.png"),
        PEPE_BLINK = new ResourceLocation("mobrewind:textures/entity/warped_toad_pepe_blink.png"),
        GLOW = new ResourceLocation("mobrewind:textures/entity/warped_toad_glow.png"),
        GLOW_BLINK = new ResourceLocation("mobrewind:textures/entity/warped_toad_glow_blink.png");

    public RenderWarpedToad() {
        super(new ModelWarpedToad(), .85F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityWarpedToad t = (EntityWarpedToad) e;
        return t.isBased() ? (t.isBlinking() ? PEPE_BLINK : PEPE) : (t.isBlinking() ? BLINK : NORMAL);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(1.25F, 1.25F, 1.25F);
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase e, float partial) {
        EntityWarpedToad t = (EntityWarpedToad) e;
        if (t.isBased() || t.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            bindTexture(t.isBlinking() ? GLOW_BLINK : GLOW);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDepthMask(true);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glColor4f(1, 1, 1, .75F + ((float) Math.cos((t.ticksExisted + partial) * .2) + 1) * .125F);
            float amount = t.prevLimbSwingAmount + (t.limbSwingAmount - t.prevLimbSwingAmount) * partial;
            float swing = t.limbSwing - t.limbSwingAmount * (1 - partial);
            float stride = t.isChild() ? swing * 3 : swing;
            AngelicaShaderCompat.emissive(
                () -> mainModel.render(
                    t,
                    stride,
                    Math.min(1, amount),
                    t.ticksExisted + partial,
                    0,
                    t.prevRotationPitch + (t.rotationPitch - t.prevRotationPitch) * partial,
                    1 / 16F));
        } finally {
            state.restore();
        }
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            GL11.glDisable(GL11.GL_CULL_FACE);
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}
