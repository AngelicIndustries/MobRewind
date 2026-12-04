/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Alex's Mobs' rock shell chestplate rolled up: the shell with the shoulder plates folded over its sides. */
@SideOnly(Side.CLIENT)
public final class ModelRockyChestplateRolling extends ModelBase {

    private final ModelRenderer body, leftArm, rightArm;

    public ModelRockyChestplateRolling() {
        textureWidth = 64;
        textureHeight = 64;
        float y = -6.5F;
        body = new ModelRenderer(this);
        body.setRotationPoint(0, y, 0);
        body.setTextureOffset(0, 0)
            .addBox(-5, -.5F, -3, 10, 13, 9);
        body.setTextureOffset(0, 23)
            .addBox(-4, .5F, 6, 8, 11, 4);
        body.setTextureOffset(25, 34)
            .addBox(-2, -.5F, 6, 4, 13, 4);
        leftArm = new ModelRenderer(this);
        leftArm.setRotationPoint(6, 2 + y, 1);
        leftArm.rotateAngleZ = 1.5708F;
        leftArm.setTextureOffset(25, 23)
            .addBox(-3.5F, -1, -4.1F, 6, 4, 6);
        leftArm.setTextureOffset(0, 39)
            .addBox(-3, -3, -3.1F, 7, 6, 4);
        rightArm = new ModelRenderer(this);
        rightArm.setRotationPoint(-6, 1 + y, 1);
        rightArm.rotateAngleZ = -1.5708F;
        rightArm.mirror = true;
        rightArm.setTextureOffset(25, 23)
            .addBox(-3.5F, -1, -4.1F, 6, 4, 6);
        rightArm.setTextureOffset(0, 39)
            .addBox(-5.5F, -3, -3.1F, 7, 6, 4);
    }

    @Override
    public void render(Entity entity, float swing, float amount, float age, float yaw, float pitch, float scale) {
        body.render(scale);
        leftArm.render(scale);
        rightArm.render(scale);
    }
}
