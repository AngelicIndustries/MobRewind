/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.EnumSkyBlock;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import industries.angelic.mobrewind.client.model.ModelTiger;
import industries.angelic.mobrewind.common.entity.EntityTiger;

public final class RenderTiger extends RenderLiving {

    private static final ResourceLocation NORMAL = texture("tiger"), WHITE = texture("tiger_white"),
        ANGRY = texture("tiger_angry"), WHITE_ANGRY = texture("tiger_white_angry"), SLEEP = texture("tiger_sleeping"),
        WHITE_SLEEP = texture("tiger_white_sleeping"), EYES = texture("tiger_eyes"),
        WHITE_EYES = texture("tiger_white_eyes"), ANGRY_EYES = texture("tiger_angry_eyes");
    private float partial;

    public RenderTiger() {
        super(new ModelTiger(), .6F);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/tiger/" + name + ".png");
    }

    protected ResourceLocation getEntityTexture(Entity e) {
        EntityTiger a = (EntityTiger) e;
        return a.isSleeping() ? (a.isWhite() ? WHITE_SLEEP : SLEEP)
            : a.getRemainingPersistentAngerTime() > 0 ? (a.isWhite() ? WHITE_ANGRY : ANGRY)
                : (a.isWhite() ? WHITE : NORMAL);
    }

    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        float old = this.partial;
        this.partial = partial;
        try {
            EntityTiger a = (EntityTiger) e;
            shadowSize = .6F * MathHelper.clamp_float(
                1 - (a.prevStealthProgress + (a.stealthProgress - a.prevStealthProgress) * partial) * .1F,
                0,
                1);
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            this.partial = old;
            state.restore();
        }
    }

    protected void renderModel(EntityLivingBase e, float swing, float amount, float age, float yaw, float pitch,
        float scale) {
        EntityTiger a = (EntityTiger) e;
        float alpha = MathHelper.clamp_float(
            1 - (a.prevStealthProgress + (a.stealthProgress - a.prevStealthProgress) * partial) * .1F,
            0,
            1);
        if (alpha <= 0) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            if (alpha < 1) {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glAlphaFunc(GL11.GL_GREATER, 1F / 255);
                GL11.glColor4f(1, 1, 1, alpha);
            }
            super.renderModel(e, swing, amount, age, yaw, pitch, scale);
        } finally {
            state.restore();
        }
    }

    protected void renderEquippedItems(EntityLivingBase e, float partial) {
        EntityTiger a = (EntityTiger) e;
        if (a.isSleeping() || a.isInvisible()) return;
        int x = MathHelper.floor_double(a.posX), y = MathHelper.floor_double(a.posY),
            z = MathHelper.floor_double(a.posZ);
        if (!a.worldObj.getBlock(x, y, z)
            .isOpaqueCube()) y++;
        long t = a.worldObj.getWorldTime() % 24000;
        int light = a.worldObj.getSavedLightValue(EnumSkyBlock.Block, x, y, z);
        if (t < 13000 || t > 22000) light = Math.max(light, a.worldObj.getSavedLightValue(EnumSkyBlock.Sky, x, y, z));
        if (light >= 7 && a.getRemainingPersistentAngerTime() == 0) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            bindTexture(a.getRemainingPersistentAngerTime() > 0 ? ANGRY_EYES : a.isWhite() ? WHITE_EYES : EYES);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDepthMask(false);
            GL11.glColor4f(1, 1, 1, 1);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            float amount = a.prevLimbSwingAmount + (a.limbSwingAmount - a.prevLimbSwingAmount) * partial;
            AngelicaShaderCompat.emissive(
                () -> mainModel.render(
                    a,
                    a.limbSwing - a.limbSwingAmount * (1 - partial),
                    Math.min(1, amount),
                    a.ticksExisted + partial,
                    a.rotationYawHead - a.renderYawOffset,
                    a.prevRotationPitch + (a.rotationPitch - a.prevRotationPitch) * partial,
                    .0625F));
        } finally {
            state.restore();
        }
    }
}
