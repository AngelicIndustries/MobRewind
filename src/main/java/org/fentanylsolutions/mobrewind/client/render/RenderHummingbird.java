/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.client.model.ModelHummingbird;
import org.fentanylsolutions.mobrewind.common.entity.EntityHummingbird;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderHummingbird extends RenderLiving {

    private static final ResourceLocation[] TEXTURES = { texture("hummingbird_0.png"), texture("hummingbird_1.png"),
        texture("hummingbird_2.png") };

    public RenderHummingbird() {
        super(new ModelHummingbird(), 0.15F);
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
    protected void preRenderCallback(EntityLivingBase entity, float partialTick) {
        GL11.glScalef(0.75F, 0.75F, 0.75F);
    }

    @Override
    protected void func_110827_b(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        SmallMobLeashRenderer.render(entity, x, y, z, partialTicks, entity.getEyeHeight() * 0.6D, entity.width * 0.4D);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        int variant = ((EntityHummingbird) entity).getVariant();
        return TEXTURES[Math.max(0, Math.min(TEXTURES.length - 1, variant))];
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(MobRewind.MODID, "textures/entity/" + name);
    }
}
