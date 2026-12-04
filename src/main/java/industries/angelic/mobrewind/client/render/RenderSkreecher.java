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

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelSkreecher;

/** Alex's Mobs' skreecher renderer, its markings glowing and fading. */
@SideOnly(Side.CLIENT)
public final class RenderSkreecher extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/skreecher.png"),
        EYES = new ResourceLocation("mobrewind:textures/entity/skreecher_glow.png");
    private boolean eyes;

    public RenderSkreecher() {
        super(new ModelSkreecher(), .35F);
        setRenderPassModel(mainModel);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        endEyes();
        if (pass != 0 || e.isInvisible()) return -1;
        if (Loader.isModLoaded("angelica")) {
            AngelicaShaderCompat.beginEntityEyesPass();
            eyes = true;
        }
        bindTexture(EYES);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_LIGHTING);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(1, 1, 1, (float) Math.sin((e.ticksExisted + partial) * .1F) * .35F + .5F);
        return 1;
    }

    private void endEyes() {
        if (eyes) {
            AngelicaShaderCompat.endSpecialRenderPass();
            eyes = false;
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
