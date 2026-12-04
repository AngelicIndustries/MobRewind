/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityFarseer;

/** Alex's Mobs' farseer model: a masked eye with four long clawed arms that trail behind it as it moves. */
public class ModelFarseer extends AdvancedEntityModel<EntityFarseer> {

    public final AdvancedModelBox eye;
    private final AdvancedModelBox root;
    private final AdvancedModelBox bodyCube1;
    private final AdvancedModelBox head;
    private final AdvancedModelBox leftUpperMask;
    private final AdvancedModelBox rightUpperMask;
    private final AdvancedModelBox leftLowerMask;
    private final AdvancedModelBox rightLowerMask;
    private final AdvancedModelBox bodyCube2;
    private final AdvancedModelBox leftArm;
    private final AdvancedModelBox leftElbow;
    private final AdvancedModelBox leftHand;
    private final AdvancedModelBox leftUpperRFinger;
    private final AdvancedModelBox leftLowerRFinger;
    private final AdvancedModelBox leftLowerLFinger;
    private final AdvancedModelBox leftUpperLFinger;
    private final AdvancedModelBox leftArm2;
    private final AdvancedModelBox leftElbow2;
    private final AdvancedModelBox leftHand2;
    private final AdvancedModelBox leftUpperRFinger2;
    private final AdvancedModelBox leftLowerRFinger2;
    private final AdvancedModelBox leftLowerLFinger2;
    private final AdvancedModelBox leftUpperLFinger2;
    private final AdvancedModelBox rightArm;
    private final AdvancedModelBox rightElbow;
    private final AdvancedModelBox rightHand;
    private final AdvancedModelBox rightUpperRFinger;
    private final AdvancedModelBox rightLowerRFinger2;
    private final AdvancedModelBox rightLowerLFinger;
    private final AdvancedModelBox rightUpperLFinger;
    private final AdvancedModelBox rightArm2;
    private final AdvancedModelBox rightElbow2;
    private final AdvancedModelBox rightHand2;
    private final AdvancedModelBox rightUpperRFinger2;
    private final AdvancedModelBox rightLowerRFinger3;
    private final AdvancedModelBox rightLowerLFinger2;
    private final AdvancedModelBox rightUpperLFinger2;
    private final ModelAnimator animator;

