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
import industries.angelic.mobrewind.client.model.ModelDropBear;

@SideOnly(Side.CLIENT)
public final class RenderDropBear extends RenderLiving {

    private static final ResourceLocation NORMAL = new ResourceLocation("mobrewind:textures/entity/dropbear.png"),
        EYES = new ResourceLocation("mobrewind:textures/entity/dropbear_eyes.png");
    private GlStateSnapshot eyeState;

    public RenderDropBear() {
        super(new ModelDropBear(), .7F);
        setRenderPassModel(AngelicaShaderCompat.eyes(mainModel));
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return NORMAL;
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
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
        GL11.glDepthMask(true);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(1, 1, 1, 1);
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
            if (eyeState != null) {
                eyeState.restore();
                eyeState = null;
            }
            state.restore();
        }
    }
}
