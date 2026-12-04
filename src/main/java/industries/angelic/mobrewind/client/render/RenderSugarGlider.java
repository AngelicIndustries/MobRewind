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
import industries.angelic.mobrewind.client.model.ModelSugarGlider;
import industries.angelic.mobrewind.common.entity.EntitySugarGlider;

/** Alex's Mobs' sugar glider renderer: it turns onto the wall it clings to. */
@SideOnly(Side.CLIENT)
public final class RenderSugarGlider extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/sugar_glider.png");

    public RenderSugarGlider() {
        super(new ModelSugarGlider(), .35F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float partial) {
        EntitySugarGlider glider = (EntitySugarGlider) e;
        if (glider.ridingEntity != null) {
            super.rotateCorpse(e, age, yaw, partial);
            return;
        }
        float progress = MathHelper.clamp_float(
            (glider.prevAttachChangeProgress
                + (glider.attachChangeProgress - glider.prevAttachChangeProgress) * partial) * .2F,
            0,
            1);
        WallClingRotation
            .apply(glider.prevAttachment, glider.getAttachmentFacing(), progress, yaw, false, e.isChild() ? .2F : .4F);
        if (e.deathTime > 0) {
            float amount = Math.min(1, MathHelper.sqrt_float((e.deathTime + partial - 1) / 20 * 1.6F));
            GL11.glRotatef(amount * getDeathMaxRotation(e), 0, 0, 1);
        }
    }
}
