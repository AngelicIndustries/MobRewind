/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelFly;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderFly extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(MobRewind.MODID, "textures/entity/fly.png");
    private static final double LEASH_STRIP_START_LIFT = 24.0D / 18.0D + 0.125D;
    private static final double LEASH_STRIP_END_LIFT = 0.125D;

    public RenderFly() {
        super(new ModelFly(), 0.2F);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partialTicks);
        } finally {
            state.restore();
        }
    }

    @Override
    protected void func_110827_b(EntityLiving p_110827_1_, double p_110827_2_, double p_110827_4_, double p_110827_6_,
        float p_110827_8_, float p_110827_9_) {
        Entity entity = p_110827_1_.getLeashedToEntity();

        if (entity != null) {
            Tessellator tessellator = Tessellator.instance;
            double d3 = interpolate(
                (double) entity.prevRotationYaw,
                (double) entity.rotationYaw,
                (double) (p_110827_9_ * 0.5F)) * 0.01745329238474369D;
            double d4 = interpolate(
                (double) entity.prevRotationPitch,
                (double) entity.rotationPitch,
                (double) (p_110827_9_ * 0.5F)) * 0.01745329238474369D;
            double d5 = Math.cos(d3);
            double d6 = Math.sin(d3);
            double d7 = Math.sin(d4);

            if (entity instanceof EntityHanging) {
                d5 = 0.0D;
                d6 = 0.0D;
                d7 = -1.0D;
            }

            double d8 = Math.cos(d4);
            double d9 = interpolate(entity.prevPosX, entity.posX, (double) p_110827_9_) - d5 * 0.7D - d6 * 0.5D * d8;
            double d10 = interpolate(
                entity.prevPosY + (double) entity.getEyeHeight() * 0.7D,
                entity.posY + (double) entity.getEyeHeight() * 0.7D,
                (double) p_110827_9_) - d7 * 0.5D - 0.25D;
            double d11 = interpolate(entity.prevPosZ, entity.posZ, (double) p_110827_9_) - d6 * 0.7D + d5 * 0.5D * d8;
            double flyOffsetY = p_110827_1_.getEyeHeight() * 0.5D;
            double flyOffsetZ = p_110827_1_.width * 0.2D;
            double d13 = interpolate(p_110827_1_.prevPosX, p_110827_1_.posX, (double) p_110827_9_);
            double d14 = interpolate(p_110827_1_.prevPosY, p_110827_1_.posY, (double) p_110827_9_) + flyOffsetY;
            double d15 = interpolate(p_110827_1_.prevPosZ, p_110827_1_.posZ, (double) p_110827_9_) + flyOffsetZ;
            // The legacy strip adds a large fixed lift at its first vertex. Cancel it so the visual endpoint matches
            // the source Fly's leash offset, then compensate the interpolation delta to retain the holder endpoint.
            p_110827_4_ += flyOffsetY - LEASH_STRIP_START_LIFT;
            p_110827_6_ += flyOffsetZ;
            double d16 = (double) ((float) (d9 - d13));
            double d17 = (double) ((float) (d10 - d14 + LEASH_STRIP_START_LIFT - LEASH_STRIP_END_LIFT));
            double d18 = (double) ((float) (d11 - d15));
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            boolean flag = true;
            double d19 = 0.025D;
            tessellator.startDrawing(5);
            int i;
            float f2;

            for (i = 0; i <= 24; ++i) {
                if (i % 2 == 0) {
                    tessellator.setColorRGBA_F(0.5F, 0.4F, 0.3F, 1.0F);
                } else {
                    tessellator.setColorRGBA_F(0.35F, 0.28F, 0.21000001F, 1.0F);
                }

                f2 = (float) i / 24.0F;
                tessellator.addVertex(
                    p_110827_2_ + d16 * (double) f2 + 0.0D,
                    p_110827_4_ + d17 * (double) (f2 * f2 + f2) * 0.5D
                        + (double) ((24.0F - (float) i) / 18.0F + 0.125F),
                    p_110827_6_ + d18 * (double) f2);
                tessellator.addVertex(
                    p_110827_2_ + d16 * (double) f2 + 0.025D,
                    p_110827_4_ + d17 * (double) (f2 * f2 + f2) * 0.5D
                        + (double) ((24.0F - (float) i) / 18.0F + 0.125F)
                        + 0.025D,
                    p_110827_6_ + d18 * (double) f2);
            }

            tessellator.draw();
            tessellator.startDrawing(5);

            for (i = 0; i <= 24; ++i) {
                if (i % 2 == 0) {
                    tessellator.setColorRGBA_F(0.5F, 0.4F, 0.3F, 1.0F);
                } else {
                    tessellator.setColorRGBA_F(0.35F, 0.28F, 0.21000001F, 1.0F);
                }

                f2 = (float) i / 24.0F;
                tessellator.addVertex(
                    p_110827_2_ + d16 * (double) f2 + 0.0D,
                    p_110827_4_ + d17 * (double) (f2 * f2 + f2) * 0.5D
                        + (double) ((24.0F - (float) i) / 18.0F + 0.125F)
                        + 0.025D,
                    p_110827_6_ + d18 * (double) f2);
                tessellator.addVertex(
                    p_110827_2_ + d16 * (double) f2 + 0.025D,
                    p_110827_4_ + d17 * (double) (f2 * f2 + f2) * 0.5D
                        + (double) ((24.0F - (float) i) / 18.0F + 0.125F),
                    p_110827_6_ + d18 * (double) f2 + 0.025D);
            }

            tessellator.draw();
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_CULL_FACE);
        }
    }

    private static double interpolate(double previous, double current, double partialTick) {
        return previous + (current - previous) * partialTick;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
