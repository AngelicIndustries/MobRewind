package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.renderer.entity.RenderArrow;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.ResourceLocation;

public final class RenderSharkToothArrow extends RenderArrow {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        "mobrewind:textures/entity/shark_tooth_arrow.png");

    @Override
    protected ResourceLocation getEntityTexture(EntityArrow arrow) {
        return TEXTURE;
    }
}
