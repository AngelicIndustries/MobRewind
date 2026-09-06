/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.mobrewind.client.model.ModelBlobfish;
import org.fentanylsolutions.mobrewind.client.model.ModelBlobfishDepressurized;
import org.fentanylsolutions.mobrewind.common.entity.EntityBlobfish;
import org.lwjgl.opengl.GL11;

import com.geckolib.renderer.base.GlStateSnapshot;

public final class RenderBlobfish extends RenderLiving {

    private static final ResourceLocation NORMAL = new ResourceLocation("mobrewind:textures/entity/blobfish.png");
    private static final ResourceLocation BLOB = new ResourceLocation(
        "mobrewind:textures/entity/blobfish_depressurized.png");
    private final ModelBase normal = new ModelBlobfish(), blob = new ModelBlobfishDepressurized();

    public RenderBlobfish() {
        super(new ModelBlobfish(), .35F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ((EntityBlobfish) entity).isDepressurized() ? BLOB : NORMAL;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partial) {
        float scale = ((EntityBlobfish) entity).getBlobfishScale();
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    public void doRender(EntityLiving entity, double x, double y, double z, float yaw, float partial) {
        GlStateSnapshot state = GlStateSnapshot.capture();
        // Select before RenderLiving's setLivingAnimations/setRotationAngles, not inside its later scale hook.
        mainModel = ((EntityBlobfish) entity).isDepressurized() ? blob : normal;
        try {
            super.doRender(entity, x, y, z, yaw, partial);
        } finally {
            state.restore();
        }
    }
}
