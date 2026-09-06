/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.mobrewind.common.item.ItemSombrero;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ModelSombrero extends ModelBiped {

    private static ModelSombrero playerModel;
    public final ModelRenderer crown, brim;

    public ModelSombrero(boolean silly) {
        super(.5F, 0, 128, 128);
        crown = new ModelRenderer(this, 0, 64);
        crown.addBox(-4, silly ? 7 : -11, -4, 8, 6, 8, .5F);
        brim = new ModelRenderer(this, 22, 73);
        brim.addBox(-11, silly ? 10 : -8, -11, 22, 3, 22, .5F);
        if (silly) {
            crown.rotateAngleX = brim.rotateAngleX = (float) Math.PI;
            crown.rotateAngleZ = brim.rotateAngleZ = (float) Math.PI * .1F;
        }
        bipedHead.addChild(crown);
        bipedHead.addChild(brim);
        bipedHeadwear.showModel = bipedBody.showModel = bipedLeftArm.showModel = bipedRightArm.showModel = bipedLeftLeg.showModel = bipedRightLeg.showModel = false;
    }

    public static ModelSombrero forEntity(EntityLivingBase entity) {
        if (playerModel == null) playerModel = new ModelSombrero(ItemSombrero.isAprilFools());
        playerModel.isChild = entity.isChild();
        playerModel.isSneak = entity.isSneaking();
        playerModel.isRiding = entity.ridingEntity != null;
        playerModel.heldItemRight = entity.getHeldItem() == null ? 0 : 1;
        playerModel.heldItemLeft = 0;
        playerModel.aimedBow = false;
        return playerModel;
    }
}
