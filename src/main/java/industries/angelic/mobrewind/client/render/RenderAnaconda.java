/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelAnaconda;
import industries.angelic.mobrewind.common.entity.EntityAnaconda;
import industries.angelic.mobrewind.common.entity.EntityAnacondaPart;

/** Alex's Mobs' anaconda renderer: the head as a mob, then its seven segments where the head placed them. */
@SideOnly(Side.CLIENT)
public final class RenderAnaconda extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("anaconda"), SHEDDING = texture("anaconda_shedding"),
        YELLOW = texture("anaconda_yellow"), YELLOW_SHEDDING = texture("anaconda_yellow_shedding");
    private final ModelAnaconda neck = new ModelAnaconda(EntityAnacondaPart.Type.NECK),
        body = new ModelAnaconda(EntityAnacondaPart.Type.BODY), tail = new ModelAnaconda(EntityAnacondaPart.Type.TAIL);

    public RenderAnaconda() {
        super(new ModelAnaconda(EntityAnacondaPart.Type.HEAD), .3F);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityAnaconda anaconda = (EntityAnaconda) e;
        return anaconda.isYellow() ? anaconda.isShedding() ? YELLOW_SHEDDING : YELLOW
            : anaconda.isShedding() ? SHEDDING : TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        float scale = ((EntityAnaconda) e).scale();
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partial);
            state.restore();
            EntityAnaconda head = (EntityAnaconda) entity;
            if (head.isInvisible()) return;
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            double hx = mix(head.lastTickPosX, head.posX, partial), hy = mix(head.lastTickPosY, head.posY, partial),
                hz = mix(head.lastTickPosZ, head.posZ, partial);
            float scale = head.scale();
            for (EntityAnacondaPart part : head.getSegments()) {
                double px = x + mix(part.lastTickPosX, part.posX, partial) - hx,
                    py = y + mix(part.lastTickPosY, part.posY, partial) - hy,
                    pz = z + mix(part.lastTickPosZ, part.posZ, partial) - hz;
                GL11.glPushMatrix();
                try {
                    GL11.glTranslated(px, py, pz);
                    GL11.glRotatef(
                        180 - part.prevRotationYaw
                            - MathHelper.wrapAngleTo180_float(part.rotationYaw - part.prevRotationYaw) * partial,
                        0,
                        1,
                        0);
                    GL11.glRotatef(
                        part.prevRotationPitch + (part.rotationPitch - part.prevRotationPitch) * partial,
                        1,
                        0,
                        0);
                    if (head.deathTime > 0) GL11.glRotatef(deathProgress(head, partial) * 90, 0, 0, 1);
                    GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                    GL11.glScalef(-scale, -scale, scale);
                    GL11.glTranslatef(0, -1.5078125F, 0);
                    bindTexture(getEntityTexture(head));
                    GL11.glColor4f(1, head.hurtTime > 0 ? .5F : 1, head.hurtTime > 0 ? .5F : 1, 1);
                    model(part.getPartType()).render(part, 0, 0, head.ticksExisted + partial, 0, 0, .0625F);
                    GL11.glColor4f(1, 1, 1, 1);
                } finally {
                    GL11.glPopMatrix();
                }
                if (RenderManager.debugBoundingBox) {
                    GL11.glDisable(GL11.GL_TEXTURE_2D);
                    GL11.glDisable(GL11.GL_LIGHTING);
                    RenderGlobal.drawOutlinedBoundingBox(
                        AxisAlignedBB.getBoundingBox(px - .4, py, pz - .4, px + .4, py + .8, pz + .4),
                        0xFFFFFF);
                    GL11.glEnable(GL11.GL_TEXTURE_2D);
                    GL11.glEnable(GL11.GL_LIGHTING);
                }
            }
        } finally {
            state.restore();
        }
    }

    private ModelAnaconda model(EntityAnacondaPart.Type type) {
        return type == EntityAnacondaPart.Type.NECK ? neck : type == EntityAnacondaPart.Type.TAIL ? tail : body;
    }

    private static float deathProgress(EntityLivingBase e, float partial) {
        return Math.min(1, MathHelper.sqrt_float((e.deathTime + partial - 1) / 20F * 1.6F));
    }

    private static double mix(double a, double b, float partial) {
        return a + (b - a) * partial;
    }
}
