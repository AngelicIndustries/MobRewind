/* Derived from Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;

public final class ModelSpikedTurtleShell extends ModelBiped {

    private static ModelSpikedTurtleShell instance;

    public ModelSpikedTurtleShell() {
        super(.5F, 0, 64, 32);
        ModelRenderer left = new ModelRenderer(this, 34, 15), right = new ModelRenderer(this, 34, 15);
        left.addBox(0, -9, -4.5F, 4, 1, 9, .5F);
        right.addBox(-4, -9, -4.5F, 4, 1, 9, .5F);
        bipedHead.addChild(left);
        bipedHead.addChild(right);
        bipedHeadwear.showModel = bipedBody.showModel = bipedLeftArm.showModel = bipedRightArm.showModel = bipedLeftLeg.showModel = bipedRightLeg.showModel = false;
    }

    public static ModelSpikedTurtleShell forEntity(EntityLivingBase e) {
        if (instance == null) instance = new ModelSpikedTurtleShell();
        instance.isChild = e.isChild();
        instance.isSneak = e.isSneaking();
        instance.isRiding = e.ridingEntity != null;
        instance.heldItemLeft = 0;
        instance.heldItemRight = e.getHeldItem() == null ? 0 : 1;
        instance.aimedBow = false;
        return instance;
    }
}
