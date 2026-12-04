/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;

/** Alex's Mobs' froststalker helmet: a frosted crest along the head and a horn swept back from the brow. */
public final class ModelFroststalkerHelmet extends ModelBiped {

    private static ModelFroststalkerHelmet instance;

    public ModelFroststalkerHelmet() {
        super(1, 0, 64, 64);
        ModelRenderer frost = new ModelRenderer(this, 0, 17);
        frost.addBox(-3, -10.2F, -2.8F, 6, 4, 9, 1);
        bipedHead.addChild(frost);
        ModelRenderer horn = new ModelRenderer(this, 29, 29);
        horn.addBox(-1, -7, 2, 2, 8, 2, .2F);
        horn.setRotationPoint(0, -6, -3);
        horn.rotateAngleX = 1.0472F;
        bipedHead.addChild(horn);
        bipedHeadwear.showModel = false;
        bipedBody.showModel = false;
        bipedLeftArm.showModel = bipedRightArm.showModel = false;
        bipedLeftLeg.showModel = bipedRightLeg.showModel = false;
    }

    public static ModelFroststalkerHelmet forEntity(EntityLivingBase e) {
        if (instance == null) instance = new ModelFroststalkerHelmet();
        instance.isChild = e.isChild();
        instance.isSneak = e.isSneaking();
        instance.isRiding = e.ridingEntity != null;
        instance.heldItemRight = e.getHeldItem() == null ? 0 : 1;
        instance.heldItemLeft = 0;
        instance.aimedBow = false;
        return instance;
    }
}
