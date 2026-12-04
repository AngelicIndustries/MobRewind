/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelRainFrog;
import industries.angelic.mobrewind.common.entity.EntityRainFrog;

/** Alex's Mobs' rain frog renderer, in its three colours. */
@SideOnly(Side.CLIENT)
public final class RenderRainFrog extends RenderLiving {

    private static final ResourceLocation[] TEXTURES = { texture(0), texture(1), texture(2) };

    public RenderRainFrog() {
        super(new ModelRainFrog(), .2F);
    }

    private static ResourceLocation texture(int variant) {
        return new ResourceLocation("mobrewind:textures/entity/rain_frog/rain_frog_" + variant + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURES[((EntityRainFrog) e).getVariant()];
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.9F, .9F, .9F);
    }
}
