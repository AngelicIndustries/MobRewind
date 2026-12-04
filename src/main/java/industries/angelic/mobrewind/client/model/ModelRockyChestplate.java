/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' rock shell chestplate: a rocky roller's shell on the back and plates over the shoulders. */
@SideOnly(Side.CLIENT)
public final class ModelRockyChestplate extends ModelBiped {

    private static final float INFLATE = .7F;

    public ModelRockyChestplate() {
        super(.25F, 0, 64, 64);
        ModelRenderer body = new ModelRenderer(this);
        body.setTextureOffset(0, 0)
            .addBox(-5, -.5F, -2, 10, 13, 9, INFLATE);
        body.setTextureOffset(0, 23)
            .addBox(-4, .5F, 6, 8, 11, 4, INFLATE);
        body.setTextureOffset(25, 34)
            .addBox(-2, -.5F, 6, 4, 13, 4, INFLATE);
        bipedBody.addChild(body);
        ModelRenderer left = new ModelRenderer(this);
        left.setRotationPoint(-1, 2, 0);
        left.setTextureOffset(25, 23)
            .addBox(-1, -5, -2.1F, 6, 4, 6, INFLATE);
        left.setTextureOffset(0, 39)
            .addBox(0, -7.1F, -1.1F, 7, 6, 4, INFLATE);
        bipedLeftArm.addChild(left);
        ModelRenderer right = new ModelRenderer(this);
        right.setRotationPoint(1, 2, 0);
        right.mirror = true;
        right.setTextureOffset(25, 23)
            .addBox(-5, -5, -2.1F, 6, 4, 6, INFLATE);
        right.setTextureOffset(0, 39)
            .addBox(-7, -7.1F, -1.1F, 7, 6, 4, INFLATE);
        bipedRightArm.addChild(right);
        AlexsArmorModels.showOnly(this, false, true, true, false);
    }
}
