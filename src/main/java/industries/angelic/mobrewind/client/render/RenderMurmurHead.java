/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelMurmurHead;
import industries.angelic.mobrewind.client.model.ModelMurmurNeck;
import industries.angelic.mobrewind.common.entity.EntityMurmurHead;

/**
 * Alex's Mobs' murmur head renderer. It draws the neck too, from the body's shoulders up to the head, as block-long
 * segments that bend toward the head, each lit where it is.
 */
@SideOnly(Side.CLIENT)
public final class RenderMurmurHead extends RenderLiving {

    private static final int MAX_NECK_SEGMENTS = 128;
    private static final ModelMurmurNeck NECK = new ModelMurmurNeck();

    public RenderMurmurHead() {
        super(new ModelMurmurHead(), .3F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityMurmurHead) e).isAngry() ? RenderMurmur.TEXTURE_ANGRY : RenderMurmur.TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.85F, .85F, .85F);
    }

    /** It goes red with its body as it dies, but stays upright. */
    @Override
    protected float getDeathMaxRotation(EntityLivingBase e) {
        return 0;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        super.doRender(e, x, y, z, yaw, partial);
        EntityMurmurHead head = (EntityMurmurHead) e;
        if (head.isInvisible()) return;
        float headYaw = head.prevRenderYawOffset
            + MathHelper.wrapAngleTo180_float(head.renderYawOffset - head.prevRenderYawOffset) * partial;
        Vec3 bottom = head.getNeckBottom(partial), top = head.getNeckTop(partial);
        double ux = top.xCoord - bottom.xCoord, uy = top.yCoord - bottom.yCoord, uz = top.zCoord - bottom.zCoord;
        GL11.glPushMatrix();
        // From the head down to the body's shoulders, the neck's foot.
        GL11.glTranslated(x - ux, y - uy - .5, z - uz);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        bindEntityTexture(head);
        double cx = 0, cy = 0, cz = 0;
        for (int i = 0; i < MAX_NECK_SEGMENTS; i++) {
            double lx = ux - cx, ly = uy - cy, lz = uz - cz, left = Math.sqrt(lx * lx + ly * ly + lz * lz);
            if (left <= .2) break;
            double step = Math.min(left, 1), sx = lx, sy = ly, sz = lz;
            if (step >= 1) {
                sx = bend(lx);
                sy = bend(ly);
                sz = bend(lz);
            }
            double length = Math.sqrt(sx * sx + sy * sy + sz * sz) / step;
            double nx = cx + sx / length, ny = cy + sy / length, nz = cz + sz / length;
            int light = head.worldObj.getLightBrightnessForSkyBlocks(
                MathHelper.floor_double(bottom.xCoord + cx),
                MathHelper.floor_double(bottom.yCoord + cy),
                MathHelper.floor_double(bottom.zCoord + cz),
                0);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
            neckSegment(head, cx, cy, cz, nx, ny, nz, headYaw);
            cx = nx;
            cy = ny;
            cz = nz;
        }
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    /** Alex's Mobs' bend: long legs of the way to the head shrink toward it, so the neck curves up into the head. */
    private static double bend(double d) {
        double abs = Math.abs(d);
        return Math.signum(d) * MathHelper.clamp_double(Math.pow(abs, .1), .01 * abs, abs);
    }

    private static void neckSegment(EntityMurmurHead head, double fx, double fy, double fz, double tx, double ty,
        double tz, float yaw) {
        double sx = fx - tx, sy = fy - ty, sz = fz - tz, across = Math.sqrt(sx * sx + sz * sz);
        float rotY = (float) Math.toDegrees(Math.atan2(sx, sz));
        float rotX = (float) -Math.toDegrees(Math.atan2(sy, across)) - 90;
        GL11.glPushMatrix();
        GL11.glTranslated(fx, fy, fz);
        NECK.setAttributes((float) Math.sqrt(sx * sx + sy * sy + sz * sz), rotX, rotY, yaw);
        NECK.render(head, 0, 0, 0, 0, 0, 1 / 16F);
        GL11.glPopMatrix();
    }
}
