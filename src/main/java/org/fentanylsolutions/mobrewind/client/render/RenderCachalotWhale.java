/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelCachalotWhale;
import org.fentanylsolutions.mobrewind.common.entity.EntityCachalotWhale;

public final class RenderCachalotWhale extends RenderLiving {

    private static final ResourceLocation NORMAL = texture(""), SLEEP = texture("_sleeping"),
        ALBINO = texture("_albino"), ALBINO_SLEEP = texture("_albino_sleeping");

    public RenderCachalotWhale() {
        super(new ModelCachalotWhale(), 4.2F);
    }

    private static ResourceLocation texture(String suffix) {
        return new ResourceLocation("mobrewind:textures/entity/cachalot/cachalot_whale" + suffix + ".png");
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        EntityCachalotWhale w = (EntityCachalotWhale) e;
        boolean sleep = w.isSleeping() || w.isBeached();
        return w.isAlbino() ? (sleep ? ALBINO_SLEEP : ALBINO) : (sleep ? SLEEP : NORMAL);
    }
}
