/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelRhinoceros;
import industries.angelic.mobrewind.common.entity.EntityRhinoceros;

/** Alex's Mobs' rhinoceros renderer: red-eyed while it fights, its horn tinted with the potion on it. */
@SideOnly(Side.CLIENT)
public final class RenderRhinoceros extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("rhinoceros"), ANGRY = texture("rhinoceros_angry"),
        POTION = texture("rhinoceros_potion");

    public RenderRhinoceros() {
        super(new ModelRhinoceros(), .9F);
        setRenderPassModel(mainModel);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/rhinoceros/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityRhinoceros) e).isAngry() ? ANGRY : TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(1.1F, 1.1F, 1.1F);
    }

    /** The potion on its horn, a second pass of the model over the horn texture in the potion's colour. */
    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        Potion potion = ((EntityRhinoceros) e).getHornPotion();
        if (pass != 0 || potion == null || e.isInvisible()) return -1;
        int color = potion.getLiquidColor();
        bindTexture(POTION);
        GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
        return 1;
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase e, int pass, float partial) {
        return -1;
    }

    @Override
    protected void renderEquippedItems(EntityLivingBase e, float partial) {
        GL11.glColor4f(1, 1, 1, 1);
        super.renderEquippedItems(e, partial);
    }
}
