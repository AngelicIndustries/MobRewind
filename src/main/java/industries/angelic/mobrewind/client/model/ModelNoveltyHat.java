/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' novelty hat: a top hat with a drum on each side and pipes down the front. */
@SideOnly(Side.CLIENT)
public final class ModelNoveltyHat extends ModelBiped {

    public ModelNoveltyHat() {
        super(.5F, 0, 64, 64);
        ModelRenderer hat = new ModelRenderer(this);
        hat.setRotationPoint(0, -6, 0);
        hat.setTextureOffset(0, 30)
            .addBox(-4.5F, -5, -4.5F, 9, 6, 9);
        hat.setTextureOffset(31, 55)
            .addBox(4.5F, -2, -2.5F, 4, 5, 4);
        hat.mirror = true;
        hat.setTextureOffset(31, 55)
            .addBox(-8.5F, -2, -2.5F, 4, 5, 4);
        hat.mirror = false;
        hat.setTextureOffset(0, 46)
            .addBox(-5.5F, 1, -9.5F, 11, 0, 8);
        ModelRenderer pipes = new ModelRenderer(this, 0, 55);
        pipes.setRotationPoint(0, 2, -.5F);
        pipes.rotateAngleX = -.6545F;
        pipes.addBox(-7.5F, 0, 0, 15, 9, 0);
        hat.addChild(pipes);
        bipedHead.addChild(hat);
        AlexsArmorModels.showOnly(this, true, false, false, false);
    }
}
