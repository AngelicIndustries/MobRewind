/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.mobrewind.client.model.ModelFroststalker;
import industries.angelic.mobrewind.common.entity.EntityFroststalker;

/** Alex's Mobs' froststalker renderer, with and without its spikes. */
@SideOnly(Side.CLIENT)
public final class RenderFroststalker extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/froststalker.png"),
        NO_SPIKES = new ResourceLocation("mobrewind:textures/entity/froststalker_nospikes.png");

    public RenderFroststalker() {
        super(new ModelFroststalker(), .4F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntityFroststalker) e).hasSpikes() ? TEXTURE : NO_SPIKES;
    }
}
