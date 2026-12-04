/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.EntityLivingBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The 3D armor models of Alex's Mobs' later armor, one shared instance each, posed for whoever wears it. */
@SideOnly(Side.CLIENT)
public final class AlexsArmorModels {

    private static ModelBiped noveltyHat, flyingFishBoots, rockyChestplate, unsettlingKimono;

    private AlexsArmorModels() {}

    public static ModelBiped get(String id, EntityLivingBase wearer) {
        ModelBiped model;
        switch (id) {
            case "novelty_hat":
                if (noveltyHat == null) noveltyHat = new ModelNoveltyHat();
                model = noveltyHat;
                break;
            case "flying_fish_boots":
                if (flyingFishBoots == null) flyingFishBoots = new ModelFlyingFishBoots();
                model = flyingFishBoots;
                break;
            case "rocky_chestplate":
                if (rockyChestplate == null) rockyChestplate = new ModelRockyChestplate();
                model = rockyChestplate;
                break;
            case "unsettling_kimono":
                if (unsettlingKimono == null) unsettlingKimono = new ModelUnsettlingKimono();
                model = unsettlingKimono;
                break;
            default:
                return null;
        }
        model.isChild = wearer.isChild();
        model.isSneak = wearer.isSneaking();
        model.isRiding = wearer.ridingEntity != null && wearer.ridingEntity.shouldRiderSit();
        model.heldItemRight = wearer.getHeldItem() == null ? 0 : 1;
        model.heldItemLeft = 0;
        model.aimedBow = false;
        return model;
    }

    static void showOnly(ModelBiped model, boolean head, boolean body, boolean arms, boolean legs) {
        model.bipedHeadwear.showModel = false;
        model.bipedHead.showModel = head;
        model.bipedBody.showModel = body;
        model.bipedLeftArm.showModel = model.bipedRightArm.showModel = arms;
        model.bipedLeftLeg.showModel = model.bipedRightLeg.showModel = legs;
    }
}
