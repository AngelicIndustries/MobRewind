/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ModelMooseHeadgear extends ModelBiped {

    private static ModelMooseHeadgear instance;

    public ModelMooseHeadgear() {
        super(.5F, 0, 64, 32);
        ModelRenderer left = new ModelRenderer(this, 3, 17);
        left.addBox(0, -5.5F, -4, 10, 6, 8, .5F);
        left.setRotationPoint(5, -8, 1);
        bipedHead.addChild(left);
        ModelRenderer right = new ModelRenderer(this, 3, 17);
        right.mirror = true;
        right.addBox(-10, -5.5F, -4, 10, 6, 8, .5F);
        right.setRotationPoint(-5, -8, 1);
        bipedHead.addChild(right);
        bipedHeadwear.showModel = false;
        bipedBody.showModel = false;
        bipedLeftArm.showModel = bipedRightArm.showModel = false;
        bipedLeftLeg.showModel = bipedRightLeg.showModel = false;
    }

    public static ModelMooseHeadgear forEntity(EntityLivingBase e) {
        if (instance == null) instance = new ModelMooseHeadgear();
        instance.isChild = e.isChild();
        instance.isSneak = e.isSneaking();
        instance.isRiding = e.ridingEntity != null;
        instance.heldItemRight = e.getHeldItem() == null ? 0 : 1;
        instance.heldItemLeft = 0;
        instance.aimedBow = false;
        return instance;
    }
}
