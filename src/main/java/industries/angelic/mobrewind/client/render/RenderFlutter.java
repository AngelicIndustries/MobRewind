/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.model.ModelBase;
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
import industries.angelic.mobrewind.client.model.ModelFlutter;
import industries.angelic.mobrewind.client.model.ModelFlutterPotted;
import industries.angelic.mobrewind.common.entity.EntityFlutter;

/** Alex's Mobs' flutter renderer: in or out of its pot, its eyes glowing. */
@SideOnly(Side.CLIENT)
public final class RenderFlutter extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/flutter.png"),
        EYES = new ResourceLocation("mobrewind:textures/entity/flutter_eyes.png");
    private final ModelBase flutter = new ModelFlutter(), potted = new ModelFlutterPotted();
    private boolean eyes;

    public RenderFlutter() {
        super(new ModelFlutter(), .25F);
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
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        mainModel = ((EntityFlutter) e).isPotted() ? potted : flutter;
        setRenderPassModel(mainModel);
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            endEyes();
            state.restore();
        }
    }
}
