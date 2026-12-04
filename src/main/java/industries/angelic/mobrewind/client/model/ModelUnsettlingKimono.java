/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' unsettling kimono: a murmur's long red robe and wide sleeves. */
@SideOnly(Side.CLIENT)
public final class ModelUnsettlingKimono extends ModelBiped {

    public ModelUnsettlingKimono() {
        super(.25F, 0, 64, 64);
        ModelRenderer robe = new ModelRenderer(this, 0, 0);
        robe.addBox(-4, 0, -2, 8, 17, 4, .75F);
        bipedBody.addChild(robe);
        ModelRenderer left = new ModelRenderer(this, 21, 18);
        left.setRotationPoint(-.5F, 0, 0);
        left.addBox(-1, -2, -2, 4, 16, 4, .6F);
        bipedLeftArm.addChild(left);
        ModelRenderer right = new ModelRenderer(this, 21, 18);
        right.setRotationPoint(.5F, 0, 0);
        right.mirror = true;
        right.addBox(-3, -2, -2, 4, 16, 4, .6F);
        bipedRightArm.addChild(right);
        AlexsArmorModels.showOnly(this, false, true, true, false);
    }
}
