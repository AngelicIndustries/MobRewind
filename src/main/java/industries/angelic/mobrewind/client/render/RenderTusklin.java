/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelTusklin;
import industries.angelic.mobrewind.common.entity.EntityTusklin;

/** Alex's Mobs' tusklin renderer, with its saddle and pig shoes drawn over it. */
@SideOnly(Side.CLIENT)
public final class RenderTusklin extends RenderLiving {

    private static final ResourceLocation TEXTURE = texture("tusklin"), SADDLE = texture("tusklin_saddle"),
        HOOVES = texture("tusklin_hooves");

    public RenderTusklin() {
        super(new ModelTusklin(), 1);
        setRenderPassModel(mainModel);
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation("mobrewind:textures/entity/tusklin/" + name + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase e, int pass, float partial) {
        EntityTusklin tusklin = (EntityTusklin) e;
        if (pass == 0 && tusklin.isSaddled()) {
            bindTexture(SADDLE);
            return 1;
        }
        if (pass == 1 && tusklin.getShoes() != null) {
            bindTexture(HOOVES);
            return 1;
        }
        return -1;
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase e, int pass, float partial) {
        return -1;
    }
}
