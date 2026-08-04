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

public final class ModelBoneSerpentTail extends AdvancedEntityModel<EntityBoneSerpentPart> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox tail;

    public ModelBoneSerpentTail() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setPos(0, 24, 0);
        tail = new AdvancedModelBox(this, "tail");
        tail.setPos(0, -4.75F, 0);
        root.addChild(tail);
        tail.setTextureOffset(0, 0)
            .addBox(-5, -5.25F, -8, 10, 10, 16, 0, false);
        tail.setTextureOffset(0, 27)
            .addBox(-1, -6.25F, -8, 2, 1, 16, 0, false);
        updateDefaultPose();
    }

    @Override
    public void setupAnim(EntityBoneSerpentPart part, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        tail.rotateAngleX = headPitch * (float) Math.PI / 180;
        tail.rotateAngleY = netHeadYaw * (float) Math.PI / 180;
        float offset = part.getBodyIndex() + 1;
        tail.rotationPointY += MathHelper.sin(limbSwing * 0.35F - offset) * limbSwingAmount * 3 - limbSwingAmount * 3;
        tail.rotationPointY += MathHelper.sin(ageInTicks * 0.2F - offset) * 0.7F - 0.7F;
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.<BasicModelPart>singletonList(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays.asList(root, tail);
    }
}
