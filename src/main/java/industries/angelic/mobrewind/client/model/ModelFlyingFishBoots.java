/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' flying fish boots: a flying fish strapped under each foot, fins spread. */
@SideOnly(Side.CLIENT)
public final class ModelFlyingFishBoots extends ModelBiped {

    public ModelFlyingFishBoots() {
        super(.5F, 1, 64, 64);
        bipedRightLeg.addChild(boot(true, -.1F));
        bipedLeftLeg.addChild(boot(false, .1F));
        AlexsArmorModels.showOnly(this, false, false, false, true);
    }

    private ModelRenderer boot(boolean right, float x) {
        ModelRenderer boot = new ModelRenderer(this);
        boot.setRotationPoint(x, 10, 0);
        boot.mirror = right;
        boot.setTextureOffset(18, 12)
            .addBox(right ? -1.9F : -2.1F, -3, -2, 4, 3, 4, .3F);
        boot.setTextureOffset(0, 25)
            .addBox(0, -2, 2, 0, 4, 5);
        boot.setTextureOffset(0, 0)
            .addBox(-2.5F, 0, -5, 5, 2, 9);
        boot.addChild(fin(right, 9, 47, right ? -2.5F : 2.5F, right ? -.5672F : .5672F));
        boot.addChild(fin(right, 0, 42, right ? 2.5F : -2.5F, right ? .5672F : -.5672F));
        return boot;
    }

    private ModelRenderer fin(boolean mirror, int u, int v, float x, float yaw) {
        ModelRenderer fin = new ModelRenderer(this, u, v);
        fin.mirror = mirror;
        fin.setRotationPoint(x, 1, -3);
        fin.rotateAngleY = yaw;
        fin.addBox(0, -3, 0, 0, 4, 8);
        return fin;
    }
}
