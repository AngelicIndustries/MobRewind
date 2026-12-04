/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelMurmurNeck;
import industries.angelic.mobrewind.client.model.ModelTendonClaw;
import industries.angelic.mobrewind.common.entity.EntityTendonSegment;

/**
 * Alex's Mobs' tendon whip tendon: a thin murmur neck reaching from the whip's tip, or the tendon before, toward the
 * creature it lashes, the claw at its tip opening as it flies and closing as it strikes. An enchanted whip's tendons
 * glint.
 */
@SideOnly(Side.CLIENT)
public final class RenderTendonSegment extends Render {

    private static final ResourceLocation CLAW_TEXTURE = new ResourceLocation(
        "mobrewind:textures/entity/tendon_whip_claw.png"),
        GLINT = new ResourceLocation("minecraft:textures/misc/enchanted_item_glint.png");
    private static final ModelTendonClaw CLAW = new ModelTendonClaw();
    private static final ModelMurmurNeck NECK = new ModelMurmurNeck();
    private static final int MAX_SEGMENTS = 128;
    /** The neck and claw models' pivots sit this far above their origin, which drawing takes back off. */
    private static final double PIVOT = .75;

    private static double lerp(float partial, double from, double to) {
        return from + (to - from) * partial;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        EntityTendonSegment tendon = (EntityTendonSegment) entity;
        Entity from = tendon.getFrom();
        if (from == null) return;
        double sx = lerp(partial, entity.lastTickPosX, entity.posX),
            sy = lerp(partial, entity.lastTickPosY, entity.posY), sz = lerp(partial, entity.lastTickPosZ, entity.posZ);
        float progress = (tendon.prevProgress + (tendon.getProgress() - tendon.prevProgress) * partial)
            / EntityTendonSegment.MAX_EXTEND_TIME;
        Vec3 prior = priorPosition(tendon, from, partial);
        Vec3 back = Vec3.createVectorHelper(prior.xCoord - sx, prior.yCoord - sy, prior.zCoord - sz);
        Vec3 tip = Vec3.createVectorHelper(
            back.xCoord * (1 - progress),
            back.yCoord * (1 - progress),
            back.zCoord * (1 - progress));
        GL11.glPushMatrix();
        GL11.glTranslated(x, y - PIVOT, z);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        draw(tendon, back, tip, progress, sx, sy, sz, false);
        if (tendon.hasGlint()) glint(tendon, back, tip, progress, sx, sy, sz, partial);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    private void draw(EntityTendonSegment tendon, Vec3 back, Vec3 tip, float progress, double sx, double sy, double sz,
        boolean glint) {
        if (!glint) bindTexture(RenderMurmur.TEXTURE);
        double cx = back.xCoord, cy = back.yCoord, cz = back.zCoord;
        for (int i = 0; i < MAX_SEGMENTS; i++) {
            double lx = tip.xCoord - cx, ly = tip.yCoord - cy, lz = tip.zCoord - cz,
                left = Math.sqrt(lx * lx + ly * ly + lz * lz);
            if (left <= .01) break;
            double step = Math.min(left, .5), bx = bend(lx), by = bend(ly), bz = bend(lz),
                length = Math.sqrt(bx * bx + by * by + bz * bz);
            double nx = cx + bx / length * step, ny = cy + by / length * step, nz = cz + bz / length * step;
            if (!glint) light(tendon, sx + cx, sy + cy, sz + cz);
            neck(cx, cy, cz, nx, ny, nz);
            cx = nx;
            cy = ny;
            cz = nz;
        }
        if (!tendon.hasClaw() && !tendon.isRetracting()) return;
        if (!glint) {
            bindTexture(CLAW_TEXTURE);
            light(tendon, sx + tip.xCoord, sy + tip.yCoord, sz + tip.zCoord);
        }
        GL11.glPushMatrix();
        GL11.glTranslated(tip.xCoord, tip.yCoord, tip.zCoord);
        float rotY = (float) Math.toDegrees(Math.atan2(tip.xCoord, tip.zCoord)), rotX = (float) -Math
            .toDegrees(Math.atan2(tip.yCoord, Math.sqrt(tip.xCoord * tip.xCoord + tip.zCoord * tip.zCoord)));
        CLAW.setAttributes(rotX, rotY, 1 - progress);
        CLAW.render(tendon, 0, 0, 0, 0, 0, 1 / 16F);
        GL11.glPopMatrix();
    }

    private static void neck(double fx, double fy, double fz, double tx, double ty, double tz) {
        double dx = fx - tx, dy = fy - ty, dz = fz - tz;
        float rotY = (float) Math.toDegrees(Math.atan2(dx, dz)),
            rotX = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))) - 90;
        GL11.glPushMatrix();
        GL11.glTranslated(fx, fy, fz);
        NECK.setAttributes((float) Math.sqrt(dx * dx + dy * dy + dz * dz), rotX, rotY, 0, .75F);
        NECK.render(null, 0, 0, 0, 0, 0, 1 / 16F);
        GL11.glPopMatrix();
    }

    private static void light(Entity entity, double x, double y, double z) {
        int light = entity.worldObj.getLightBrightnessForSkyBlocks(
            MathHelper.floor_double(x),
            MathHelper.floor_double(y),
            MathHelper.floor_double(z),
            0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
    }

    /** Alex's Mobs' bend: long legs of the way to the tip shrink toward it, so the tendon curls in. */
    private static double bend(double d) {
        double abs = Math.abs(d);
        return Math.signum(d) * MathHelper.clamp_double(Math.pow(abs, .1), .05 * abs, abs);
    }

    private void glint(EntityTendonSegment tendon, Vec3 back, Vec3 tip, float progress, double sx, double sy, double sz,
        float partial) {
        bindTexture(GLINT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthFunc(GL11.GL_EQUAL);
        GL11.glDepthMask(false);
        GL11.glBlendFunc(GL11.GL_SRC_COLOR, GL11.GL_ONE);
        GL11.glColor4f(.38F, .19F, .608F, 1);
        for (int pass = 0; pass < 2; pass++) {
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glPushMatrix();
            try {
                GL11.glLoadIdentity();
                GL11.glScalef(1 / 3F, 1 / 3F, 1 / 3F);
                GL11.glRotatef(30 - pass * 60, 0, 0, 1);
                GL11.glTranslatef(0, (tendon.ticksExisted + partial) * (.001F + pass * .003F) * 20, 0);
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
                draw(tendon, back, tip, progress, sx, sy, sz, true);
            } finally {
                GL11.glMatrixMode(GL11.GL_TEXTURE);
                GL11.glPopMatrix();
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
            }
        }
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glDepthMask(true);
        GL11.glDepthFunc(GL11.GL_LEQUAL);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_BLEND);
    }

    /**
     * Where the tendon before it is drawn, or for a first tendon the whip's tip: in first person low at the right of
     * the view, swaying with the swing, else at the holder's right hand.
     */
    private Vec3 priorPosition(EntityTendonSegment tendon, Entity from, float partial) {
        double x = lerp(partial, from.lastTickPosX, from.posX), z = lerp(partial, from.lastTickPosZ, from.posZ);
        double feet = lerp(partial, from.lastTickPosY, from.posY) - from.yOffset;
        if (!(from instanceof EntityLivingBase) || !tendon.isCreator(from))
            return Vec3.createVectorHelper(x, lerp(partial, from.lastTickPosY, from.posY), z);
        if (!(from instanceof EntityPlayer)) return Vec3.createVectorHelper(x, feet + from.height * .6, z);
        EntityPlayer player = (EntityPlayer) from;
        float swing = MathHelper.sin(MathHelper.sqrt_float(player.getSwingProgress(partial)) * (float) Math.PI);
        Minecraft mc = Minecraft.getMinecraft();
        if (player == mc.thePlayer && mc.gameSettings.thirdPersonView == 0) {
            Vec3 hand = Vec3.createVectorHelper(-.3, -.6, .7);
            hand.rotateAroundX((float) -Math.toRadians(lerp(partial, player.prevRotationPitch, player.rotationPitch)));
            hand.rotateAroundY((float) -Math.toRadians(lerp(partial, player.prevRotationYaw, player.rotationYaw)));
            hand.rotateAroundY(swing * .5F);
            hand.rotateAroundX(-swing * .7F);
            return Vec3.createVectorHelper(x + hand.xCoord, feet + 1.62 + hand.yCoord, z + hand.zCoord);
        }
        double body = Math.toRadians(lerp(partial, player.prevRenderYawOffset, player.renderYawOffset));
        double sin = Math.sin(body), cos = Math.cos(body);
        return Vec3.createVectorHelper(
            x - cos * .35 - sin * .2,
            feet + .884 + (player.isSneaking() ? -.1875 : 0),
            z - sin * .35 + cos * .2);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return CLAW_TEXTURE;
    }
}
