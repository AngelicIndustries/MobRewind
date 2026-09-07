package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelStradpole;

public final class RenderStradpole extends RenderLiving {

    static final ResourceLocation TEXTURE = new ResourceLocation("mobrewind:textures/entity/stradpole.png");

    public RenderStradpole() {
        super(new ModelStradpole(), .25F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }
}
