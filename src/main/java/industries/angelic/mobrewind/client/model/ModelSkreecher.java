/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntitySkreecher;

/** Alex's Mobs' skreecher model. */
public class ModelSkreecher extends AdvancedEntityModel<EntitySkreecher> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox head;
    private final AdvancedModelBox upperJaw;
    private final AdvancedModelBox leftEye;
    private final AdvancedModelBox rightEye;
    private final AdvancedModelBox leftLeg;
    private final AdvancedModelBox leftFoot;
    private final AdvancedModelBox rightLeg;
    private final AdvancedModelBox rightFoot;
    private final AdvancedModelBox leftArm;
    private final AdvancedModelBox leftArmPivot;
    private final AdvancedModelBox leftHand;
    private final AdvancedModelBox rightArm;
    private final AdvancedModelBox rightArmPivot;
    private final AdvancedModelBox rightHand;

    public ModelSkreecher() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -14.0F, 0.0F);
        root.addChild(body);
        setRotationAngle(body, -0.3927F, 0.0F, 0.0F);
        body.setTextureOffset(0, 26)
            .addBox(-3.0F, -5.0F, -1.5F, 6.0F, 6.0F, 3.0F, 0.0F, false);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -5.0F, -1.0F);
        body.addChild(head);
        setRotationAngle(head, 0.5236F, 0.0F, 0.0F);
        head.setTextureOffset(0, 13)
            .addBox(-5.0F, -7.0F, -4.2F, 10.0F, 7.0F, 5.0F, -0.1F, false);
        upperJaw = new AdvancedModelBox(this, "upperJaw");
        upperJaw.setRotationPoint(0.0F, -7.0F, 0.8F);
        head.addChild(upperJaw);
        upperJaw.setTextureOffset(0, 0)
            .addBox(-6.0F, 0.0F, -4.8F, 12.0F, 7.0F, 5.0F, 0.0F, false);
        leftEye = new AdvancedModelBox(this, "leftEye");
        leftEye.setRotationPoint(3.0F, 1.6F, -3.8F);
        upperJaw.addChild(leftEye);
        leftEye.setTextureOffset(34, 16)
            .addBox(-2.0F, -2.0F, -3.0F, 4.0F, 4.0F, 4.0F, 0.0F, false);
        rightEye = new AdvancedModelBox(this, "rightEye");
        rightEye.setRotationPoint(-3.0F, 1.6F, -3.8F);
        upperJaw.addChild(rightEye);
        rightEye.setTextureOffset(34, 16)
            .addBox(-2.0F, -2.0F, -3.0F, 4.0F, 4.0F, 4.0F, 0.0F, true);
        leftLeg = new AdvancedModelBox(this, "leftLeg");
        leftLeg.setRotationPoint(2.0F, 2.0F, 0.0F);
        body.addChild(leftLeg);
        setRotationAngle(leftLeg, 0.0F, -0.3054F, 0.0F);
        leftLeg.setTextureOffset(27, 25)
            .addBox(0.0F, -1.0F, -5.0F, 0.0F, 6.0F, 7.0F, 0.0F, false);
        leftFoot = new AdvancedModelBox(this, "leftFoot");
        leftFoot.setRotationPoint(0.0F, 2.0F, -4.0F);
        leftLeg.addChild(leftFoot);
        leftFoot.setTextureOffset(1, 48)
            .addBox(-1.0F, 0.0F, -4.0F, 1.0F, 6.0F, 6.0F, 0.0F, false);
        rightLeg = new AdvancedModelBox(this, "rightLeg");
        rightLeg.setRotationPoint(-2.0F, 2.0F, 0.0F);
        body.addChild(rightLeg);
        setRotationAngle(rightLeg, 0.0F, 0.3054F, 0.0F);
        rightLeg.setTextureOffset(27, 25)
            .addBox(0.0F, -1.0F, -5.0F, 0.0F, 6.0F, 7.0F, 0.0F, true);
        rightFoot = new AdvancedModelBox(this, "rightFoot");
        rightFoot.setRotationPoint(0.0F, 2.0F, -4.0F);
        rightLeg.addChild(rightFoot);
        rightFoot.setTextureOffset(1, 48)
            .addBox(0.0F, 0.0F, -4.0F, 1.0F, 6.0F, 6.0F, 0.0F, true);
        leftArmPivot = new AdvancedModelBox(this, "leftArmPivot");
        leftArmPivot.setRotationPoint(4.0F, -3.0F, 0.0F);
        body.addChild(leftArmPivot);
        leftArm = new AdvancedModelBox(this, "leftArm");
        leftArmPivot.addChild(leftArm);
        setRotationAngle(leftArm, 1.5708F, -1.1781F, -1.5708F);
        leftArm.setTextureOffset(17, 34)
            .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 16.0F, 2.0F, 0.0F, false);
        leftHand = new AdvancedModelBox(this, "leftHand");
        leftHand.setRotationPoint(0.0F, 15.0F, 0.0F);
        leftArm.addChild(leftHand);
        leftHand.setTextureOffset(31, 9)
            .addBox(-4.0F, -0.1F, -2.0F, 8.0F, 3.0F, 4.0F, 0.0F, false);
        rightArmPivot = new AdvancedModelBox(this, "rightArmPivot");
        rightArmPivot.setRotationPoint(-4.0F, -3.0F, 0.0F);
        body.addChild(rightArmPivot);
        rightArm = new AdvancedModelBox(this, "rightArm");
        rightArmPivot.addChild(rightArm);
        setRotationAngle(rightArm, 1.5708F, 1.1781F, 1.5708F);
        rightArm.setTextureOffset(17, 34)
            .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 16.0F, 2.0F, 0.0F, true);
        rightHand = new AdvancedModelBox(this, "rightHand");
        rightHand.setRotationPoint(0.0F, 15.0F, 0.0F);
        rightArm.addChild(rightHand);
        rightHand.setTextureOffset(31, 9)
            .addBox(-4.0F, -0.1F, -2.0F, 8.0F, 3.0F, 4.0F, 0.0F, true);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(
            root,
            body,
            head,
            upperJaw,
            leftEye,
            rightEye,
            leftLeg,
            leftArmPivot,
            leftArm,
            leftFoot,
            rightLeg,
            rightArmPivot,
            new AdvancedModelBox[] { rightArm, rightFoot, leftHand, rightHand });
    }

    @Override
    public void setupAnim(EntitySkreecher entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float clingProgress = entity.prevClingProgress
            + (entity.clingProgress - entity.prevClingProgress) * partialTick;
        float groundProgress = 5.0F - clingProgress;
        float clapProgress = entity.prevClapProgress + (entity.clapProgress - entity.prevClapProgress) * partialTick;
        float distanceToCeiling = entity.prevDistanceToCeiling
            + (entity.getDistanceToCeiling() - entity.prevDistanceToCeiling) * partialTick;
        float armScale = 0.3F + distanceToCeiling * clingProgress * 0.2F + 0.7F * groundProgress * 0.2F;
        float armDegree = (5.0F - distanceToCeiling) * 0.2F;
        float walkSpeed = 1.0F;
        float walkDegree = 0.6F;
        float idleSpeed = 0.1F;
        float idleDegree = 0.1F;
        float groundSpeed = groundProgress * 0.2F;
        float feetStill = (5.0F - clapProgress) * 0.2F;
        float clingSpeed = clingProgress * 0.2F;
        rightArm.setShouldScaleChildren(true);
        rightArm.setScale(1.0F, armScale, 1.0F);
        leftArm.setShouldScaleChildren(true);
        leftArm.setScale(1.0F, armScale, 1.0F);
        progressRotationPrev(rightArmPivot, clingProgress, rad(-210.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftArmPivot, clingProgress, rad(-210.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(body, clingProgress, rad(30.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, clingProgress, rad(-30.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(body, clingProgress, 0.0F, 8.5F, 0.0F, 5.0F);
        progressPositionPrev(rightArmPivot, clingProgress, 0.0F, -1.0F, 0.0F, 5.0F);
        progressPositionPrev(leftArmPivot, clingProgress, 0.0F, -1.0F, 0.0F, 5.0F);
        progressPositionPrev(head, clingProgress, 0.0F, 3.0F, 0.0F, 5.0F);
        progressRotationPrev(rightLeg, clapProgress, rad(-10.0), rad(-25.0), 0.0F, 5.0F);
        progressRotationPrev(leftLeg, clapProgress, rad(-10.0), rad(25.0), 0.0F, 5.0F);
        walk(body, idleSpeed, idleDegree, false, 0.0F, 0.0F, ageInTicks, 1.0F);
        walk(rightLeg, idleSpeed, idleDegree, false, -1.0F, 0.0F, ageInTicks, feetStill);
        walk(leftLeg, idleSpeed, idleDegree, false, -1.0F, 0.0F, ageInTicks, feetStill);
        walk(leftArmPivot, idleSpeed, idleDegree, true, 0.0F, 0.0F, ageInTicks, 1.0F);
        walk(rightArmPivot, idleSpeed, idleDegree, true, 0.0F, 0.0F, ageInTicks, 1.0F);
        bob(head, idleSpeed, -idleDegree * 2.0F, false, limbSwing, 1.0F);
        walk(body, walkSpeed, walkDegree, false, 0.0F, 0.3F, limbSwing, limbSwingAmount * groundSpeed);
        walk(head, walkSpeed, walkDegree * 0.5F, true, 0.3F, 0.3F, limbSwing, limbSwingAmount * groundSpeed);
        swing(leftArm, walkSpeed, walkDegree, true, 0.0F, 0.0F, limbSwing, limbSwingAmount * groundSpeed);
        swing(rightArm, walkSpeed, walkDegree, false, 0.0F, 0.0F, limbSwing, limbSwingAmount * groundSpeed);
        walk(rightLeg, walkSpeed, walkDegree, false, 1.0F, 0.3F, limbSwing, limbSwingAmount * groundSpeed * feetStill);
        walk(leftLeg, walkSpeed, walkDegree, false, 1.0F, 0.3F, limbSwing, limbSwingAmount * groundSpeed * feetStill);
        swing(leftArm, walkSpeed, walkDegree, false, -2.0F, -0.2F, limbSwing, limbSwingAmount * groundSpeed);
        swing(rightArm, walkSpeed, walkDegree, false, -2.0F, 0.2F, limbSwing, limbSwingAmount * groundSpeed);
        swing(leftArm, walkSpeed, armDegree * walkDegree, false, 0.0F, 0.0F, limbSwing, limbSwingAmount * clingSpeed);
        swing(rightArm, walkSpeed, armDegree * walkDegree, false, 0.0F, 0.0F, limbSwing, limbSwingAmount * clingSpeed);
        walk(
            leftArm,
            walkSpeed,
            armDegree * walkDegree * 0.2F,
            true,
            1.0F,
            0.0F,
            limbSwing,
            limbSwingAmount * clingSpeed);
        walk(
            rightArm,
            walkSpeed,
            armDegree * walkDegree * 0.2F,
            false,
            1.0F,
            0.0F,
            limbSwing,
            limbSwingAmount * clingSpeed);
        walk(rightLeg, walkSpeed, walkDegree, false, 2.0F, 0.4F, limbSwing, limbSwingAmount * clingSpeed * feetStill);
        walk(leftLeg, walkSpeed, walkDegree, true, 2.0F, -0.4F, limbSwing, limbSwingAmount * clingSpeed * feetStill);
        swing(body, walkSpeed, walkDegree * 0.2F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount * clingSpeed);
        swing(head, walkSpeed, walkDegree * 0.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount * clingSpeed);
        swing(head, 10.0F, 0.05F, false, 0.0F, 0.0F, ageInTicks, clapProgress * 0.2F);
        flap(leftLeg, 0.8F, 0.5F, false, 0.0F, -0.45F, ageInTicks, clapProgress * 0.2F);
        flap(rightLeg, 0.8F, 0.5F, true, 0.0F, -0.45F, ageInTicks, clapProgress * 0.2F);
        swing(leftLeg, 0.8F, 0.35F, false, 0.0F, -0.15F, ageInTicks, clapProgress * 0.2F);
        swing(rightLeg, 0.8F, 0.35F, true, 0.0F, -0.15F, ageInTicks, clapProgress * 0.2F);
        bob(body, idleSpeed * 3.0F, -idleDegree * 5.0F, false, ageInTicks, clingSpeed);
        bob(rightArmPivot, idleSpeed * 3.0F, idleDegree * 8.0F, false, ageInTicks, clingSpeed);
        bob(leftArmPivot, idleSpeed * 3.0F, idleDegree * 8.0F, false, ageInTicks, clingSpeed);
        ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1.0F, head);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntitySkreecher) entity, limbSwing, limbAmount, age, yaw, pitch);
        root.render(scale);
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
