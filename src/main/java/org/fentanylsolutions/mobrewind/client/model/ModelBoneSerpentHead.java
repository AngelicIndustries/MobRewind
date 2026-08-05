/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityBoneSerpent;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

public final class ModelBoneSerpentHead extends AdvancedEntityModel<EntityBoneSerpent> {

    private final AdvancedModelBox head;
    private final AdvancedModelBox hornLeft;
    private final AdvancedModelBox hornRight;
    private final AdvancedModelBox middleHorn;
    private final AdvancedModelBox headTop;
    private final AdvancedModelBox jaw;

    public ModelBoneSerpentHead() {
        texWidth = 128;
        texHeight = 128;

        head = box("head", 0, 16, 8);
        hornLeft = box("horn_left", 4.1F, -7, -1);
        head.addChild(hornLeft);
        setRotation(hornLeft, 0.6545F, 0.3927F, 0);
        hornLeft.setTextureOffset(61, 42)
            .addBox(-0.1F, -3, -5, 5, 5, 16, 0, false);

        hornRight = box("horn_right", -4.1F, -7, -1);
        head.addChild(hornRight);
        setRotation(hornRight, 0.6545F, -0.3927F, 0);
        hornRight.setTextureOffset(61, 42)
            .addBox(-4.9F, -3, -5, 5, 5, 16, 0, true);

        middleHorn = box("middle_horn", -2.9F, -6, -1);
        head.addChild(middleHorn);
        setRotation(middleHorn, 0.6545F, 0, 0);
        middleHorn.setTextureOffset(67, 67)
            .addBox(-0.1F, -4, -5, 6, 6, 22, 0, false);

        headTop = box("head_top", 0, -2.5F, 0);
        head.addChild(headTop);
        headTop.setTextureOffset(0, 0)
            .addBox(-9, -4.5F, -30, 18, 11, 30, 0, false);

        jaw = box("jaw", 0, 2.5F, -2);
        head.addChild(jaw);
        jaw.setTextureOffset(0, 42)
            .addBox(-8, -1.5F, -26, 16, 7, 28, 0, false);
        updateDefaultPose();
    }

    @Override
    public void setupAnim(EntityBoneSerpent serpent, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        head.rotateAngleX = headPitch * (float) Math.PI / 180;
        float walkSpeed = 0.35F;
        float walkDegree = 3;
        float idleSpeed = 0.1F;
        float idleDegree = 0.2F;
        float partialTick = MathHelper.clamp_float(ageInTicks - serpent.ticksExisted, 0, 1);
        float mouthOpenProgress = serpent.previousMouthOpenProgress
            + (serpent.mouthOpenProgress - serpent.previousMouthOpenProgress) * partialTick;
        progressRotationPrev(jaw, mouthOpenProgress, (float) Math.toRadians(28), 0, 0, 5);
        boolean holdingRider = serpent.riddenByEntity != null;
        if (!holdingRider) walk(jaw, idleSpeed * 0.5F, idleDegree * 0.3F, false, -1.2F, 0, ageInTicks, 1);
        head.rotationPointY += MathHelper.sin(limbSwing * walkSpeed) * limbSwingAmount * walkDegree
            - limbSwingAmount * walkDegree;
        if (!holdingRider) walk(jaw, walkSpeed, walkDegree * 0.03F, false, -1.2F, 0, limbSwing, limbSwingAmount);
        head.rotationPointY += MathHelper.sin(ageInTicks * idleSpeed) * idleDegree - idleDegree;
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.<BasicModelPart>singletonList(head);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays.asList(head, hornLeft, hornRight, middleHorn, headTop, jaw);
    }

    private AdvancedModelBox box(String name, float x, float y, float z) {
        AdvancedModelBox box = new AdvancedModelBox(this, name);
        box.setPos(x, y, z);
        return box;
    }

    private static void setRotation(AdvancedModelBox box, float x, float y, float z) {
        box.rotateAngleX = x;
        box.rotateAngleY = y;
        box.rotateAngleZ = z;
    }
}
