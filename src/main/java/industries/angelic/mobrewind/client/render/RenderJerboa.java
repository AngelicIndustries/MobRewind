/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelJerboa;
import industries.angelic.mobrewind.common.entity.EntityJerboa;

/** Alex's Mobs' jerboa renderer, eyes shut while it naps. */
@SideOnly(Side.CLIENT)
public final class RenderJerboa extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("jerboa"), SLEEPING = texture("jerboa_sleeping");

    public RenderJerboa() {
        super(new ModelJerboa(), .1F);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/jerboa/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityJerboa) e).isSleeping() ? SLEEPING : TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(.8F, .8F, .8F);
    }
}