    public ModelFarseer(float scale) {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        bodyCube1 = new AdvancedModelBox(this, "bodyCube1");
        bodyCube1.setRotationPoint(2.0F, -8.0F, 0.0F);
        root.addChild(bodyCube1);
        bodyCube1.setTextureOffset(0, 56)
            .addBox(-5.0F, -2.0F, -3.0F, 10.0F, 4.0F, 5.0F, scale, false);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -15.0F, 0.0F);
        root.addChild(head);
        head.setTextureOffset(0, 0)
            .addBox(-10.5F, -5.0F, -6.0F, 21.0F, 9.0F, 13.0F, scale, false);
        leftUpperMask = new AdvancedModelBox(this, "leftUpperMask");
        leftUpperMask.setRotationPoint(0.0F, -5.0F, 1.0F);
        head.addChild(leftUpperMask);
        leftUpperMask.setTextureOffset(0, 23)
            .addBox(0.0F, -0.5F, -7.9F, 11.0F, 7.0F, 8.0F, scale, false);
        rightUpperMask = new AdvancedModelBox(this, "rightUpperMask");
        rightUpperMask.setRotationPoint(0.0F, -5.0F, 1.0F);
        head.addChild(rightUpperMask);
        rightUpperMask.setTextureOffset(0, 23)
            .addBox(-11.0F, -0.5F, -7.9F, 11.0F, 7.0F, 8.0F, scale, true);
        leftLowerMask = new AdvancedModelBox(this, "leftLowerMask");
        leftLowerMask.setRotationPoint(0.0F, 3.0F, 1.0F);
        head.addChild(leftLowerMask);
        leftLowerMask.setTextureOffset(31, 31)
            .addBox(0.0F, -2.5F, -7.9F, 11.0F, 4.0F, 8.0F, scale, false);
        rightLowerMask = new AdvancedModelBox(this, "rightLowerMask");
        rightLowerMask.setRotationPoint(0.0F, 3.0F, 1.0F);
        head.addChild(rightLowerMask);
        rightLowerMask.setTextureOffset(31, 31)
            .addBox(-11.0F, -2.5F, -7.9F, 11.0F, 4.0F, 8.0F, scale, true);
        eye = new AdvancedModelBox(this, "eye");
        eye.setRotationPoint(0.0F, 4.0F, -1.0F);
        head.addChild(eye);
        eye.setTextureOffset(56, 0)
            .addBox(-4.5F, -8.0F, -6.0F, 9.0F, 4.0F, 2.0F, scale, false);
        bodyCube2 = new AdvancedModelBox(this, "bodyCube2");
        bodyCube2.setRotationPoint(1.0F, -2.0F, 1.0F);
        root.addChild(bodyCube2);
        bodyCube2.setTextureOffset(33, 44)
            .addBox(-6.0F, -3.0F, -3.0F, 10.0F, 5.0F, 6.0F, scale, false);
        leftArm = new AdvancedModelBox(this, "leftArm");
        leftArm.setRotationPoint(9.0F, -16.5F, 9.0F);
        root.addChild(leftArm);
        setRotationAngle(leftArm, 0.0F, 0.0F, -0.7854F);
        leftArm.setTextureOffset(31, 23)
            .addBox(-1.0F, -1.5F, -2.0F, 16.0F, 3.0F, 4.0F, scale, false);
        leftElbow = new AdvancedModelBox(this, "leftElbow");
        leftElbow.setRotationPoint(15.0F, 0.0F, 0.0F);
        leftArm.addChild(leftElbow);
        leftElbow.setTextureOffset(0, 39)
            .addBox(-1.0F, -1.0F, -13.0F, 2.0F, 2.0F, 14.0F, scale, false);
        leftHand = new AdvancedModelBox(this, "leftHand");
        leftHand.setRotationPoint(0.0F, 0.0F, -12.0F);
        leftElbow.addChild(leftHand);
        leftUpperRFinger = new AdvancedModelBox(this, "leftUpperRFinger");
        leftUpperRFinger.setRotationPoint(-1.4F, -1.4F, 0.0F);
        leftHand.addChild(leftUpperRFinger);
        setRotationAngle(leftUpperRFinger, 0.0F, 0.0F, -0.7854F);
        leftUpperRFinger.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, false);
        leftLowerRFinger = new AdvancedModelBox(this, "leftLowerRFinger");
        leftLowerRFinger.setRotationPoint(-1.4F, 1.4F, 0.0F);
        leftHand.addChild(leftLowerRFinger);
        setRotationAngle(leftLowerRFinger, 0.0F, 0.0F, -2.3562F);
        leftLowerRFinger.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, false);
        leftLowerLFinger = new AdvancedModelBox(this, "leftLowerLFinger");
        leftLowerLFinger.setRotationPoint(1.4F, 1.4F, 0.0F);
        leftHand.addChild(leftLowerLFinger);
        setRotationAngle(leftLowerLFinger, 0.0F, 0.0F, 2.3562F);
        leftLowerLFinger.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, false);
        leftUpperLFinger = new AdvancedModelBox(this, "leftUpperLFinger");
        leftUpperLFinger.setRotationPoint(1.4F, -1.4F, 0.0F);
        leftHand.addChild(leftUpperLFinger);
        setRotationAngle(leftUpperLFinger, 0.0F, 0.0F, 0.7854F);
        leftUpperLFinger.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, false);
        leftArm2 = new AdvancedModelBox(this, "leftArm2");
        leftArm2.setRotationPoint(6.0F, -13.5F, 9.0F);
        root.addChild(leftArm2);
        setRotationAngle(leftArm2, 0.0F, 0.0F, 0.6545F);
        leftArm2.setTextureOffset(31, 23)
            .addBox(-1.0F, -1.5F, -2.0F, 16.0F, 3.0F, 4.0F, scale, false);
        leftElbow2 = new AdvancedModelBox(this, "leftElbow2");
        leftElbow2.setRotationPoint(15.0F, 0.0F, 0.0F);
        leftArm2.addChild(leftElbow2);
        leftElbow2.setTextureOffset(0, 39)
            .addBox(-1.0F, -1.0F, -13.0F, 2.0F, 2.0F, 14.0F, scale, false);
        leftHand2 = new AdvancedModelBox(this, "leftHand2");
        leftHand2.setRotationPoint(0.0F, 0.0F, -12.0F);
        leftElbow2.addChild(leftHand2);
        leftUpperRFinger2 = new AdvancedModelBox(this, "leftUpperRFinger2");
        leftUpperRFinger2.setRotationPoint(-1.4F, -1.4F, 0.0F);
        leftHand2.addChild(leftUpperRFinger2);
        setRotationAngle(leftUpperRFinger2, 0.0F, 0.0F, -0.7854F);
        leftUpperRFinger2.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, false);
        leftLowerRFinger2 = new AdvancedModelBox(this, "leftLowerRFinger2");
        leftLowerRFinger2.setRotationPoint(-1.4F, 1.4F, 0.0F);
        leftHand2.addChild(leftLowerRFinger2);
        setRotationAngle(leftLowerRFinger2, 0.0F, 0.0F, -2.3562F);
        leftLowerRFinger2.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, false);
        leftLowerLFinger2 = new AdvancedModelBox(this, "leftLowerLFinger2");
        leftLowerLFinger2.setRotationPoint(1.4F, 1.4F, 0.0F);
        leftHand2.addChild(leftLowerLFinger2);
        setRotationAngle(leftLowerLFinger2, 0.0F, 0.0F, 2.3562F);
        leftLowerLFinger2.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, false);
        leftUpperLFinger2 = new AdvancedModelBox(this, "leftUpperLFinger2");
        leftUpperLFinger2.setRotationPoint(1.4F, -1.4F, 0.0F);
        leftHand2.addChild(leftUpperLFinger2);
        setRotationAngle(leftUpperLFinger2, 0.0F, 0.0F, 0.7854F);
        leftUpperLFinger2.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, false);
        rightArm = new AdvancedModelBox(this, "rightArm");
        rightArm.setRotationPoint(-9.0F, -16.5F, 9.0F);
        root.addChild(rightArm);
        setRotationAngle(rightArm, 0.0F, 0.0F, 0.7854F);
        rightArm.setTextureOffset(31, 23)
            .addBox(-15.0F, -1.5F, -2.0F, 16.0F, 3.0F, 4.0F, scale, true);
        rightElbow = new AdvancedModelBox(this, "rightElbow");
        rightElbow.setRotationPoint(-15.0F, 0.0F, 0.0F);
        rightArm.addChild(rightElbow);
        rightElbow.setTextureOffset(0, 39)
            .addBox(-1.0F, -1.0F, -13.0F, 2.0F, 2.0F, 14.0F, scale, true);
        rightHand = new AdvancedModelBox(this, "rightHand");
        rightHand.setRotationPoint(0.0F, 0.0F, -12.0F);
        rightElbow.addChild(rightHand);
        rightUpperRFinger = new AdvancedModelBox(this, "rightUpperRFinger");
        rightUpperRFinger.setRotationPoint(1.4F, -1.4F, 0.0F);
        rightHand.addChild(rightUpperRFinger);
        setRotationAngle(rightUpperRFinger, 0.0F, 0.0F, 0.7854F);
        rightUpperRFinger.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, true);
        rightLowerRFinger2 = new AdvancedModelBox(this, "rightLowerRFinger2");
        rightLowerRFinger2.setRotationPoint(1.4F, 1.4F, 0.0F);
        rightHand.addChild(rightLowerRFinger2);
        setRotationAngle(rightLowerRFinger2, 0.0F, 0.0F, 2.3562F);
        rightLowerRFinger2.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, true);
        rightLowerLFinger = new AdvancedModelBox(this, "rightLowerLFinger");
        rightLowerLFinger.setRotationPoint(-1.4F, 1.4F, 0.0F);
        rightHand.addChild(rightLowerLFinger);
        setRotationAngle(rightLowerLFinger, 0.0F, 0.0F, -2.3562F);
        rightLowerLFinger.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, true);
        rightUpperLFinger = new AdvancedModelBox(this, "rightUpperLFinger");
        rightUpperLFinger.setRotationPoint(-1.4F, -1.4F, 0.0F);
        rightHand.addChild(rightUpperLFinger);
        setRotationAngle(rightUpperLFinger, 0.0F, 0.0F, -0.7854F);
        rightUpperLFinger.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, true);
        rightArm2 = new AdvancedModelBox(this, "rightArm2");
        rightArm2.setRotationPoint(-6.0F, -13.5F, 9.0F);
        root.addChild(rightArm2);
        setRotationAngle(rightArm2, 0.0F, 0.0F, -0.6545F);
        rightArm2.setTextureOffset(31, 23)
            .addBox(-15.0F, -1.5F, -2.0F, 16.0F, 3.0F, 4.0F, scale, true);
        rightElbow2 = new AdvancedModelBox(this, "rightElbow2");
        rightElbow2.setRotationPoint(-15.0F, 0.0F, 0.0F);
        rightArm2.addChild(rightElbow2);
        rightElbow2.setTextureOffset(0, 39)
            .addBox(-1.0F, -1.0F, -13.0F, 2.0F, 2.0F, 14.0F, scale, true);
        rightHand2 = new AdvancedModelBox(this, "rightHand2");
        rightHand2.setRotationPoint(0.0F, 0.0F, -12.0F);
        rightElbow2.addChild(rightHand2);
        rightUpperRFinger2 = new AdvancedModelBox(this, "rightUpperRFinger2");
        rightUpperRFinger2.setRotationPoint(1.4F, -1.4F, 0.0F);
        rightHand2.addChild(rightUpperRFinger2);
        setRotationAngle(rightUpperRFinger2, 0.0F, 0.0F, 0.7854F);
        rightUpperRFinger2.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, true);
        rightLowerRFinger3 = new AdvancedModelBox(this, "rightLowerRFinger3");
        rightLowerRFinger3.setRotationPoint(1.4F, 1.4F, 0.0F);
        rightHand2.addChild(rightLowerRFinger3);
        setRotationAngle(rightLowerRFinger3, 0.0F, 0.0F, 2.3562F);
        rightLowerRFinger3.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, true);
        rightLowerLFinger2 = new AdvancedModelBox(this, "rightLowerLFinger2");
        rightLowerLFinger2.setRotationPoint(-1.4F, 1.4F, 0.0F);
        rightHand2.addChild(rightLowerLFinger2);
        setRotationAngle(rightLowerLFinger2, 0.0F, 0.0F, -2.3562F);
        rightLowerLFinger2.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, true);
        rightUpperLFinger2 = new AdvancedModelBox(this, "rightUpperLFinger2");
        rightUpperLFinger2.setRotationPoint(-1.4F, -1.4F, 0.0F);
        rightHand2.addChild(rightUpperLFinger2);
        setRotationAngle(rightUpperLFinger2, 0.0F, 0.0F, -0.7854F);
        rightUpperLFinger2.setTextureOffset(0, 0)
            .addBox(-1.0F, -6.0F, -3.0F, 2.0F, 7.0F, 4.0F, scale, true);
        updateDefaultPose();
        animator = ModelAnimator.create();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(
            root,
            bodyCube1,
            head,
            leftUpperMask,
            rightUpperMask,
            leftLowerMask,
            rightLowerMask,
            eye,
            bodyCube2,
            leftArm,
            leftElbow,
            leftHand,
            new AdvancedModelBox[] { leftUpperRFinger, leftLowerRFinger, leftLowerLFinger, leftUpperLFinger, leftArm2,
                leftElbow2, leftHand2, leftUpperRFinger2, leftLowerRFinger2, leftLowerLFinger2, leftUpperLFinger2,
                rightArm, rightElbow, rightHand, rightUpperRFinger, rightLowerRFinger2, rightLowerLFinger,
                rightUpperLFinger, rightArm2, rightElbow2, rightHand2, rightUpperRFinger2, rightLowerRFinger3,
                rightLowerLFinger2, rightUpperLFinger2 });
    }

    @Override
    public void setupAnim(EntityFarseer entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        animate(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float idleSpeed = 0.15F;
        float invPortalDegree = 1.0F - entity.getFacingCameraAmount(partialTick);
        float angryProgress = entity.prevAngryProgress
            + (entity.angryProgress - entity.prevAngryProgress) * partialTick;
        float strike1Progress = (entity.prevStrikeProgress[0]
            + (entity.strikeProgress[0] - entity.prevStrikeProgress[0]) * partialTick) * invPortalDegree;
        float strike2Progress = (entity.prevStrikeProgress[1]
            + (entity.strikeProgress[1] - entity.prevStrikeProgress[1]) * partialTick) * invPortalDegree;
        float strike3Progress = (entity.prevStrikeProgress[2]
            + (entity.strikeProgress[2] - entity.prevStrikeProgress[2]) * partialTick) * invPortalDegree;
        float strike4Progress = (entity.prevStrikeProgress[3]
            + (entity.strikeProgress[3] - entity.prevStrikeProgress[3]) * partialTick) * invPortalDegree;
        float clasp1Progress = Math.max(
            strike1Progress,
            (entity.prevClaspProgress[0] + (entity.claspProgress[0] - entity.prevClaspProgress[0]) * partialTick)
                * invPortalDegree);
        float clasp2Progress = Math.max(
            strike2Progress,
            (entity.prevClaspProgress[1] + (entity.claspProgress[1] - entity.prevClaspProgress[1]) * partialTick)
                * invPortalDegree);
        float clasp3Progress = Math.max(
            strike3Progress,
            (entity.prevClaspProgress[2] + (entity.claspProgress[2] - entity.prevClaspProgress[2]) * partialTick)
                * invPortalDegree);
        float clasp4Progress = Math.max(
            strike4Progress,
            (entity.prevClaspProgress[3] + (entity.claspProgress[3] - entity.prevClaspProgress[3]) * partialTick)
                * invPortalDegree);
        float armYaw = rad(entity.getLatencyVar(5, 3, partialTick) - entity.getLatencyVar(0, 3, partialTick));
        Vec3 topArmOffset = scale(entity.getLatencyOffsetVec(4, partialTick), -4.0);
        Vec3 bottomArmOffset = scale(entity.getLatencyOffsetVec(8, partialTick), -5.0);
        Vec3 body1Offset = scale(entity.getLatencyOffsetVec(8, partialTick), -3.0);
        Vec3 body2Offset = scale(entity.getLatencyOffsetVec(12, partialTick), -5.0);
        Vec3 angryShake = scale(entity.angryShakeVec, (angryProgress * 0.1F));
        progressRotationPrev(rightUpperMask, angryProgress, rad(-35.0), rad(13.0), 0.0F, 5.0F);
        progressRotationPrev(leftUpperMask, angryProgress, rad(-35.0), rad(-13.0), 0.0F, 5.0F);
        progressRotationPrev(rightLowerMask, angryProgress, rad(35.0), rad(13.0), 0.0F, 5.0F);
        progressRotationPrev(leftLowerMask, angryProgress, rad(35.0), rad(-13.0), 0.0F, 5.0F);
        progressPositionPrev(bodyCube1, angryProgress, 0.0F, 0.0F, 4.0F, 5.0F);
        progressPositionPrev(bodyCube2, angryProgress, 0.0F, 0.0F, 2.0F, 5.0F);
        progressRotationPrev(leftUpperRFinger, clasp1Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftLowerRFinger, clasp1Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftLowerLFinger, clasp1Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftUpperLFinger, clasp1Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightUpperRFinger, clasp2Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightLowerRFinger2, clasp2Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightLowerLFinger, clasp2Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightUpperLFinger, clasp2Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftUpperRFinger2, clasp3Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftLowerRFinger2, clasp3Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftLowerLFinger2, clasp3Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftUpperLFinger2, clasp3Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightUpperRFinger2, clasp4Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightLowerRFinger3, clasp4Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightLowerLFinger2, clasp4Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightUpperLFinger2, clasp4Progress, rad(45.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(leftArm, strike1Progress, 4.0F, -4.0F, -9.0F, 5.0F);
        progressRotationPrev(leftArm, strike1Progress, 0.0F, rad(90.0), 0.0F, 5.0F);
        progressRotationPrev(leftElbow, strike1Progress, 0.0F, rad(-70.0), 0.0F, 5.0F);
        progressRotationPrev(leftHand, strike1Progress, 0.0F, rad(-10.0), 0.0F, 5.0F);
        progressPositionPrev(rightArm, strike2Progress, -4.0F, -4.0F, -9.0F, 5.0F);
        progressRotationPrev(rightArm, strike2Progress, 0.0F, rad(-90.0), 0.0F, 5.0F);
        progressRotationPrev(rightElbow, strike2Progress, 0.0F, rad(70.0), 0.0F, 5.0F);
        progressRotationPrev(rightHand, strike2Progress, 0.0F, rad(10.0), 0.0F, 5.0F);
        progressPositionPrev(leftArm2, strike3Progress, 6.0F, 4.0F, -9.0F, 5.0F);
        progressRotationPrev(leftArm2, strike3Progress, 0.0F, rad(90.0), 0.0F, 5.0F);
        progressRotationPrev(leftElbow2, strike3Progress, 0.0F, rad(-70.0), 0.0F, 5.0F);
        progressRotationPrev(leftHand2, strike3Progress, 0.0F, rad(-10.0), 0.0F, 5.0F);
        progressPositionPrev(rightArm2, strike4Progress, -6.0F, 4.0F, -9.0F, 5.0F);
        progressRotationPrev(rightArm2, strike4Progress, 0.0F, rad(-90.0), 0.0F, 5.0F);
        progressRotationPrev(rightElbow2, strike4Progress, 0.0F, rad(70.0), 0.0F, 5.0F);
        progressRotationPrev(rightHand2, strike4Progress, 0.0F, rad(10.0), 0.0F, 5.0F);
        leftArm.rotationPointX = (float) (leftArm.rotationPointX
            + (topArmOffset.xCoord + Math.sin((ageInTicks * idleSpeed + 1.3F))) * invPortalDegree);
        leftArm.rotationPointY = (float) (leftArm.rotationPointY
            + (topArmOffset.yCoord + Math.sin((ageInTicks * idleSpeed + 1.6F))) * invPortalDegree);
        leftArm.rotationPointZ = (float) (leftArm.rotationPointZ
            + (topArmOffset.zCoord + Math.cos((ageInTicks * idleSpeed + 1.9F))) * invPortalDegree);
        leftArm.rotateAngleY += armYaw;
        leftArm2.rotationPointX = (float) (leftArm2.rotationPointX
            + (bottomArmOffset.xCoord + Math.sin((ageInTicks * idleSpeed + 2.3F))) * invPortalDegree);
        leftArm2.rotationPointY = (float) (leftArm2.rotationPointY
            + (bottomArmOffset.yCoord + Math.sin((ageInTicks * idleSpeed + 2.6F))) * invPortalDegree);
        leftArm2.rotationPointZ = (float) (leftArm2.rotationPointZ
            + (bottomArmOffset.zCoord + Math.cos((ageInTicks * idleSpeed + 2.9F))) * invPortalDegree);
        leftArm2.rotateAngleY += armYaw;
        rightArm.rotationPointX = (float) (rightArm.rotationPointX
            + (topArmOffset.xCoord + Math.sin((ageInTicks * idleSpeed + 3.3F))) * invPortalDegree);
        rightArm.rotationPointY = (float) (rightArm.rotationPointY
            + (topArmOffset.yCoord + Math.sin((ageInTicks * idleSpeed + 3.6F))) * invPortalDegree);
        rightArm.rotationPointZ = (float) (rightArm.rotationPointZ
            + (topArmOffset.zCoord + Math.cos((ageInTicks * idleSpeed + 3.9F))) * invPortalDegree);
        rightArm.rotateAngleY += armYaw;
        rightArm2.rotationPointX = (float) (rightArm2.rotationPointX
            + (bottomArmOffset.xCoord + Math.sin((ageInTicks * idleSpeed + 4.3F))) * invPortalDegree);
        rightArm2.rotationPointY = (float) (rightArm2.rotationPointY
            + (bottomArmOffset.yCoord + Math.sin((ageInTicks * idleSpeed + 4.6F))) * invPortalDegree);
        rightArm2.rotationPointZ = (float) (rightArm2.rotationPointZ
            + (bottomArmOffset.zCoord + Math.cos((ageInTicks * idleSpeed + 4.9F))) * invPortalDegree);
        rightArm2.rotateAngleY += armYaw;
        bodyCube1.rotationPointX = (float) (bodyCube1.rotationPointX
            + (body1Offset.xCoord + Math.sin((ageInTicks * idleSpeed + 7.3F))) * invPortalDegree);
        bodyCube1.rotationPointY = (float) (bodyCube1.rotationPointY
            + (body1Offset.yCoord + Math.sin((ageInTicks * idleSpeed + 7.6F))) * invPortalDegree);
        bodyCube1.rotationPointZ = (float) (bodyCube1.rotationPointZ
            + (body1Offset.zCoord + Math.cos((ageInTicks * idleSpeed + 7.9F))) * invPortalDegree);
        bodyCube2.rotationPointX = (float) (bodyCube2.rotationPointX
            + (body2Offset.xCoord + Math.sin((ageInTicks * idleSpeed + 5.3F))) * invPortalDegree);
        bodyCube2.rotationPointY = (float) (bodyCube2.rotationPointY
            + (body2Offset.yCoord + Math.sin((ageInTicks * idleSpeed + 5.6F))) * invPortalDegree);
        bodyCube2.rotationPointZ = (float) (bodyCube2.rotationPointZ
            + (body2Offset.zCoord + Math.cos((ageInTicks * idleSpeed + 5.9F))) * invPortalDegree);
        head.rotationPointX = (float) (head.rotationPointX + angryShake.xCoord);
        head.rotationPointY = (float) (head.rotationPointY + angryShake.yCoord);
        head.rotationPointZ = (float) (head.rotationPointZ + angryShake.zCoord);
        bob(root, idleSpeed, invPortalDegree, false, ageInTicks, 1.0F);
        swing(leftArm, idleSpeed, invPortalDegree * 0.2F, true, 1.0F, 0.0F, ageInTicks, 1.0F);
        swing(rightArm, idleSpeed, invPortalDegree * 0.2F, false, 2.0F, 0.0F, ageInTicks, 1.0F);
        swing(leftArm2, idleSpeed, invPortalDegree * 0.2F, true, 3.0F, 0.0F, ageInTicks, 1.0F);
        swing(rightArm2, idleSpeed, invPortalDegree * 0.2F, false, 4.0F, 0.0F, ageInTicks, 1.0F);
        walk(leftUpperMask, idleSpeed * 8.0F, 0.05F, true, 1.0F, 0.2F, ageInTicks, angryProgress * 0.2F);
        walk(rightUpperMask, idleSpeed * 8.0F, 0.05F, true, 2.0F, 0.2F, ageInTicks, angryProgress * 0.2F);
        walk(rightLowerMask, idleSpeed * 8.0F, 0.05F, false, 3.0F, 0.2F, ageInTicks, angryProgress * 0.2F);
        walk(leftLowerMask, idleSpeed * 8.0F, 0.05F, false, 4.0F, 0.2F, ageInTicks, angryProgress * 0.2F);
        float headY = netHeadYaw * invPortalDegree * ((float) Math.PI / 180F);
        float headZ = headPitch * invPortalDegree * ((float) Math.PI / 180F);
        head.rotateAngleY += headY;
        head.rotateAngleX += headZ;
    }

    private void animate(IAnimatedEntity entity, float f, float f1, float f2, float f3, float f4) {
        animator.update(entity);
        animator.setAnimation(EntityFarseer.ANIMATION_EMERGE);
        animator.startKeyframe(0);
        animator.move(root, 0.0F, 0.0F, 20.0F);
        animator.rotate(leftArm, 0.0F, rad(80.0), 0.0F);
        animator.rotate(leftElbow, rad(-20.0), rad(-30.0), 0.0F);
        animator.rotate(leftHand, rad(-35.0), rad(40.0), 0.0F);
        animator.move(leftArm, -1.0F, -5.0F, -6.0F);
        animator.rotate(rightArm, 0.0F, rad(-80.0), 0.0F);
        animator.rotate(rightElbow, rad(-40.0), rad(70.0), 0.0F);
        animator.rotate(rightHand, rad(5.0), rad(-60.0), 0.0F);
        animator.move(rightArm, 1.0F, -5.0F, -6.0F);
        animator.rotate(leftArm2, 0.0F, rad(60.0), 0.0F);
        animator.rotate(leftElbow2, rad(40.0), rad(-30.0), 0.0F);
        animator.rotate(leftHand2, rad(-15.0), rad(40.0), 0.0F);
        animator.move(leftArm2, 2.0F, 6.0F, -6.0F);
        animator.rotate(rightArm2, 0.0F, rad(-80.0), 0.0F);
        animator.rotate(rightElbow2, rad(20.0), rad(50.0), 0.0F);
        animator.rotate(rightHand2, rad(25.0), rad(-60.0), 0.0F);
        animator.move(rightArm2, -2.0F, 5.0F, -4.0F);
        animator.endKeyframe();
        animator.setStaticKeyframe(10);
        animator.startKeyframe(10);
        animator.move(root, 0.0F, 0.0F, 15.0F);
        animator.rotate(leftArm, 0.0F, rad(70.0), 0.0F);
        animator.rotate(leftElbow, rad(-20.0), rad(-30.0), 0.0F);
        animator.rotate(leftHand, rad(-5.0), rad(50.0), 0.0F);
        animator.move(leftArm, 1.0F, -5.0F, -1.0F);
        animator.rotate(rightArm, 0.0F, rad(-80.0), 0.0F);
        animator.rotate(rightElbow, rad(-40.0), rad(60.0), 0.0F);
        animator.rotate(rightHand, rad(5.0), rad(-70.0), 0.0F);
        animator.move(rightArm, -1.0F, -5.0F, -1.0F);
        animator.rotate(leftArm2, 0.0F, rad(60.0), 0.0F);
        animator.rotate(leftElbow2, rad(30.0), rad(-30.0), 0.0F);
        animator.rotate(leftHand2, rad(-5.0), rad(40.0), 0.0F);
        animator.move(leftArm2, 3.0F, 6.0F, -1.0F);
        animator.rotate(rightArm2, 0.0F, rad(-70.0), 0.0F);
        animator.rotate(rightElbow2, rad(20.0), rad(50.0), 0.0F);
        animator.rotate(rightHand2, rad(25.0), rad(-60.0), 0.0F);
        animator.move(rightArm2, -3.0F, 5.0F, 1.0F);
        animator.endKeyframe();
        animator.startKeyframe(10);
        animator.move(root, 0.0F, 0.0F, 10.0F);
        animator.rotate(leftArm, 0.0F, rad(60.0), 0.0F);
        animator.rotate(leftElbow, rad(-20.0), rad(-30.0), 0.0F);
        animator.rotate(leftHand, rad(-15.0), rad(50.0), 0.0F);
        animator.move(leftArm, 2.0F, -5.0F, 4.0F);
        animator.rotate(rightArm, 0.0F, rad(-72.0), 0.0F);
        animator.rotate(rightElbow, rad(-40.0), rad(60.0), 0.0F);
        animator.rotate(rightHand, rad(-5.0), rad(-75.0), 0.0F);
        animator.move(rightArm, -1.0F, -3.0F, 4.0F);
        animator.rotate(leftArm2, 0.0F, rad(55.0), 0.0F);
        animator.rotate(leftElbow2, rad(30.0), rad(-30.0), 0.0F);
        animator.rotate(leftHand2, rad(-15.0), rad(50.0), 0.0F);
        animator.move(leftArm2, 5.0F, 6.0F, 4.0F);
        animator.rotate(rightArm2, 0.0F, rad(-60.0), 0.0F);
        animator.rotate(rightElbow2, rad(20.0), rad(50.0), 0.0F);
        animator.rotate(rightHand2, rad(5.0), rad(-60.0), 0.0F);
        animator.move(rightArm2, -5.0F, 5.0F, 6.0F);
        animator.endKeyframe();
        animator.startKeyframe(10);
        animator.move(root, 0.0F, 0.0F, 5.0F);
        animator.rotate(leftArm, 0.0F, rad(60.0), 0.0F);
        animator.rotate(leftElbow, rad(-20.0), rad(-40.0), 0.0F);
        animator.rotate(leftHand, rad(-15.0), rad(85.0), 0.0F);
        animator.move(leftArm, 3.0F, -5.0F, 9.0F);
        animator.rotate(rightArm, 0.0F, rad(-72.0), 0.0F);
        animator.rotate(rightElbow, rad(-40.0), rad(60.0), 0.0F);
        animator.rotate(rightHand, rad(15.0), rad(-85.0), 0.0F);
        animator.move(rightArm, -5.0F, -4.0F, 9.0F);
        animator.rotate(leftArm2, 0.0F, rad(45.0), 0.0F);
        animator.rotate(leftElbow2, rad(30.0), rad(-40.0), 0.0F);
        animator.rotate(leftHand2, rad(-5.0), rad(70.0), 0.0F);
        animator.move(leftArm2, 8.0F, 4.0F, 7.0F);
        animator.rotate(rightArm2, 0.0F, rad(-50.0), 0.0F);
        animator.rotate(rightElbow2, rad(20.0), rad(50.0), 0.0F);
        animator.rotate(rightHand2, rad(25.0), rad(-70.0), 0.0F);
        animator.move(rightArm2, -5.0F, 5.0F, 11.0F);
        animator.endKeyframe();
        animator.resetKeyframe(10);
    }

    /** Draws it as last posed, for the renderer's several passes over one pose. */
    public void renderPose(float scale) {
        root.render(scale);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityFarseer) entity, limbSwing, limbAmount, age, yaw, pitch);
        root.render(scale);
    }

    private static Vec3 scale(Vec3 v, double k) {
        return Vec3.createVectorHelper(v.xCoord * k, v.yCoord * k, v.zCoord * k);
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }

    private static void setRotationAngle(AdvancedModelBox box, float x, float y, float z) {
        box.rotateAngleX = x;
        box.rotateAngleY = y;
        box.rotateAngleZ = z;
    }
}
