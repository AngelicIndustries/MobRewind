/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelSkelewag;
import industries.angelic.mobrewind.common.entity.EntitySkelewag;

/** Alex's Mobs' skelewag renderer, its two kinds. */
@SideOnly(Side.CLIENT)
public final class RenderSkelewag extends RenderLiving {

    private static final ResourceLocation TEXTURE_0 = new ResourceLocation("mobrewind:textures/entity/skelewag_0.png"),
        TEXTURE_1 = new ResourceLocation("mobrewind:textures/entity/skelewag_1.png");

    public RenderSkelewag() {
        super(new ModelSkelewag(), .5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntitySkelewag) e).getVariant() == 1 ? TEXTURE_1 : TEXTURE_0;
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
