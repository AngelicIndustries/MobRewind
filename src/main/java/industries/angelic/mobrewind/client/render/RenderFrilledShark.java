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
import industries.angelic.mobrewind.client.model.ModelFrilledShark;
import industries.angelic.mobrewind.common.entity.EntityFrilledShark;

/**
 * Alex's Mobs' frilled shark renderer: its skin, paler depressurized, the kaiju's for Kamata-kun, and glowing teeth.
 */
@SideOnly(Side.CLIENT)
public final class RenderFrilledShark extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("frilled_shark"),
        DEPRESSURIZED = texture("frilled_shark_depressurized"), KAIJU = texture("frilled_shark_kaiju"),
        KAIJU_DEPRESSURIZED = texture("frilled_shark_kaiju_depressurized"), TEETH = texture("frilled_shark_teeth");

    public RenderFrilledShark() {
        this(new ModelFrilledShark());
    }

    private RenderFrilledShark(ModelFrilledShark model) {
        super(model, .4F);
        setRenderPassModel(AngelicaShaderCompat.eyes(model));
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityFrilledShark shark = (EntityFrilledShark) e;
        boolean pale = shark.isDepressurized();
        return shark.isKaiju() ? pale ? KAIJU_DEPRESSURIZED : KAIJU : pale ? DEPRESSURIZED : TEXTURE;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.85F, .85F, .85F);
    }

    /** Its teeth, full bright and see-through, as Alex's Mobs' flickering eyes layer. */
    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        if (pass != 0 || e.isInvisible()) return -1;
        bindTexture(TEETH);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
        GL11.glAlphaFunc(GL11.GL_GREATER, .003921569F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glColor4f(1, 1, 1, 1);
        return 1;
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase e, int pass, float partial) {
        return -1;
    }
}
