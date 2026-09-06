/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ModelFrontierCap extends ModelBiped {

    private static ModelFrontierCap instance;
    private final ModelRenderer tail;

    public ModelFrontierCap() {
        super(.5F, 0, 64, 64);
        ModelRenderer hat = new ModelRenderer(this, 32, 32);
        hat.addBox(-4, -10.5F, -4, 8, 4, 8, .5F);
        bipedHead.addChild(hat);
        tail = new ModelRenderer(this, 36, 46);
        tail.addBox(-1.5F, -.3F, -1.5F, 3, 13, 3, .5F);
        tail.setRotationPoint(4.4F, -7.5F, 4.5F);
        hat.addChild(tail);
        bipedHeadwear.showModel = bipedBody.showModel = false;
        bipedLeftArm.showModel = bipedRightArm.showModel = bipedLeftLeg.showModel = bipedRightLeg.showModel = false;
    }

    public static ModelFrontierCap forEntity(EntityLivingBase entity) {
        if (instance == null) instance = new ModelFrontierCap();
        instance.isChild = entity.isChild();
        instance.isSneak = entity.isSneaking();
        instance.isRiding = entity.ridingEntity != null;
        instance.heldItemRight = entity.getHeldItem() == null ? 0 : 1;
        instance.heldItemLeft = 0;
        instance.aimedBow = false;
        return instance;
    }

    @Override
    public void setRotationAngles(float swing, float amount, float age, float yaw, float pitch, float scale,
        Entity entity) {
        super.setRotationAngles(swing, amount, age, yaw, pitch, scale, entity);
        tail.rotateAngleX = .19565141F + amount * (float) Math.toRadians(80)
            + (float) Math.cos(swing * .3) * .2F * amount;
        tail.rotateAngleY = -.039095375F + amount * (float) Math.toRadians(10)
            - (float) Math.cos(swing * .4) * .3F * amount;
        tail.rotateAngleZ = -.11728612F + amount * (float) Math.toRadians(10);
    }
}
