/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelManedWolf;
import industries.angelic.mobrewind.common.entity.EntityManedWolf;

/** Alex's Mobs' maned wolf renderer, with the ender coat for one named Plummet or Ender. */
@SideOnly(Side.CLIENT)
public final class RenderManedWolf extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "mobrewind:textures/entity/maned_wolf/maned_wolf.png");
    private static final ResourceLocation TEXTURE_ENDER = new ResourceLocation(
        "mobrewind:textures/entity/maned_wolf/maned_wolf_ender.png");

    public RenderManedWolf() {
        super(new ModelManedWolf(), .45F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityManedWolf) e).isEnder() ? TEXTURE_ENDER : TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.85F, .85F, .85F);
    }
}
