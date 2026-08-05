/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelBoneSerpentBody;
import org.fentanylsolutions.mobrewind.client.model.ModelBoneSerpentHead;
import org.fentanylsolutions.mobrewind.client.model.ModelBoneSerpentTail;
import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;
import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpentPart;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderBoneSerpent extends RenderLiving {

    private static final ResourceLocation HEAD_TEXTURE = texture("bone_serpent_head.png");
    private static final ResourceLocation BODY_TEXTURE = texture("bone_serpent_mid.png");
    private static final ResourceLocation TAIL_TEXTURE = texture("bone_serpent_tail.png");

    private final ModelBoneSerpentBody bodyModel = new ModelBoneSerpentBody();
    private final ModelBoneSerpentTail tailModel = new ModelBoneSerpentTail();

    public RenderBoneSerpent() {
        super(new ModelBoneSerpentHead(), 0.3F);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partialTicks);
            EntityBoneSerpent serpent = (EntityBoneSerpent) entity;
            renderSegments(serpent, x, y, z, partialTicks);
            if (RenderManager.debugBoundingBox && !serpent.isInvisible()) {
                renderSegmentHitboxes(serpent, x, y, z, partialTicks);
            }
        } finally {
            state.restore();
        }
    }

    private void renderSegments(EntityBoneSerpent serpent, double x, double y, double z, float partialTicks) {
        double parentX = interpolate(serpent.lastTickPosX, serpent.posX, partialTicks);
        double parentY = interpolate(serpent.lastTickPosY, serpent.posY, partialTicks);
        double parentZ = interpolate(serpent.lastTickPosZ, serpent.posZ, partialTicks);
        float limbAmount = serpent.prevLimbSwingAmount
            + (serpent.limbSwingAmount - serpent.prevLimbSwingAmount) * partialTicks;
        float limbSwing = serpent.limbSwing - serpent.limbSwingAmount * (1 - partialTicks);
        float age = serpent.ticksExisted + partialTicks;

        for (EntityBoneSerpentPart part : serpent.getSegments()) {
            if (!part.isActive()) continue;
            double partX = interpolate(part.lastTickPosX, part.posX, partialTicks);
            double partY = interpolate(part.lastTickPosY, part.posY, partialTicks);
            double partZ = interpolate(part.lastTickPosZ, part.posZ, partialTicks);
            float partYaw = interpolateRotation(part.prevRotationYaw, part.rotationYaw, partialTicks);
            float partPitch = part.prevRotationPitch + (part.rotationPitch - part.prevRotationPitch) * partialTicks;

            GL11.glPushMatrix();
            GL11.glTranslated(x + partX - parentX, y + partY - parentY, z + partZ - parentZ);
            GL11.glRotatef(180 - partYaw, 0, 1, 0);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glScalef(-1, -1, 1);
            GL11.glTranslatef(0, -1.5F, -0.0078125F);
            bindTexture(part.isTail() ? TAIL_TEXTURE : BODY_TEXTURE);
            if (serpent.hurtTime > 0 || serpent.deathTime > 0) GL11.glColor4f(1, 0.5F, 0.5F, 1);
            if (part.isTail()) {
                tailModel.render(part, limbSwing, limbAmount, age, 0, partPitch, 0.0625F);
            } else {
                bodyModel.render(part, limbSwing, limbAmount, age, 0, partPitch, 0.0625F);
            }
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    /** RenderManager only knows about the parent entity, so transient multipart boxes need drawing explicitly. */
    private static void renderSegmentHitboxes(EntityBoneSerpent serpent, double x, double y, double z,
        float partialTicks) {
        double parentX = interpolate(serpent.lastTickPosX, serpent.posX, partialTicks);
        double parentY = interpolate(serpent.lastTickPosY, serpent.posY, partialTicks);
        double parentZ = interpolate(serpent.lastTickPosZ, serpent.posZ, partialTicks);

        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        for (EntityBoneSerpentPart part : serpent.getSegments()) {
            if (!part.isActive()) continue;
            double partX = x + interpolate(part.lastTickPosX, part.posX, partialTicks) - parentX;
            double partY = y + interpolate(part.lastTickPosY, part.posY, partialTicks) - parentY;
            double partZ = z + interpolate(part.lastTickPosZ, part.posZ, partialTicks) - parentZ;
            double radius = part.width / 2;
            AxisAlignedBB hitbox = AxisAlignedBB.getBoundingBox(
                partX - radius,
                partY,
                partZ - radius,
                partX + radius,
                partY + part.height,
                partZ + radius);
            RenderGlobal.drawOutlinedBoundingBox(hitbox, 0xFFFFFF);
        }
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(true);
    }

    @Override
    public void doRenderShadowAndFire(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        super.doRenderShadowAndFire(entity, x, y, z, yaw, partialTicks);
        EntityBoneSerpent serpent = (EntityBoneSerpent) entity;
        double parentX = interpolate(serpent.lastTickPosX, serpent.posX, partialTicks);
        double parentY = interpolate(serpent.lastTickPosY, serpent.posY, partialTicks);
        double parentZ = interpolate(serpent.lastTickPosZ, serpent.posZ, partialTicks);
        for (EntityBoneSerpentPart part : serpent.getSegments()) {
            if (!part.isActive()) continue;
            double partX = interpolate(part.lastTickPosX, part.posX, partialTicks);
            double partY = interpolate(part.lastTickPosY, part.posY, partialTicks);
            double partZ = interpolate(part.lastTickPosZ, part.posZ, partialTicks);
            super.doRenderShadowAndFire(
                part,
                x + partX - parentX,
                y + partY - parentY,
                z + partZ - parentZ,
                yaw,
                partialTicks);
        }
    }

    private static double interpolate(double previous, double current, float partialTicks) {
        return previous + (current - previous) * partialTicks;
    }

    private static float interpolateRotation(float previous, float current, float partialTicks) {
        return previous + MathHelper.wrapAngleTo180_float(current - previous) * partialTicks;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return HEAD_TEXTURE;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(MobRewind.MODID, "textures/entity/" + name);
    }
}
