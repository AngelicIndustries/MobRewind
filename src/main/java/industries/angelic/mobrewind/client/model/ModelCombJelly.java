/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityCombJelly;

/**
 * Alex's Mobs' comb jelly model: a bell with a body inside that throbs, tips as it drifts and slumps over on land.
 * Inflated a little, it carries the rainbow stripes.
 */
public class ModelCombJelly extends AdvancedEntityModel<EntityCombJelly> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox innerBody;

    public ModelCombJelly(float inflate) {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -13.0F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-5.0F, -2.0F, -5.0F, 10.0F, 15.0F, 10.0F, inflate, false);
        innerBody = new AdvancedModelBox(this, "inner_body");
        innerBody.setRotationPoint(0.0F, -3.0F, 0.0F);
        body.addChild(innerBody);
        innerBody.setTextureOffset(40, 6)
            .addBox(-3.0F, -1.0F, -3.0F, 6.0F, 13.0F, 6.0F, inflate, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, innerBody);
    }

    @Override
    public void setupAnim(EntityCombJelly entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float pitch = entity.prevJellyPitch + (entity.getJellyPitch() - entity.prevJellyPitch) * partialTick;
        float landProgress = entity.prevOnLandProgress
            + (entity.onLandProgress - entity.prevOnLandProgress) * partialTick;
        float girateSpeed = 0.1F * ageInTicks * (1.0F - landProgress * 0.2F);
        float widthScale = 0.95F + (float) Math.sin(girateSpeed) * 0.1F;
        float heightScale = 0.95F + (float) Math.cos(girateSpeed) * 0.1F;
        float squishedScale = widthScale - 0.1F * landProgress;
        body.setScale(squishedScale, heightScale, widthScale);
        innerBody.setScale(squishedScale, heightScale, widthScale);
        body.rotateAngleX = pitch * ((float) Math.PI / 180F) * (1.0F - landProgress * 0.2F);
        body.rotateAngleZ = landProgress * 0.2F * ((float) Math.PI / 2F);
        body.rotationPointY += landProgress * 1.85F;
        body.rotationPointY += Math.abs(pitch * 0.07F);
        body.rotationPointX += landProgress;
        bob(body, 0.1F, 1.0F, false, ageInTicks, 1.0F - landProgress * 0.2F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityCombJelly) entity, limbSwing, limbAmount, age, yaw, pitch);
        root.render(scale);
    }
}
