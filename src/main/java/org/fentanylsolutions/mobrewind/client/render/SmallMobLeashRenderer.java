package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLiving;

import org.lwjgl.opengl.GL11;

/** Adapts the legacy fixed-height leash strip to modern small-mob leash offsets. */
final class SmallMobLeashRenderer {

    private static final double STRIP_START_LIFT = 24.0D / 18.0D + 0.125D;
    private static final double STRIP_END_LIFT = 0.125D;

    static void render(EntityLiving source, double renderX, double renderY, double renderZ, float partialTicks,
        double sourceOffsetY, double sourceOffsetZ) {
        Entity holder = source.getLeashedToEntity();
        if (holder == null) return;
        Tessellator tessellator = Tessellator.instance;
        double holderYaw = interpolate(holder.prevRotationYaw, holder.rotationYaw, partialTicks * 0.5D) * Math.PI / 180;
        double holderPitch = interpolate(holder.prevRotationPitch, holder.rotationPitch, partialTicks * 0.5D) * Math.PI
            / 180;
        double yawCos = Math.cos(holderYaw);
        double yawSin = Math.sin(holderYaw);
        double pitchSin = Math.sin(holderPitch);
        if (holder instanceof EntityHanging) {
            yawCos = 0;
            yawSin = 0;
            pitchSin = -1;
        }
        double pitchCos = Math.cos(holderPitch);
        double holderX = interpolate(holder.prevPosX, holder.posX, partialTicks) - yawCos * 0.7D
            - yawSin * 0.5D * pitchCos;
        double holderY = interpolate(
            holder.prevPosY + holder.getEyeHeight() * 0.7D,
            holder.posY + holder.getEyeHeight() * 0.7D,
            partialTicks) - pitchSin * 0.5D - 0.25D;
        double holderZ = interpolate(holder.prevPosZ, holder.posZ, partialTicks) - yawSin * 0.7D
            + yawCos * 0.5D * pitchCos;
        double sourceX = interpolate(source.prevPosX, source.posX, partialTicks);
        double sourceY = interpolate(source.prevPosY, source.posY, partialTicks) + sourceOffsetY;
        double sourceZ = interpolate(source.prevPosZ, source.posZ, partialTicks) + sourceOffsetZ;
        renderY += sourceOffsetY - STRIP_START_LIFT;
        renderZ += sourceOffsetZ;
        double deltaX = holderX - sourceX;
        double deltaY = holderY - sourceY + STRIP_START_LIFT - STRIP_END_LIFT;
        double deltaZ = holderZ - sourceZ;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        drawStrip(tessellator, renderX, renderY, renderZ, deltaX, deltaY, deltaZ, false);
        drawStrip(tessellator, renderX, renderY, renderZ, deltaX, deltaY, deltaZ, true);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_CULL_FACE);
    }

    private static void drawStrip(Tessellator tessellator, double x, double y, double z, double deltaX, double deltaY,
        double deltaZ, boolean crossed) {
        tessellator.startDrawing(5);
        for (int i = 0; i <= 24; ++i) {
            if (i % 2 == 0) tessellator.setColorRGBA_F(0.5F, 0.4F, 0.3F, 1);
            else tessellator.setColorRGBA_F(0.35F, 0.28F, 0.21000001F, 1);
            float fraction = i / 24.0F;
            double curveY = y + deltaY * (fraction * fraction + fraction) * 0.5D + (24 - i) / 18.0D + 0.125D;
            if (crossed) {
                tessellator.addVertex(x + deltaX * fraction, curveY + 0.025D, z + deltaZ * fraction);
                tessellator.addVertex(x + deltaX * fraction + 0.025D, curveY, z + deltaZ * fraction + 0.025D);
            } else {
                tessellator.addVertex(x + deltaX * fraction, curveY, z + deltaZ * fraction);
                tessellator.addVertex(x + deltaX * fraction + 0.025D, curveY + 0.025D, z + deltaZ * fraction);
            }
        }
        tessellator.draw();
    }

    private static double interpolate(double previous, double current, double partialTick) {
        return previous + (current - previous) * partialTick;
    }

    private SmallMobLeashRenderer() {}
}
