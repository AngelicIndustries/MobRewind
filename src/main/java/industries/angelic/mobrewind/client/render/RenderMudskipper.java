/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelMudskipper;
import industries.angelic.mobrewind.common.entity.EntityMudskipper;

/** Alex's Mobs' mudskipper renderer: its mouth agape when it spits, eats or squares up. */
@SideOnly(Side.CLIENT)
public final class RenderMudskipper extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/mudskipper.png"),
        SPIT = new ResourceLocation("mobrewind:textures/entity/mudskipper_spit.png");

    public RenderMudskipper() {
        super(new ModelMudskipper(), .25F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityMudskipper) e).isMouthOpen() ? SPIT : TEXTURE;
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
