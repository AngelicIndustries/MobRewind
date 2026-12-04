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
import industries.angelic.mobrewind.client.model.ModelBlueJay;
import industries.angelic.mobrewind.common.entity.EntityBlueJay;
import industries.angelic.mobrewind.common.entity.EntityRaccoon;

/**
 * Alex's Mobs' blue jay renderer: a glowing sheen pulses over it while it follows its feeder, and on a raccoon's back
 * it sits on the raccoon's body as the raccoon stands or sits.
 */
@SideOnly(Side.CLIENT)
public final class RenderBlueJay extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/blue_jay.png"),
        SHINY = new ResourceLocation("mobrewind:textures/entity/blue_jay_shiny.png");
    private static final boolean ANGELICA_LOADED = Loader.isModLoaded("angelica");
    private boolean shinyPassActive;

    public RenderBlueJay() {
        this(new ModelBlueJay());
    }

    private RenderBlueJay(ModelBlueJay model) {
        super(model, .2F);
        setRenderPassModel(model);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            endShinyPass();
            state.restore();
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.9F, .9F, .9F);
        if (e.ridingEntity instanceof EntityRaccoon) onRaccoon((EntityRaccoon) e.ridingEntity, partial);
    }

    /**
     * Alex's Mobs puts it at the raccoon model's body, a little forward as it stands: the body's pivot as the raccoon
     * model poses it, standing, sitting and leaning, from the root at 24 pixels.
     */
    private static void onRaccoon(EntityRaccoon raccoon, float partial) {
        float beg = raccoon.prevBegProgress + (raccoon.begProgress - raccoon.prevBegProgress) * partial;
        float stand0 = raccoon.prevStandProgress + (raccoon.standProgress - raccoon.prevStandProgress) * partial;
        float sit = raccoon.prevSitProgress + (raccoon.sitProgress - raccoon.prevSitProgress) * partial;
        float stand = Math.max(Math.max(beg, stand0) - sit, 0);
        double bodyY = (24 - 11 + sit * 4 / 5 - stand * 3 / 5 + 1) / 16, bodyZ = .5 / 16;
        double pitch = Math.toRadians(stand * -70 / 5 + sit * -10 / 5 + 10), forward = -.1 + stand * .1;
        GL11.glTranslatef(0, -1.03F - sit * .01F, 0);
        GL11.glTranslated(0, bodyY - forward * Math.sin(pitch), bodyZ + forward * Math.cos(pitch));
    }

    /** Its sheen while it follows its feeder, pulsing, full bright and see-through as Alex's Mobs' layer. */
    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        endShinyPass();
        if (pass != 0 || ((EntityBlueJay) e).getFeedTime() <= 0) return -1;
        if (ANGELICA_LOADED) {
            AngelicaShaderCompat.beginEntityEyesPass();
            shinyPassActive = true;
        }
        bindTexture(SHINY);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GL11.glAlphaFunc(GL11.GL_GREATER, .003921569F);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        float age = e.ticksExisted + partial;
        GL11.glColor4f(1, 1, 1, (float) (1 + Math.sin(age * .3F)) * .1F + .8F);
        return 1;
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase e, int pass, float partial) {
        return -1;
    }

    private void endShinyPass() {
        if (!shinyPassActive) return;
        AngelicaShaderCompat.endSpecialRenderPass();
        shinyPassActive = false;
    }
}
