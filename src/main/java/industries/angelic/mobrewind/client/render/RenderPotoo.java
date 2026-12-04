/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelPotoo;
import industries.angelic.mobrewind.common.entity.EntityPotoo;

/** Alex's Mobs' potoo renderer; on the viewer's own glove in first person it isn't drawn, as Alex's Mobs'. */
@SideOnly(Side.CLIENT)
public final class RenderPotoo extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/potoo.png");

    public RenderPotoo() {
        super(new ModelPotoo(), .35F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        Minecraft mc = Minecraft.getMinecraft();
        if (((EntityPotoo) e).perchOwner() == mc.thePlayer && mc.gameSettings.thirdPersonView == 0) return;
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}
