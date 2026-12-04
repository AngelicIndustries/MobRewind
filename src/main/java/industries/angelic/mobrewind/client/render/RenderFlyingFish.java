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
import industries.angelic.mobrewind.client.model.ModelFlyingFish;
import industries.angelic.mobrewind.common.entity.EntityFlyingFish;

/** Alex's Mobs' flying fish renderer, its three colours. */
@SideOnly(Side.CLIENT)
public final class RenderFlyingFish extends RenderLiving {

    private static final ResourceLocation[] VARIANTS = { texture(0), texture(1), texture(2) };

    public RenderFlyingFish() {
        super(new ModelFlyingFish(), .2F);
    }

    private static ResourceLocation texture(int variant) {
        return new ResourceLocation("mobrewind:textures/entity/flying_fish_" + variant + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        int variant = ((EntityFlyingFish) e).getVariant();
        return VARIANTS[variant >= 0 && variant < VARIANTS.length ? variant : 0];
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.8F, .8F, .8F);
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
