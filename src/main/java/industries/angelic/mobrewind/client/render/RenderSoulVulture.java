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

import industries.angelic.mobrewind.client.model.ModelSoulVulture;
import industries.angelic.mobrewind.common.entity.EntitySoulVulture;

public final class RenderSoulVulture extends RenderLiving {

    private static ResourceLocation texture(String s) {
        return new ResourceLocation("mobrewind:textures/entity/soul_vulture/soul_vulture" + s + ".png");
    }

    private static final ResourceLocation BASE = texture(""), GLOW = texture("_glow");
    private static final ResourceLocation[] FLAMES = { texture("_flames_0"), texture("_flames_1"),
        texture("_flames_2") };

    public RenderSoulVulture() {
        super(new ModelSoulVulture(), .3F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return BASE;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot s = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            s.restore();
        }
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase e, float partial) {
        if (e.isInvisible()) return;
        GlStateSnapshot s = GlStateSnapshot.capture();
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthFunc(GL11.GL_EQUAL);
            GL11.glDepthMask(true);
            GL11.glColor4f(1, 1, 1, 1);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            AngelicaShaderCompat.emissive(() -> {
                bindTexture(GLOW);
                ((ModelSoulVulture) mainModel).root.render(1 / 16F);
                if (((EntitySoulVulture) e).hasSoulHeart()) {
                    bindTexture(FLAMES[e.ticksExisted / 3 % 3]);
                    ((ModelSoulVulture) mainModel).root.render(1 / 16F);
                }
            });
        } finally {
            s.restore();
        }
    }
}
