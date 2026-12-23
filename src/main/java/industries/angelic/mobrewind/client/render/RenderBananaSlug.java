/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelBananaSlug;
import industries.angelic.mobrewind.common.entity.EntityBananaSlug;

/** Alex's Mobs' banana slug renderer: its colour, its turn onto the face it climbs, and its fading slime trail. */
@SideOnly(Side.CLIENT)
public final class RenderBananaSlug extends RenderLiving {

    private static final ResourceLocation[] TEXTURES = { texture("banana_slug_0"), texture("banana_slug_1"),
        texture("banana_slug_2"), texture("banana_slug_3") };
    private static final ResourceLocation SLIME = texture("banana_slug_slime");

    public RenderBananaSlug() {
        super(new ModelBananaSlug(), .2F);
        setRenderPassModel(mainModel);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/banana_slug/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURES[((EntityBananaSlug) e).getVariant()];
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.9F, .9F, .9F);
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float partial) {
        EntityBananaSlug slug = (EntityBananaSlug) e;
        float progress = MathHelper.clamp_float(
            (slug.prevAttachChangeProgress + (slug.attachChangeProgress - slug.prevAttachChangeProgress) * partial)
                * .2F,
            0,
            1);
        WallClingRotation.apply(
            slug.prevAttachment,
            slug.getAttachmentFacing(),
            progress,
            yaw,
            slug.prevWallTurn + (slug.wallTurn - slug.prevWallTurn) * partial,
            slug.isChild() ? .2F : .4F);
        if (e.deathTime > 0) {
            float amount = Math.min(1, MathHelper.sqrt_float((e.deathTime + partial - 1) / 20 * 1.6F));
            GL11.glRotatef(amount * getDeathMaxRotation(e), 0, 0, 1);
        }
    }

    /** The slime trail, a second pass of the model over its own texture, fading in and out. */
    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        EntityBananaSlug slug = (EntityBananaSlug) e;
        if (pass != 0 || e.isInvisible()) return -1;
        float alpha = slug.prevTrailVisibility + (slug.trailVisibility - slug.prevTrailVisibility) * partial;
        if (alpha <= 0) return -1;
        bindTexture(SLIME);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, alpha);
        return 1;
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase e, int pass, float partial) {
        return -1;
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase e, float partial) {
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 1);
        super.renderEquippedItems(e, partial);
    }
}
