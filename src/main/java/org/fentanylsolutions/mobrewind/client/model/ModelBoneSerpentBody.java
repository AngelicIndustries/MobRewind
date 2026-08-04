/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpentPart;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

public final class ModelBoneSerpentBody extends AdvancedEntityModel<EntityBoneSerpentPart> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox middleSection;

    public ModelBoneSerpentBody() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setPos(0, 24, 0);
        middleSection = new AdvancedModelBox(this, "middle_section");
        middleSection.setPos(0, -7.75F, 0);
        root.addChild(middleSection);
        middleSection.setTextureOffset(2, 50)
            .addBox(-2, -9.25F, -8, 4, 2, 16, 0, false);
        middleSection.setTextureOffset(0, 0)
            .addBox(-9, -7.25F, -8, 18, 15, 16, 0, false);
        updateDefaultPose();
    }

    @Override
    public void setupAnim(EntityBoneSerpentPart part, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        middleSection.rotateAngleX = headPitch * (float) Math.PI / 180;
        middleSection.rotateAngleY = netHeadYaw * (float) Math.PI / 180;
        float offset = (float) ((part.getBodyIndex() + 1) * Math.PI * 0.5D);
        middleSection.rotationPointY += MathHelper.sin(limbSwing * 0.35F - offset) * limbSwingAmount * 3
            - limbSwingAmount * 3;
        middleSection.rotationPointY += MathHelper.sin(ageInTicks * 0.2F - offset) * 0.7F - 0.7F;
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.<BasicModelPart>singletonList(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays.asList(root, middleSection);
    }
}
