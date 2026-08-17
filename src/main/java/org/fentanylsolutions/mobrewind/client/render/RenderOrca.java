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
import org.fentanylsolutions.mobrewind.client.model.ModelOrca;
import org.fentanylsolutions.mobrewind.common.entity.EntityOrca;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class RenderOrca extends RenderLiving {

    private static final ResourceLocation[] TEXTURES = { texture("orca_ne.png"), texture("orca_nw.png"),
        texture("orca_se.png"), texture("orca_sw.png") };
    private int lastTraceEntity = -1;
    private int lastTraceTick = -1;

    public RenderOrca() {
        super(new ModelOrca(), 1);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        EntityOrca orca = (EntityOrca) entity;
        if (orca.isTraceOrca() && orca.ticksExisted <= 1200
            && (lastTraceEntity != orca.getEntityId() || lastTraceTick != orca.ticksExisted)) {
            lastTraceEntity = orca.getEntityId();
            lastTraceTick = orca.ticksExisted;
            MobRewind.LOG.info(
                "[ORCATRACE17] RENDER id={} name={} tick={} renderPos=({},{},{}) renderYaw={} partial={} entityPos=({},{},{}) lastTickPos=({},{},{}) yaw=(prev={},travel={},prevBody={},body={},prevHead={},head={}) pitch={}->{}",
                orca.getEntityId(),
                orca.getCustomNameTag(),
                orca.ticksExisted,
                x,
                y,
                z,
                yaw,
                partialTicks,
                orca.posX,
                orca.posY,
                orca.posZ,
                orca.lastTickPosX,
                orca.lastTickPosY,
                orca.lastTickPosZ,
                orca.prevRotationYaw,
                orca.rotationYaw,
                orca.prevRenderYawOffset,
                orca.renderYawOffset,
                orca.prevRotationYawHead,
                orca.rotationYawHead,
                orca.prevRotationPitch,
                orca.rotationPitch);
        }
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partialTicks);
        } finally {
            state.restore();
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTick) {
        GL11.glScalef(1.3F, 1.3F, 1.3F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        int variant = ((EntityOrca) entity).getVariant();
        return TEXTURES[Math.max(0, Math.min(TEXTURES.length - 1, variant))];
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(MobRewind.MODID, "textures/entity/" + name);
    }
}
