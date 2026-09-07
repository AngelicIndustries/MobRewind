package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelStraddler;
import org.fentanylsolutions.mobrewind.client.model.ModelStradpole;
import org.fentanylsolutions.mobrewind.common.entity.EntityStraddler;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

/** Exact launcher larva layer at frames7..19, with source model-relative transform. */
public final class RenderStraddler extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/straddler.png");
    private final ModelStradpole pole = new ModelStradpole();

    public RenderStraddler() {
        super(new ModelStraddler(), .6F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(1.2F, 1.2F, 1.2F);
    }

    @Override
    protected void renderModel(EntityLivingBase e, float limb, float amount, float age, float yaw, float pitch,
        float scale) {
        super.renderModel(e, limb, amount, age, yaw, pitch, scale);
        EntityStraddler adult = (EntityStraddler) e;
        int tick = adult.getAnimationTick();
        if (e.isInvisible() || adult.getAnimation() != EntityStraddler.ANIMATION_LAUNCH || tick <= 6 || tick >= 20)
            return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        GL11.glPushMatrix();
        try {
            ModelStraddler model = (ModelStraddler) mainModel;
            model.root.postRender(scale);
            model.body.postRender(scale);
            float back = tick <= 15 ? (tick - 6) * .05F : .25F;
            GL11.glTranslatef(0, -2.5F + back * .5F, .35F + back);
            bindTexture(RenderStradpole.TEXTURE);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            pole.renderStatic(scale);
        } finally {
            GL11.glPopMatrix();
            state.restore();
        }
    }
}
