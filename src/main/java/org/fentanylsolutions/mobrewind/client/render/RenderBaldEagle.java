/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelBaldEagle;
import org.fentanylsolutions.mobrewind.common.entity.EntityBaldEagle;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

public final class RenderBaldEagle extends RenderLiving {

    private static final ResourceLocation BASE = new ResourceLocation("mobrewind:textures/entity/bald_eagle.png"),
        HOOD = new ResourceLocation("mobrewind:textures/entity/bald_eagle_hood.png");
    public static boolean handPass;
    public static int debugControlledDraws;
    private int lastQaTick = -1;

    public RenderBaldEagle() {
        super(new ModelBaldEagle(), .3F);
    }

    protected ResourceLocation getEntityTexture(Entity e) {
        return BASE;
    }

    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        EntityBaldEagle a = (EntityBaldEagle) e;
        Minecraft mc = Minecraft.getMinecraft();
        if (org.fentanylsolutions.mobrewind.MobRewind.isDebugMode() && a.isControlled()) debugControlledDraws++;
        if (org.fentanylsolutions.mobrewind.MobRewind.isDebugMode() && a.isControlled()
            && a.ticksExisted % 20 == 0
            && lastQaTick != a.ticksExisted
            && "1".equals(System.getenv("MOBREWIND_EAGLE_CLIENT_QA"))) {
            lastQaTick = a.ticksExisted;
            java.nio.FloatBuffer model = org.lwjgl.BufferUtils.createFloatBuffer(16),
                projection = org.lwjgl.BufferUtils.createFloatBuffer(16);
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, model);
            GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
            double[] vertex = { x, y + .4, z, 1 }, eye = new double[4], clip = new double[4];
            for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) eye[r] += model.get(c * 4 + r) * vertex[c];
            for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) clip[r] += projection.get(c * 4 + r) * eye[c];
            org.fentanylsolutions.mobrewind.MobRewind.LOG.info(
                "[EagleDrawQA] tick={} xyz={},{},{} eye={},{},{} ndc={},{},{} w={} hand={}",
                a.ticksExisted,
                x,
                y,
                z,
                eye[0],
                eye[1],
                eye[2],
                clip[0] / clip[3],
                clip[1] / clip[3],
                clip[2] / clip[3],
                clip[3],
                handPass);
        }
        if (!handPass && a.isPerched() && a.perchOwner() == mc.thePlayer && mc.gameSettings.thirdPersonView == 0)
            return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }

    protected void renderEquippedItems(EntityLivingBase e, float partial) {
        if (!((EntityBaldEagle) e).hasCap() || e.isInvisible()) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1, 1, 1, 1);
            bindTexture(HOOD);
            ((ModelBaldEagle) mainModel).renderPose(1 / 16F);
        } finally {
            state.restore();
        }
    }
}
