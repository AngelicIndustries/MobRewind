/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.Entity;

import org.fentanylsolutions.mobrewind.common.entity.EntityCrocodile;
import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

public final class ModelCrocodile extends AdvancedEntityModel<EntityCrocodile> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox leftLeg;
    public final AdvancedModelBox leftFoot;
    public final AdvancedModelBox rightLeg;
    public final AdvancedModelBox rightFoot;
    public final AdvancedModelBox leftArm;
    public final AdvancedModelBox leftHand;
    public final AdvancedModelBox rightArm;
    public final AdvancedModelBox rightHand;
    public final AdvancedModelBox tail1;
    public final AdvancedModelBox tail2;
    public final AdvancedModelBox tail3;
    public final AdvancedModelBox neck;
    public final AdvancedModelBox head;
    public final AdvancedModelBox crown;
    public final AdvancedModelBox leftUpperTeeth;
    public final AdvancedModelBox rightUpperTeeth;
    public final AdvancedModelBox jaw;
    public final AdvancedModelBox leftLowerTeeth;
    public final AdvancedModelBox rightLowerTeeth;

    private final ModelAnimator animator = ModelAnimator.create();
    private float partialTick;

    public ModelCrocodile() {
        texWidth = 256;
        texHeight = 256;

        root = box("root", 0, 24, 0);

        body = box("body", 0, -9, 0);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-8, -7, -13, 16, 12, 27, 0, false);

        leftLeg = box("left_leg", 8, 3, 10);
        body.addChild(leftLeg);
        leftLeg.setTextureOffset(0, 0)
            .addBox(-2, -2, -5, 5, 8, 8, 0, false);

        leftFoot = box("left_foot", 2, 6, -3);
        leftLeg.addChild(leftFoot);
        leftFoot.setTextureOffset(45, 42)
            .addBox(-2, -0.01F, -5, 5, 0, 6, 0, false);

        rightLeg = box("right_leg", -8, 3, 10);
        body.addChild(rightLeg);
        rightLeg.setTextureOffset(0, 0)
            .addBox(-3, -2, -5, 5, 8, 8, 0, true);

        rightFoot = box("right_foot", -2, 6, -3);
        rightLeg.addChild(rightFoot);
        rightFoot.setTextureOffset(45, 42)
            .addBox(-3, -0.01F, -5, 5, 0, 6, 0, true);

        leftArm = box("left_arm", 9, 1, -9);
        body.addChild(leftArm);
        leftArm.setTextureOffset(0, 40)
            .addBox(-2, -2, -2, 4, 10, 4, 0, false);

        leftHand = box("left_hand", 0, 8, 1);
        leftArm.addChild(leftHand);
        leftHand.setTextureOffset(0, 17)
            .addBox(-2, -0.01F, -7, 6, 0, 7, 0, false);

        rightArm = box("right_arm", -9, 1, -9);
        body.addChild(rightArm);
        rightArm.setTextureOffset(0, 40)
            .addBox(-2, -2, -2, 4, 10, 4, 0, true);

        rightHand = box("right_hand", 0, 8, 1);
        rightArm.addChild(rightHand);
        rightHand.setTextureOffset(0, 17)
            .addBox(-4, -0.01F, -7, 6, 0, 7, 0, true);

        tail1 = box("tail1", 0, 0, 16);
        body.addChild(tail1);
        tail1.setTextureOffset(0, 40)
            .addBox(-5, -5, -2, 10, 10, 24, 0, false);
        tail1.setTextureOffset(45, 51)
            .addBox(-5, -7, -2, 10, 2, 24, 0, false);

        tail2 = box("tail2", 0, 1, 24);
        tail1.addChild(tail2);
        tail2.setTextureOffset(62, 15)
            .addBox(-3, -3, -2, 6, 7, 25, 0, false);
        tail2.setTextureOffset(43, 78)
            .addBox(-2, -5, -2, 4, 2, 20, 0, false);

        tail3 = box("tail3", 0, 0, 18);
        tail2.addChild(tail3);
        tail3.setTextureOffset(0, 75)
            .addBox(0, -6, 0, 0, 10, 21, 0, false);

        neck = box("neck", 0, 0, -15);
        body.addChild(neck);
        neck.setTextureOffset(80, 89)
            .addBox(-6, -5, -10, 12, 10, 12, 0, false);
        neck.setTextureOffset(60, 0)
            .addBox(-4, -6, -10, 8, 1, 12, 0, false);

        head = box("head", 0, 1, -11);
        neck.addChild(head);
        head.setTextureOffset(72, 78)
            .addBox(-5, -4, -5, 10, 4, 6, 0, false);
        head.setTextureOffset(60, 14)
            .addBox(-4, -5, -5, 8, 1, 5, 0, false);
        head.setTextureOffset(22, 78)
            .addBox(-3, -4, -17, 6, 4, 12, 0, false);

        crown = box("crown", 0, -5, -2);
        head.addChild(crown);
        crown.setTextureOffset(49, 54)
            .addBox(-1.5F, -5, -2, 3, 5, 3, 0, false);

        leftUpperTeeth = box("left_upperteeth", 0, 0, -17);
        head.addChild(leftUpperTeeth);
        setRotation(leftUpperTeeth, 0, 0, -0.0873F);
        leftUpperTeeth.setTextureOffset(104, 23)
            .addBox(0, 0, -0.025F, 3, 2, 11, 0, false);

        rightUpperTeeth = box("right_upperteeth", 0, 0, -17);
        head.addChild(rightUpperTeeth);
        setRotation(rightUpperTeeth, 0, 0, 0.0873F);
        rightUpperTeeth.setTextureOffset(104, 23)
            .addBox(-3, 0, -0.025F, 3, 2, 11, 0, true);

        jaw = box("jaw", 0, 0, 0);
        head.addChild(jaw);
        jaw.setTextureOffset(100, 7)
            .addBox(-5.5F, -2, -6, 11, 5, 7, 0.001F, false);
        jaw.setTextureOffset(90, 48)
            .addBox(-3, 0, -17, 6, 3, 11, 0, false);

        leftLowerTeeth = box("left_lowerteeth", 0, 0, -17);
        jaw.addChild(leftLowerTeeth);
        setRotation(leftLowerTeeth, 0, 0, 0.0873F);
        leftLowerTeeth.setTextureOffset(105, 67)
            .addBox(0, -2, -0.025F, 3, 2, 11, 0, false);

        rightLowerTeeth = box("right_lowerteeth", 0, 0, -17);
        jaw.addChild(rightLowerTeeth);
        setRotation(rightLowerTeeth, 0, 0, -0.0873F);
        rightLowerTeeth.setTextureOffset(105, 67)
            .addBox(-3, -2, -0.025F, 3, 2, 11, 0, true);

        head.setShouldScaleChildren(true);
        updateDefaultPose();
    }

    @Override
    public void prepareMobModel(EntityCrocodile crocodile, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        EntityCrocodile crocodile = (EntityCrocodile) entity;
        if (crocodile.isChild()) {
            head.setScale(1.5F, 1.5F, 1.5F);
            GL11.glPushMatrix();
            GL11.glScalef(0.15F, 0.15F, 0.15F);
            GL11.glTranslatef(0, 8.5F, 0.125F);
            root.render(scale);
            GL11.glPopMatrix();
            head.setScale(1, 1, 1);
        } else {
            root.render(scale);
        }
    }

    @Override
    public void setupAnim(EntityCrocodile crocodile, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        animate(crocodile);

        boolean swimAnimate = crocodile.isInWater();
        float walkSpeed = 0.7F;
        float walkDegree = 0.7F;
        float swimSpeed = 1;
        float swimDegree = 0.2F;
        float swimProgress = lerp(partialTick, crocodile.prevSwimProgress, crocodile.swimProgress);
        float baskProgress = lerp(partialTick, crocodile.prevBaskingProgress, crocodile.baskingProgress);
        float grabProgress = lerp(partialTick, crocodile.prevGrabProgress, crocodile.grabProgress);

        if (!swimAnimate && grabProgress <= 0) ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 2, neck, head);
        progressRotationPrev(jaw, grabProgress, rad(30), 0, 0, 10);
        progressRotationPrev(head, grabProgress, rad(-10), 0, 0, 10);

        if (crocodile.baskingType == 0) {
            progressRotationPrev(body, baskProgress, 0, rad(-7), 0, 10);
            progressRotationPrev(tail1, baskProgress, 0, rad(30), 0, 10);
            progressRotationPrev(tail2, baskProgress, 0, rad(20), 0, 10);
            progressRotationPrev(tail3, baskProgress, 0, rad(30), 0, 10);
            progressRotationPrev(neck, baskProgress, 0, rad(-10), 0, 10);
            progressRotationPrev(head, baskProgress, rad(-60), rad(-10), 0, 10);
            progressRotationPrev(jaw, baskProgress, rad(60), 0, 0, 10);
        } else if (crocodile.baskingType == 1) {
            progressRotationPrev(body, baskProgress, 0, rad(7), 0, 10);
            progressRotationPrev(tail1, baskProgress, 0, rad(-30), 0, 10);
            progressRotationPrev(tail2, baskProgress, 0, rad(-20), 0, 10);
            progressRotationPrev(tail3, baskProgress, 0, rad(-30), 0, 10);
            progressRotationPrev(neck, baskProgress, 0, rad(10), 0, 10);
            progressRotationPrev(head, baskProgress, rad(-60), rad(10), 0, 10);
            progressRotationPrev(jaw, baskProgress, rad(60), 0, 0, 10);
        }

        progressPositionPrev(body, baskProgress, 0, 3, -3, 10);
        progressPositionPrev(tail1, baskProgress, 0, 0, -3, 10);
        progressPositionPrev(rightLeg, baskProgress, 0, -3, 0, 10);
        progressPositionPrev(leftLeg, baskProgress, 0, -3, 0, 10);
        progressPositionPrev(rightArm, baskProgress, 0, -3, 0, 10);
        progressPositionPrev(leftArm, baskProgress, 0, -3, 0, 10);
        progressPositionPrev(rightArm, swimProgress, 0, 2, 0, 10);
        progressRotationPrev(leftArm, baskProgress, 0, 0, rad(-30), 10);
        progressRotationPrev(leftHand, baskProgress, 0, 0, rad(30), 10);
        progressRotationPrev(rightArm, baskProgress, 0, 0, rad(30), 10);
        progressRotationPrev(rightHand, baskProgress, 0, 0, rad(-30), 10);
        progressRotationPrev(leftLeg, baskProgress, 0, 0, rad(-30), 10);
        progressRotationPrev(leftFoot, baskProgress, 0, 0, rad(30), 10);
        progressRotationPrev(rightLeg, baskProgress, 0, 0, rad(30), 10);
        progressRotationPrev(rightFoot, baskProgress, 0, 0, rad(-30), 10);

        progressRotationPrev(rightArm, swimProgress, rad(75), 0, rad(90), 10);
        progressPositionPrev(leftArm, swimProgress, 0, 2, 0, 10);
        progressRotationPrev(leftArm, swimProgress, rad(75), 0, rad(-90), 10);
        progressPositionPrev(rightLeg, swimProgress, 0, 2, 0, 10);
        progressRotationPrev(rightLeg, swimProgress, rad(75), 0, rad(90), 10);
        progressPositionPrev(leftLeg, swimProgress, 0, 2, 0, 10);
        progressRotationPrev(leftLeg, swimProgress, rad(75), 0, rad(-90), 10);
        progressPositionPrev(leftFoot, swimProgress, -2, 0, 0, 10);
        progressRotationPrev(leftFoot, swimProgress, rad(75), 0, 0, 10);
        progressPositionPrev(rightFoot, swimProgress, 2, 0, 0, 10);
        progressRotationPrev(rightFoot, swimProgress, rad(75), 0, 0, 10);
        progressPositionPrev(leftHand, swimProgress, -1, 0, 0, 10);
        progressRotationPrev(leftHand, swimProgress, rad(75), 0, 0, 10);
        progressPositionPrev(rightHand, swimProgress, 1, 0, 0, 10);
        progressRotationPrev(rightHand, swimProgress, rad(75), 0, 0, 10);

        AdvancedModelBox[] tailBoxes = { tail1, tail2, tail3 };
        if (swimAnimate) {
            walk(rightArm, swimSpeed, swimDegree, false, 0, -0.25F, limbSwing, limbSwingAmount);
            walk(leftArm, swimSpeed, swimDegree, false, 0, -0.25F, limbSwing, limbSwingAmount);
            walk(rightLeg, swimSpeed, swimDegree, true, 0, 0.25F, limbSwing, limbSwingAmount);
            walk(leftLeg, swimSpeed, swimDegree, true, 0, 0.25F, limbSwing, limbSwingAmount);
            swing(body, swimSpeed, swimDegree * 0.7F, false, 3, 0, limbSwing, limbSwingAmount);
            swing(neck, swimSpeed, swimDegree * 0.5F, true, 2, 0, limbSwing, limbSwingAmount);
            swing(head, swimSpeed, swimDegree * 0.3F, true, 2, 0, limbSwing, limbSwingAmount);
            chainSwing(tailBoxes, swimSpeed, swimDegree * 2, -2.5F, limbSwing, limbSwingAmount);
        } else {
            walk(rightArm, walkSpeed, walkDegree, false, 0, 0.25F, limbSwing, limbSwingAmount);
            walk(leftArm, walkSpeed, walkDegree, true, 0, -0.25F, limbSwing, limbSwingAmount);
            walk(rightLeg, walkSpeed, walkDegree, true, 0, 0.25F, limbSwing, limbSwingAmount);
            walk(leftLeg, walkSpeed, walkDegree, false, 0, -0.25F, limbSwing, limbSwingAmount);
            swing(body, walkSpeed, walkDegree * 0.1F, false, 3, 0, limbSwing, limbSwingAmount);
            swing(neck, walkSpeed, walkDegree * 0.1F, false, 2, 0, limbSwing, limbSwingAmount);
            chainSwing(tailBoxes, walkSpeed, walkDegree * 0.3F, -2.5F, limbSwing, limbSwingAmount);
        }

        if (baskProgress > 0) {
            walk(head, 0.1F, 0.1F, false, 1, 0.1F, ageInTicks, 1);
            jaw.rotateAngleX = -head.rotateAngleX;
        }
    }

    private void animate(EntityCrocodile crocodile) {
        animator.update(crocodile);

        animator.setAnimation(EntityCrocodile.ANIMATION_LUNGE);
        animator.startKeyframe(2);
        animator.move(body, 0, 0, 2);
        animator.rotate(head, rad(-55), 0, 0);
        animator.rotate(jaw, rad(60), 0, 0);
        animator.endKeyframe();
        animator.setStaticKeyframe(1);
        animator.startKeyframe(5);
        animator.move(body, 0, 0, -14);
        animator.rotate(head, rad(-15), 0, 0);
        animator.rotate(jaw, rad(20), 0, 0);
        animator.rotate(rightArm, rad(45), 0, 0);
        animator.rotate(leftArm, rad(45), 0, 0);
        animator.rotate(rightLeg, rad(45), 0, 0);
        animator.rotate(leftLeg, rad(45), 0, 0);
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(body, 0, 0, 3);
        animator.rotate(head, rad(-10), 0, 0);
        animator.rotate(jaw, rad(15), 0, 0);
        animator.endKeyframe();
        animator.resetKeyframe(10);

        animator.setAnimation(EntityCrocodile.ANIMATION_DEATHROLL);
        animator.startKeyframe(30);
        animator.rotate(body, 0, 0, rad(-360 * 3));
        animator.endKeyframe();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.<BasicModelPart>singletonList(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays.asList(
            root,
            body,
            neck,
            head,
            jaw,
            leftArm,
            rightArm,
            leftLeg,
            rightLeg,
            tail1,
            tail2,
            tail3,
            crown,
            leftFoot,
            rightFoot,
            leftHand,
            rightHand,
            leftUpperTeeth,
            rightUpperTeeth,
            leftLowerTeeth,
            rightLowerTeeth);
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

    private static float rad(float degrees) {
        return degrees * (float) Math.PI / 180;
    }

    private static float lerp(float amount, float from, float to) {
        return from + amount * (to - from);
    }
}
