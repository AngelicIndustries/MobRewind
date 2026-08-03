/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;

public final class ModelRoadrunnerBoots extends ModelBiped {

    public ModelRoadrunnerBoots() {
        super(0.5F, 0, 64, 32);

        ModelRenderer rightFeather = new ModelRenderer(this, 20, 22);
        rightFeather.addBox(-3, -7.5F, 0, 3, 8, 0);
        rightFeather.setRotationPoint(-1.5F, 9.5F, 0.4F);
        setRotation(rightFeather, 0, 0.9773844F, -0.312763F);
        bipedRightLeg.addChild(rightFeather);

        ModelRenderer leftFeather = new ModelRenderer(this, 20, 22);
        leftFeather.mirror = true;
        leftFeather.addBox(0, -7.4F, 0, 3, 8, 0);
        leftFeather.setRotationPoint(1.5F, 9.5F, -0.4F);
        setRotation(leftFeather, 0, -0.9773844F, 0.312763F);
        bipedLeftLeg.addChild(leftFeather);
    }

    private static void setRotation(ModelRenderer model, float x, float y, float z) {
        model.rotateAngleX = x;
        model.rotateAngleY = y;
        model.rotateAngleZ = z;
    }
}
