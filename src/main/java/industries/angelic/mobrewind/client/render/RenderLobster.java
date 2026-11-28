/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

import com.geckolib.renderer.base.GlStateSnapshot;

import industries.angelic.mobrewind.client.model.ModelLobster;
import industries.angelic.mobrewind.common.entity.EntityLobster;

public final class RenderLobster extends RenderLiving {

    private static final ResourceLocation[] TEXTURES = new ResourceLocation[6];
    static {
        for (int i = 0; i < 6; i++) TEXTURES[i] = new ResourceLocation(
            "mobrewind:textures/entity/lobster_" + EntityLobster.variantName(i) + ".png");
    }

    public RenderLobster() {
        super(new ModelLobster(), .25F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURES[((EntityLobster) entity).getVariant()];
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(entity, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}
