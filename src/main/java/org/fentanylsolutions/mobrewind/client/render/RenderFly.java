/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelFly;
import org.fentanylsolutions.mobrewind.common.entity.EntityFly;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderFly extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(MobRewind.MODID, "textures/entity/fly.png");

    public RenderFly() {
        super(new ModelFly(), 0.2F);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            if (((EntityFly) entity).isInNether()) {
                double age = entity.ticksExisted + partialTicks;
                float vibrate = 0.025F;
                x += Math.sin(age * 2.17D) * vibrate;
                y += Math.sin(age * 2.83D + 1.2D) * vibrate;
                z += Math.sin(age * 3.41D + 2.4D) * vibrate;
                yaw += (float) (Math.cos(age * 7D) * Math.PI * 0.9D);
            }
            super.doRender(entity, x, y, z, yaw, partialTicks);
        } finally {
            state.restore();
        }
    }

    @Override
    protected void func_110827_b(EntityLiving p_110827_1_, double p_110827_2_, double p_110827_4_, double p_110827_6_,
        float p_110827_8_, float p_110827_9_) {
        SmallMobLeashRenderer.render(
            p_110827_1_,
            p_110827_2_,
            p_110827_4_,
            p_110827_6_,
            p_110827_9_,
            p_110827_1_.getEyeHeight() * 0.5D,
            p_110827_1_.width * 0.2D);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
