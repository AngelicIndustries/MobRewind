/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ModelFedora extends ModelBiped {

    private static ModelFedora cached;
    public final ModelRenderer crown, brim;

    public ModelFedora() {
        super(.5F, 0, 64, 64);
        crown = new ModelRenderer(this, 0, 44);
        crown.setRotationPoint(0, -8, 0);
        crown.addBox(-3, -3.55F, -3, 6, 4, 6, .5F);
        brim = new ModelRenderer(this, 0, 32);
        brim.setRotationPoint(0, -8.05F, 0);
        brim.addBox(-5, -.5F, -5, 10, 1, 10, .5F);
        bipedHead.addChild(crown);
        bipedHead.addChild(brim);
        bipedHeadwear.showModel = bipedBody.showModel = bipedLeftArm.showModel = bipedRightArm.showModel = bipedLeftLeg.showModel = bipedRightLeg.showModel = false;
    }

    public static ModelFedora forEntity(EntityLivingBase e) {
        if (cached == null) cached = new ModelFedora();
        cached.isChild = e.isChild();
        cached.isSneak = e.isSneaking();
        cached.isRiding = e.ridingEntity != null;
        cached.heldItemRight = e.getHeldItem() == null ? 0 : 1;
        cached.heldItemLeft = 0;
        cached.aimedBow = false;
        return cached;
    }
}
