/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

import com.geckolib.renderer.base.GlStateSnapshot;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelCatfishLarge;
import industries.angelic.mobrewind.client.model.ModelCatfishMedium;
import industries.angelic.mobrewind.client.model.ModelCatfishSmall;
import industries.angelic.mobrewind.common.entity.EntityCatfish;

/** Alex's Mobs' catfish renderer: a model and texture for each size, mouth open as it spits. */
@SideOnly(Side.CLIENT)
public final class RenderCatfish extends RenderLiving {

    private static final String[] SIZES = { "small", "medium", "large" };
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[3], SPIT = new ResourceLocation[3];
    static {
        for (int i = 0; i < 3; i++) {
            TEXTURES[i] = new ResourceLocation("mobrewind:textures/entity/catfish_" + SIZES[i] + ".png");
            SPIT[i] = new ResourceLocation("mobrewind:textures/entity/catfish_" + SIZES[i] + "_spit.png");
        }
    }

    private final ModelBase[] models = { new ModelCatfishSmall(), new ModelCatfishMedium(), new ModelCatfishLarge() };

    public RenderCatfish() {
        super(new ModelCatfishSmall(), .5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityCatfish catfish = (EntityCatfish) e;
        return (catfish.isSpitting() ? SPIT : TEXTURES)[catfish.getCatfishSize()];
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        mainModel = models[((EntityCatfish) e).getCatfishSize()];
        GlStateSnapshot state = GlStateSnapshot.capture();
        try {
            super.doRender(e, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}
