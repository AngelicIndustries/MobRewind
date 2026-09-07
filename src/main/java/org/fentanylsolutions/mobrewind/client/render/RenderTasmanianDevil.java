/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelTasmanianDevil;
import org.fentanylsolutions.mobrewind.common.entity.EntityTasmanianDevil;

public final class RenderTasmanianDevil extends RenderLiving {

    private static final ResourceLocation NORMAL = new ResourceLocation(
        "mobrewind:textures/entity/tasmanian_devil.png"),
        ANGRY = new ResourceLocation("mobrewind:textures/entity/tasmanian_devil_angry.png");

    public RenderTasmanianDevil() {
        super(new ModelTasmanianDevil(), .3F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityTasmanianDevil p = (EntityTasmanianDevil) e;
        return p.getAnimation() == EntityTasmanianDevil.ANIMATION_HOWL && p.getAnimationTick() < 34 ? ANGRY : NORMAL;
    }
}
