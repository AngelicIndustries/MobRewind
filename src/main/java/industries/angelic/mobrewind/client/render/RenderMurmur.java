/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelMurmurBody;
import industries.angelic.mobrewind.client.model.ModelMurmurHead;
import industries.angelic.mobrewind.client.model.ModelMurmurNeck;
import industries.angelic.mobrewind.common.entity.EntityMurmur;

/** Alex's Mobs' murmur body renderer, angry while its head is; the head draws itself and its neck. */
@SideOnly(Side.CLIENT)
public final class RenderMurmur extends RenderLiving {

    static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/murmur.png"),
        TEXTURE_ANGRY = new ResourceLocation("mobrewind:textures/entity/murmur_angry.png");
    private static final ModelMurmurHead HEAD = new ModelMurmurHead();
    private static final ModelMurmurNeck NECK = new ModelMurmurNeck();

    public RenderMurmur() {
        super(new ModelMurmurBody(), .5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityMurmur) e).isAngry() ? TEXTURE_ANGRY : TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.85F, .85F, .85F);
    }

    /** Until its head reaches the client, a moment after it, it wears one drawn here. */
    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        super.doRender(e, x, y, z, yaw, partial);
        EntityMurmur body = (EntityMurmur) e;
        if (body.getHead() != null || body.isInvisible()) return;
        float bodyYaw = body.prevRenderYawOffset
            + MathHelper.wrapAngleTo180_float(body.renderYawOffset - body.prevRenderYawOffset) * partial;
        float age = handleRotationFloat(body, partial);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        rotateCorpse(body, age, bodyYaw, partial);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glScalef(-1, -1, 1);
        GL11.glTranslatef(0, -2.9F, 0);
        GL11.glScalef(.85F, .85F, .85F);
        bindEntityTexture(body);
        HEAD.renderStill(age, 1 / 16F);
        GL11.glTranslatef(0, .5F, 0);
        NECK.setAttributes(.5F, 0, 0, 0);
        NECK.render(body, 0, 0, age, 0, 0, 1 / 16F);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }
}
