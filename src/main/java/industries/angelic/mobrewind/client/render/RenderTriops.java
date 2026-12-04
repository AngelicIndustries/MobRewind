/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelTriops;
import industries.angelic.mobrewind.common.entity.EntityTriops;

/** Alex's Mobs' triops renderer, sized to the triops and smaller young. */
@SideOnly(Side.CLIENT)
public final class RenderTriops extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/triops.png");

    public RenderTriops() {
        super(new ModelTriops(), .2F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        EntityTriops triops = (EntityTriops) e;
        float scale = triops.getTriopsScale() * (triops.isChild() ? .65F : 1);
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}
