/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelMoose;
import org.fentanylsolutions.mobrewind.common.entity.EntityMoose;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderMoose extends RenderLiving {

    private static final ResourceLocation NORMAL = new ResourceLocation("mobrewind:textures/entity/moose.png"),
        ANTLERED = new ResourceLocation("mobrewind:textures/entity/moose_antlered.png"),
        SNOW = new ResourceLocation("mobrewind:textures/entity/moose_snowy.png"),
        SNOW_ANTLERED = new ResourceLocation("mobrewind:textures/entity/moose_snowy_antlered.png");

    public RenderMoose() {
        super(new ModelMoose(), .8F);
        setRenderPassModel(mainModel);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityMoose m = (EntityMoose) e;
        return m.isAntlered() && !m.isChild() ? ANTLERED : NORMAL;
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        EntityMoose m = (EntityMoose) e;
        if (pass != 0 || !m.isSnowy() || m.isInvisible()) return -1;
        bindTexture(m.isAntlered() && !m.isChild() ? SNOW_ANTLERED : SNOW);
        GL11.glColor4f(1, 1, 1, 1);
        return 1;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            GL11.glDisable(GL11.GL_CULL_FACE);
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}
