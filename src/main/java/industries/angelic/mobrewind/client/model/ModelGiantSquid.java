/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityGiantSquid;

/** Alex's Mobs' giant squid model. */
public class ModelGiantSquid extends AdvancedEntityModel<EntityGiantSquid> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox head;
    private final AdvancedModelBox beak;
    private final AdvancedModelBox left_FrontTentacle;
    private final AdvancedModelBox left_FrontTentacleEnd;
    private final AdvancedModelBox left_FrontMidTentacle;
    private final AdvancedModelBox left_FrontMidTentacleEnd;
    private final AdvancedModelBox right_FrontMidTentacle;
    private final AdvancedModelBox right_FrontMidTentacleEnd;
    private final AdvancedModelBox left_BackMidTentacle;
    private final AdvancedModelBox left_BackMidTentacleEnd;
    private final AdvancedModelBox right_BackMidTentacle;
    private final AdvancedModelBox right_BackMidTentacleEnd;
    private final AdvancedModelBox left_BackTentacle;
    private final AdvancedModelBox left_BackTentacleEnd;
    private final AdvancedModelBox right_BackTentacle;
    private final AdvancedModelBox right_BackTentacleEnd;
    private final AdvancedModelBox right_FrontTentacle;
    private final AdvancedModelBox right_tentacleEnd;
    private final AdvancedModelBox left_arm;
    private final AdvancedModelBox left_arm2;
    private final AdvancedModelBox left_arm3;
    private final AdvancedModelBox left_arm4;
    private final AdvancedModelBox left_hand;
    private final AdvancedModelBox right_arm;
    private final AdvancedModelBox right_arm2;
    private final AdvancedModelBox right_arm3;
    private final AdvancedModelBox right_arm4;
    private final AdvancedModelBox right_hand;
    private final AdvancedModelBox left_eye;
    private final AdvancedModelBox left_pupil;
    private final AdvancedModelBox left_pupil_pivot;
    private final AdvancedModelBox right_pupil_pivot;
    private final AdvancedModelBox right_eye;
    private final AdvancedModelBox right_pupil;
    private final AdvancedModelBox mantle;
    private final AdvancedModelBox mantle_end;
    private final AdvancedModelBox left_membrane;
    private final AdvancedModelBox right_membrane;

    public ModelGiantSquid() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -5.0F, 0.0F);
        root.addChild(head);
        head.setTextureOffset(43, 35)
            .addBox(-5.0F, -9.0F, -5.0F, 10.0F, 14.0F, 10.0F, 0.0F, false);
        beak = new AdvancedModelBox(this, "beak");
        beak.setRotationPoint(0.0F, 5.0F, 0.0F);
        head.addChild(beak);
        beak.setTextureOffset(41, 0)
            .addBox(-1.5F, 0.0F, -2.0F, 3.0F, 2.0F, 4.0F, 0.0F, false);
        left_FrontTentacle = new AdvancedModelBox(this, "left_FrontTentacle");
        left_FrontTentacle.setRotationPoint(1.5F, 5.0F, -4.0F);
        head.addChild(left_FrontTentacle);
        left_FrontTentacle.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, false);
        left_FrontTentacleEnd = new AdvancedModelBox(this, "left_FrontTentacleEnd");
        left_FrontTentacleEnd.setRotationPoint(0.0F, 20.0F, 0.0F);
        left_FrontTentacle.addChild(left_FrontTentacleEnd);
        left_FrontTentacleEnd.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, false);
        left_FrontMidTentacle = new AdvancedModelBox(this, "left_FrontMidTentacle");
        left_FrontMidTentacle.setRotationPoint(4.0F, 5.0F, -2.0F);
        head.addChild(left_FrontMidTentacle);
        setRotationAngle(left_FrontMidTentacle, 0.0F, -1.5708F, 0.0F);
        left_FrontMidTentacle.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, false);
        left_FrontMidTentacleEnd = new AdvancedModelBox(this, "left_FrontMidTentacleEnd");
        left_FrontMidTentacleEnd.setRotationPoint(0.0F, 20.0F, 0.0F);
        left_FrontMidTentacle.addChild(left_FrontMidTentacleEnd);
        left_FrontMidTentacleEnd.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, false);
        right_FrontMidTentacle = new AdvancedModelBox(this, "right_FrontMidTentacle");
        right_FrontMidTentacle.setRotationPoint(-4.0F, 5.0F, -2.0F);
        head.addChild(right_FrontMidTentacle);
        setRotationAngle(right_FrontMidTentacle, 0.0F, 1.5708F, 0.0F);
        right_FrontMidTentacle.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, true);
        right_FrontMidTentacleEnd = new AdvancedModelBox(this, "right_FrontMidTentacleEnd");
        right_FrontMidTentacleEnd.setRotationPoint(0.0F, 20.0F, 0.0F);
        right_FrontMidTentacle.addChild(right_FrontMidTentacleEnd);
        right_FrontMidTentacleEnd.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, true);
        left_BackMidTentacle = new AdvancedModelBox(this, "left_BackMidTentacle");
        left_BackMidTentacle.setRotationPoint(4.0F, 5.0F, 2.0F);
        head.addChild(left_BackMidTentacle);
        setRotationAngle(left_BackMidTentacle, 0.0F, -1.3963F, 0.0F);
        left_BackMidTentacle.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, false);
        left_BackMidTentacleEnd = new AdvancedModelBox(this, "left_BackMidTentacleEnd");
        left_BackMidTentacleEnd.setRotationPoint(0.0F, 20.0F, 0.0F);
        left_BackMidTentacle.addChild(left_BackMidTentacleEnd);
        left_BackMidTentacleEnd.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, false);
        right_BackMidTentacle = new AdvancedModelBox(this, "right_BackMidTentacle");
        right_BackMidTentacle.setRotationPoint(-4.0F, 5.0F, 2.0F);
        head.addChild(right_BackMidTentacle);
        setRotationAngle(right_BackMidTentacle, 0.0F, 1.3963F, 0.0F);
        right_BackMidTentacle.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, true);
        right_BackMidTentacleEnd = new AdvancedModelBox(this, "right_BackMidTentacleEnd");
        right_BackMidTentacleEnd.setRotationPoint(0.0F, 20.0F, 0.0F);
        right_BackMidTentacle.addChild(right_BackMidTentacleEnd);
        right_BackMidTentacleEnd.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, true);
        left_BackTentacle = new AdvancedModelBox(this, "left_BackTentacle");
        left_BackTentacle.setRotationPoint(2.0F, 5.0F, 4.0F);
        head.addChild(left_BackTentacle);
        setRotationAngle(left_BackTentacle, 0.0F, 3.1416F, 0.0F);
        left_BackTentacle.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, false);
        left_BackTentacleEnd = new AdvancedModelBox(this, "left_BackTentacleEnd");
        left_BackTentacleEnd.setRotationPoint(0.0F, 20.0F, 0.0F);
        left_BackTentacle.addChild(left_BackTentacleEnd);
        left_BackTentacleEnd.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, false);
        right_BackTentacle = new AdvancedModelBox(this, "right_BackTentacle");
        right_BackTentacle.setRotationPoint(-2.0F, 5.0F, 4.0F);
        head.addChild(right_BackTentacle);
        setRotationAngle(right_BackTentacle, 0.0F, -3.1416F, 0.0F);
        right_BackTentacle.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, true);
        right_BackTentacleEnd = new AdvancedModelBox(this, "right_BackTentacleEnd");
        right_BackTentacleEnd.setRotationPoint(0.0F, 20.0F, 0.0F);
        right_BackTentacle.addChild(right_BackTentacleEnd);
        right_BackTentacleEnd.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, true);
        right_FrontTentacle = new AdvancedModelBox(this, "right_FrontTentacle");
        right_FrontTentacle.setRotationPoint(-1.5F, 5.0F, -4.0F);
        head.addChild(right_FrontTentacle);
        right_FrontTentacle.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, true);
        right_tentacleEnd = new AdvancedModelBox(this, "right_tentacleEnd");
        right_tentacleEnd.setRotationPoint(0.0F, 20.0F, 0.0F);
        right_FrontTentacle.addChild(right_tentacleEnd);
        right_tentacleEnd.setTextureOffset(18, 70)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, true);
        left_arm = new AdvancedModelBox(this, "left_arm");
        left_arm.setRotationPoint(3.0F, 5.0F, 0.0F);
        head.addChild(left_arm);
        setRotationAngle(left_arm, 0.0F, -1.5708F, 0.0F);
        left_arm.setTextureOffset(32, 66)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, false);
        left_arm2 = new AdvancedModelBox(this, "left_arm2");
        left_arm2.setRotationPoint(0.0F, 20.0F, 0.0F);
        left_arm.addChild(left_arm2);
        left_arm2.setTextureOffset(45, 60)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 35.0F, 2.0F, 0.0F, false);
        left_arm3 = new AdvancedModelBox(this, "left_arm3");
        left_arm3.setRotationPoint(0.0F, 35.0F, 0.0F);
        left_arm2.addChild(left_arm3);
        left_arm3.setTextureOffset(45, 60)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 35.0F, 2.0F, 0.0F, false);
        left_arm4 = new AdvancedModelBox(this, "left_arm4");
        left_arm4.setRotationPoint(0.0F, 35.0F, 0.0F);
        left_arm3.addChild(left_arm4);
        left_arm4.setTextureOffset(45, 60)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 35.0F, 2.0F, 0.0F, false);
        left_hand = new AdvancedModelBox(this, "left_hand");
        left_hand.setRotationPoint(0.0F, 35.0F, 0.0F);
        left_arm4.addChild(left_hand);
        left_hand.setTextureOffset(54, 60)
            .addBox(-3.0F, 0.0F, -1.3F, 6.0F, 14.0F, 3.0F, 0.0F, false);
        right_arm = new AdvancedModelBox(this, "right_arm");
        right_arm.setRotationPoint(-3.0F, 5.0F, 0.0F);
        head.addChild(right_arm);
        setRotationAngle(right_arm, 0.0F, 1.5708F, 0.0F);
        right_arm.setTextureOffset(32, 66)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 20.0F, 2.0F, 0.0F, true);
        right_arm2 = new AdvancedModelBox(this, "right_arm2");
        right_arm2.setRotationPoint(0.0F, 20.0F, 0.0F);
        right_arm.addChild(right_arm2);
        right_arm2.setTextureOffset(45, 60)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 35.0F, 2.0F, 0.0F, true);
        right_arm3 = new AdvancedModelBox(this, "right_arm3");
        right_arm3.setRotationPoint(0.0F, 35.0F, 0.0F);
        right_arm2.addChild(right_arm3);
        right_arm3.setTextureOffset(45, 60)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 35.0F, 2.0F, 0.0F, true);
        right_arm4 = new AdvancedModelBox(this, "right_arm4");
        right_arm4.setRotationPoint(0.0F, 35.0F, 0.0F);
        right_arm3.addChild(right_arm4);
        right_arm4.setTextureOffset(45, 60)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 35.0F, 2.0F, 0.0F, true);
        right_hand = new AdvancedModelBox(this, "right_hand");
        right_hand.setRotationPoint(0.0F, 35.0F, 0.0F);
        right_arm4.addChild(right_hand);
        right_hand.setTextureOffset(54, 60)
            .addBox(-3.0F, 0.0F, -1.3F, 6.0F, 14.0F, 3.0F, 0.0F, true);
        left_eye = new AdvancedModelBox(this, "left_eye");
        left_eye.setRotationPoint(5.9F, 0.5F, 0.0F);
        head.addChild(left_eye);
        left_eye.setTextureOffset(53, 19)
            .addBox(-1.5F, -3.5F, -3.5F, 3.0F, 7.0F, 7.0F, 0.0F, false);
        left_pupil_pivot = new AdvancedModelBox(this, "left_pupil_pivot");
        left_pupil_pivot.setRotationPoint(1.55F, 0.0F, 0.0F);
        left_eye.addChild(left_pupil_pivot);
        left_pupil = new AdvancedModelBox(this, "left_pupil");
        left_pupil_pivot.addChild(left_pupil);
        left_pupil.setTextureOffset(0, 0)
            .addBox(0.0F, -2.5F, -2.5F, 0.0F, 5.0F, 5.0F, 0.0F, false);
        right_eye = new AdvancedModelBox(this, "right_eye");
        right_eye.setRotationPoint(-5.9F, 0.5F, 0.0F);
        head.addChild(right_eye);
        right_eye.setTextureOffset(53, 19)
            .addBox(-1.5F, -3.5F, -3.5F, 3.0F, 7.0F, 7.0F, 0.0F, true);
        right_pupil_pivot = new AdvancedModelBox(this, "right_pupil_pivot");
        right_pupil_pivot.setRotationPoint(-1.55F, 0.0F, 0.0F);
        right_eye.addChild(right_pupil_pivot);
        right_pupil = new AdvancedModelBox(this, "right_pupil");
        right_pupil_pivot.addChild(right_pupil);
        right_pupil.setTextureOffset(0, 0)
            .addBox(0.0F, -2.5F, -2.5F, 0.0F, 5.0F, 5.0F, 0.0F, true);
        mantle = new AdvancedModelBox(this, "mantle");
        mantle.setRotationPoint(0.0F, -5.0F, 0.0F);
        head.addChild(mantle);
        mantle.setTextureOffset(0, 0)
            .addBox(-7.0F, -31.0F, -6.0F, 14.0F, 32.0F, 12.0F, 0.0F, false);
        mantle_end = new AdvancedModelBox(this, "mantle_end");
        mantle_end.setRotationPoint(0.0F, -31.0F, 0.0F);
        mantle.addChild(mantle_end);
        mantle_end.setTextureOffset(53, 0)
            .addBox(-4.0F, -7.0F, -4.0F, 8.0F, 10.0F, 8.0F, 0.0F, false);
        left_membrane = new AdvancedModelBox(this, "left_membrane");
        left_membrane.setRotationPoint(0.0F, -2.0F, 0.0F);
        mantle_end.addChild(left_membrane);
        left_membrane.setTextureOffset(0, 45)
            .addBox(0.0F, -12.0F, 0.0F, 17.0F, 24.0F, 0.0F, 0.0F, false);
        right_membrane = new AdvancedModelBox(this, "right_membrane");
        right_membrane.setRotationPoint(0.0F, -2.0F, 0.0F);
        mantle_end.addChild(right_membrane);
        right_membrane.setTextureOffset(0, 45)
            .addBox(-17.0F, -12.0F, 0.0F, 17.0F, 24.0F, 0.0F, 0.0F, true);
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
            head,
            beak,
            right_pupil_pivot,
            left_pupil_pivot,
            left_FrontTentacle,
            left_FrontTentacleEnd,
            left_FrontMidTentacle,
            left_FrontMidTentacleEnd,
            right_FrontMidTentacle,
            right_FrontMidTentacleEnd,
            left_BackMidTentacle,
            new AdvancedModelBox[] { left_BackMidTentacleEnd, right_BackMidTentacle, right_BackMidTentacleEnd,
                left_BackTentacle, left_BackTentacleEnd, right_BackTentacle, right_BackTentacleEnd, right_FrontTentacle,
                right_tentacleEnd, left_arm, left_arm2, left_arm3, left_arm4, left_hand, right_arm, right_arm2,
                right_arm3, right_arm4, right_hand, left_eye, left_pupil, right_eye, right_pupil, mantle, mantle_end,
                left_membrane, right_membrane });
    }

    @Override
    public void setupAnim(EntityGiantSquid entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float swimSpeed = 0.2F;
        float swimDegree = 0.4F;
        float idleSpeed = 0.05F;
        float idleDegree = 0.02F;
        float flailSpeed = 0.3F;
        float flailDegree = 0.4F;
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float dryProgress = entity.prevDryProgress + (entity.dryProgress - entity.prevDryProgress) * partialTick;
        float capturedProgress = entity.prevCapturedProgress
            + (entity.capturedProgress - entity.prevCapturedProgress) * partialTick;
        float grabProgress = entity.prevGrabProgress + (entity.grabProgress - entity.prevGrabProgress) * partialTick;
        float pitch = entity.prevSquidPitch + (entity.getSquidPitch() - entity.prevSquidPitch) * partialTick;
        float f = (pitch - 90.0F) * ((float) Math.PI / 180F);
        float f1 = (float) Math.sin((swimSpeed * limbSwing)) * swimDegree * limbSwingAmount;
        float stretchy = 0.9F + 0.2F * f1;
        float stretchyXZ = 0.95F - 0.1F * f1;
        float flailAmount = capturedProgress * 0.2F;
        head.rotateAngleX += f;
        right_pupil_pivot.rotateAngleX -= f;
        left_pupil_pivot.rotateAngleX -= f;
        mantle.setScale(stretchyXZ, stretchy, stretchyXZ - dryProgress * 0.05F);
        mantle.setShouldScaleChildren(true);
        float contractFromGrab = 1.0F - 0.2F * grabProgress;
        right_arm2.rotateAngleX -= contractFromGrab * getArmRot(entity, 2, partialTick, false);
        left_arm2.rotateAngleX += contractFromGrab * getArmRot(entity, 2, partialTick, false);
        right_arm2.rotateAngleX -= contractFromGrab * getArmRot(entity, 4, partialTick, false);
        left_arm2.rotateAngleX += contractFromGrab * getArmRot(entity, 4, partialTick, false);
        right_arm3.rotateAngleX -= contractFromGrab * getArmRot(entity, 8, partialTick, false);
        left_arm3.rotateAngleX += contractFromGrab * getArmRot(entity, 8, partialTick, false);
        right_arm4.rotateAngleX -= contractFromGrab * getArmRot(entity, 12, partialTick, false);
        left_arm4.rotateAngleX += contractFromGrab * getArmRot(entity, 12, partialTick, false);
        right_arm2.rotateAngleZ += contractFromGrab * getArmRot(entity, 2, partialTick, true);
        left_arm2.rotateAngleZ -= contractFromGrab * getArmRot(entity, 2, partialTick, true);
        right_arm2.rotateAngleZ += contractFromGrab * getArmRot(entity, 4, partialTick, true);
        left_arm2.rotateAngleZ -= contractFromGrab * getArmRot(entity, 4, partialTick, true);
        right_arm3.rotateAngleZ += contractFromGrab * getArmRot(entity, 6, partialTick, true);
        left_arm3.rotateAngleZ -= contractFromGrab * getArmRot(entity, 6, partialTick, true);
        right_arm4.rotateAngleZ += contractFromGrab * getArmRot(entity, 8, partialTick, true);
        left_arm4.rotateAngleZ -= contractFromGrab * getArmRot(entity, 8, partialTick, true);
        progressRotationPrev(mantle_end, dryProgress, rad(-10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_membrane, dryProgress, 0.0F, rad(20.0), 0.0F, 5.0F);
        progressRotationPrev(left_membrane, dryProgress, 0.0F, rad(-20.0), 0.0F, 5.0F);
        progressRotationPrev(mantle, dryProgress, 0.0F, 0.0F, rad(15.0), 5.0F);
        progressRotationPrev(left_FrontTentacle, dryProgress, rad(10.0), 0.0F, rad(-25.0), 5.0F);
        progressRotationPrev(left_FrontTentacleEnd, dryProgress, rad(5.0), 0.0F, rad(-15.0), 5.0F);
        progressRotationPrev(right_FrontTentacle, dryProgress, rad(10.0), 0.0F, rad(15.0), 5.0F);
        progressRotationPrev(right_tentacleEnd, dryProgress, rad(5.0), 0.0F, rad(15.0), 5.0F);
        progressRotationPrev(left_BackTentacle, dryProgress, 0.0F, 0.0F, rad(-15.0), 5.0F);
        progressRotationPrev(left_BackTentacleEnd, dryProgress, 0.0F, 0.0F, rad(-15.0), 5.0F);
        progressRotationPrev(right_BackTentacle, dryProgress, 0.0F, 0.0F, rad(20.0), 5.0F);
        progressRotationPrev(right_BackTentacleEnd, dryProgress, 0.0F, 0.0F, rad(25.0), 5.0F);
        progressRotationPrev(right_BackMidTentacle, dryProgress, rad(20.0), 0.0F, rad(20.0), 5.0F);
        progressRotationPrev(left_BackMidTentacle, dryProgress, rad(15.0), 0.0F, rad(-50.0), 5.0F);
        progressRotationPrev(left_FrontMidTentacle, dryProgress, rad(35.0), rad(15.0), rad(-50.0), 5.0F);
        progressRotationPrev(left_FrontMidTentacleEnd, dryProgress, rad(35.0), rad(-15.0), 0.0F, 5.0F);
        progressRotationPrev(right_FrontMidTentacle, dryProgress, rad(35.0), rad(-15.0), rad(50.0), 5.0F);
        progressRotationPrev(right_FrontMidTentacleEnd, dryProgress, rad(35.0), rad(15.0), 0.0F, 5.0F);
        progressRotationPrev(left_arm, dryProgress, rad(10.0), rad(90.0), 0.0F, 5.0F);
        progressRotationPrev(left_arm2, dryProgress, rad(-10.0), 0.0F, rad(2.0), 5.0F);
        progressRotationPrev(left_arm3, dryProgress, 0.0F, 0.0F, rad(-20.0), 5.0F);
        progressRotationPrev(left_arm4, dryProgress, 0.0F, 0.0F, rad(-8.0), 5.0F);
        progressRotationPrev(right_arm, dryProgress, rad(10.0), rad(-90.0), 0.0F, 5.0F);
        progressRotationPrev(right_arm2, dryProgress, rad(-10.0), 0.0F, rad(-4.0), 5.0F);
        progressRotationPrev(right_arm3, dryProgress, 0.0F, 0.0F, rad(-12.0), 5.0F);
        progressRotationPrev(right_arm4, dryProgress, 0.0F, 0.0F, rad(20.0), 5.0F);
        progressRotationPrev(left_arm, grabProgress, rad(-110.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_arm, grabProgress, rad(-110.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_arm2, grabProgress, rad(40.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_arm2, grabProgress, rad(40.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_arm3, grabProgress, rad(100.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_arm3, grabProgress, rad(100.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_arm4, grabProgress, rad(70.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_arm4, grabProgress, rad(70.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_hand, grabProgress, rad(-120.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_hand, grabProgress, rad(-120.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(left_arm, grabProgress, 0.0F, 2.0F, 0.0F, 5.0F);
        progressPositionPrev(right_arm, grabProgress, 0.0F, 2.0F, 0.0F, 5.0F);
        progressPositionPrev(left_arm4, grabProgress, 0.0F, -2.0F, 1.0F, 5.0F);
        progressPositionPrev(right_arm4, grabProgress, 0.0F, -2.0F, 1.0F, 5.0F);
        progressRotationPrev(
            left_FrontTentacle,
            Math.max(grabProgress, capturedProgress),
            rad(-20.0),
            rad(-20.0),
            0.0F,
            5.0F);
        progressRotationPrev(
            right_FrontTentacle,
            Math.max(grabProgress, capturedProgress),
            rad(-20.0),
            rad(20.0),
            0.0F,
            5.0F);
        progressRotationPrev(
            left_BackTentacle,
            Math.max(grabProgress, capturedProgress),
            rad(-20.0),
            rad(20.0),
            0.0F,
            5.0F);
        progressRotationPrev(
            right_BackTentacle,
            Math.max(grabProgress, capturedProgress),
            rad(-20.0),
            rad(-20.0),
            0.0F,
            5.0F);
        progressRotationPrev(
            left_FrontMidTentacle,
            Math.max(grabProgress, capturedProgress),
            rad(-20.0),
            rad(20.0),
            0.0F,
            5.0F);
        progressRotationPrev(
            right_FrontMidTentacle,
            Math.max(grabProgress, capturedProgress),
            rad(-20.0),
            rad(-20.0),
            0.0F,
            5.0F);
        progressRotationPrev(
            left_BackMidTentacle,
            Math.max(grabProgress, capturedProgress),
            rad(-20.0),
            rad(-20.0),
            0.0F,
            5.0F);
        progressRotationPrev(
            right_BackMidTentacle,
            Math.max(grabProgress, capturedProgress),
            rad(-20.0),
            rad(20.0),
            0.0F,
            5.0F);
        progressRotationPrev(mantle, capturedProgress, rad(-20.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(mantle, capturedProgress, 0.0F, -2.0F, 0.0F, 5.0F);
        progressRotationPrev(head, capturedProgress, rad(20.0), 0.0F, 0.0F, 5.0F);
        swing(right_membrane, swimSpeed, swimDegree, false, 2.0F, 0.0F, limbSwing, limbSwingAmount);
        swing(left_membrane, swimSpeed, swimDegree, true, 2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_FrontTentacle, swimSpeed, swimDegree, true, 0.0F, 0.5F, limbSwing, limbSwingAmount);
        flap(left_FrontTentacle, swimSpeed, swimDegree, true, 0.0F, 0.35F, limbSwing, limbSwingAmount);
        walk(right_FrontTentacle, swimSpeed, swimDegree, true, 0.0F, 0.5F, limbSwing, limbSwingAmount);
        flap(right_FrontTentacle, swimSpeed, swimDegree, false, 0.0F, 0.35F, limbSwing, limbSwingAmount);
        walk(left_BackTentacle, swimSpeed, swimDegree, true, 0.0F, 0.5F, limbSwing, limbSwingAmount);
        flap(left_BackTentacle, swimSpeed, swimDegree, true, 0.0F, 0.35F, limbSwing, limbSwingAmount);
        walk(right_BackTentacle, swimSpeed, swimDegree, true, 0.0F, 0.5F, limbSwing, limbSwingAmount);
        flap(right_BackTentacle, swimSpeed, swimDegree, false, 0.0F, 0.35F, limbSwing, limbSwingAmount);
        walk(right_BackMidTentacle, swimSpeed, swimDegree, true, 0.0F, 0.5F, limbSwing, limbSwingAmount);
        swing(right_BackMidTentacle, swimSpeed, swimDegree, true, 0.0F, -0.75F, limbSwing, limbSwingAmount);
        walk(right_FrontMidTentacle, swimSpeed, swimDegree, true, 0.0F, 0.5F, limbSwing, limbSwingAmount);
        swing(right_FrontMidTentacle, swimSpeed, swimDegree, false, 0.0F, -0.75F, limbSwing, limbSwingAmount);
        walk(left_BackMidTentacle, swimSpeed, swimDegree, true, 0.0F, 0.5F, limbSwing, limbSwingAmount);
        swing(left_BackMidTentacle, swimSpeed, swimDegree, false, 0.0F, -0.75F, limbSwing, limbSwingAmount);
        walk(left_FrontMidTentacle, swimSpeed, swimDegree, true, 0.0F, 0.5F, limbSwing, limbSwingAmount);
        swing(left_FrontMidTentacle, swimSpeed, swimDegree, true, 0.0F, -0.75F, limbSwing, limbSwingAmount);
        walk(left_FrontTentacleEnd, swimSpeed, swimDegree, true, -2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(right_tentacleEnd, swimSpeed, swimDegree, true, -2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_BackTentacleEnd, swimSpeed, swimDegree, true, -2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(right_BackTentacleEnd, swimSpeed, swimDegree, true, -2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(right_BackMidTentacleEnd, swimSpeed, swimDegree, true, -2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_BackMidTentacleEnd, swimSpeed, swimDegree, true, -2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(right_FrontMidTentacleEnd, swimSpeed, swimDegree, true, -2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_FrontMidTentacleEnd, swimSpeed, swimDegree, true, -2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_arm, swimSpeed, swimDegree * 0.1F, true, 0.0F, 0.1F, limbSwing, limbSwingAmount);
        walk(right_arm, swimSpeed, swimDegree * 0.1F, true, 0.0F, 0.1F, limbSwing, limbSwingAmount);
        walk(left_arm2, swimSpeed, swimDegree * 0.1F, false, -2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(right_arm2, swimSpeed, swimDegree * 0.1F, false, -2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_arm3, swimSpeed, swimDegree * 0.1F, true, -4.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(right_arm3, swimSpeed, swimDegree * 0.1F, true, -4.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_arm4, swimSpeed, swimDegree * 0.2F, true, -6.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(right_arm4, swimSpeed, swimDegree * 0.2F, true, -6.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_arm, flailSpeed, flailDegree, true, 2.0F, 0.7F, ageInTicks, flailAmount);
        swing(left_arm, flailSpeed, flailDegree, true, 6.0F, 0.7F, ageInTicks, flailAmount);
        walk(right_arm, flailSpeed, flailDegree, false, 2.0F, -0.7F, ageInTicks, flailAmount);
        swing(right_arm, flailSpeed, flailDegree, false, 6.0F, -0.7F, ageInTicks, flailAmount);
        walk(left_arm2, flailSpeed, flailDegree, true, 0.0F, 0.7F, ageInTicks, flailAmount);
        walk(right_arm2, flailSpeed, flailDegree, false, 0.0F, -0.7F, ageInTicks, flailAmount);
        walk(left_arm3, flailSpeed, flailDegree, true, 0.0F, 0.7F, ageInTicks, flailAmount);
        walk(right_arm3, flailSpeed, flailDegree, false, 0.0F, -0.7F, ageInTicks, flailAmount);
        walk(left_arm4, flailSpeed, flailDegree, true, 0.0F, 0.2F, ageInTicks, flailAmount);
        walk(right_arm4, flailSpeed, flailDegree, false, 0.0F, -0.2F, ageInTicks, flailAmount);
        walk(left_hand, flailSpeed, flailDegree, true, 0.0F, 0.2F, ageInTicks, flailAmount);
        walk(right_hand, flailSpeed, flailDegree, false, 0.0F, -0.2F, ageInTicks, flailAmount);
        walk(left_FrontTentacle, flailSpeed, flailDegree * 0.5F, false, 0.0F, -0.5F, ageInTicks, flailAmount);
        flap(left_FrontTentacle, flailSpeed, flailDegree * 0.5F, false, 0.0F, -0.15F, ageInTicks, flailAmount);
        walk(left_FrontTentacleEnd, flailSpeed, flailDegree * 0.5F, false, 0.0F, -0.85F, ageInTicks, flailAmount);
        walk(right_FrontTentacle, flailSpeed, flailDegree * 0.5F, false, 2.0F, -0.5F, ageInTicks, flailAmount);
        flap(right_FrontTentacle, flailSpeed, flailDegree * 0.5F, true, 2.0F, -0.15F, ageInTicks, flailAmount);
        walk(right_tentacleEnd, flailSpeed, flailDegree * 0.5F, false, 2.0F, -0.85F, ageInTicks, flailAmount);
        walk(left_BackTentacle, flailSpeed, flailDegree * 0.5F, false, 4.0F, -0.5F, ageInTicks, flailAmount);
        flap(left_BackTentacle, flailSpeed, flailDegree * 0.5F, false, 4.0F, -0.15F, ageInTicks, flailAmount);
        walk(left_BackTentacleEnd, flailSpeed, flailDegree * 0.5F, false, 4.0F, -0.85F, ageInTicks, flailAmount);
        walk(right_BackTentacle, flailSpeed, flailDegree * 0.5F, false, 8.0F, -0.5F, ageInTicks, flailAmount);
        flap(right_BackTentacle, flailSpeed, flailDegree * 0.5F, true, 8.0F, -0.15F, ageInTicks, flailAmount);
        walk(right_BackTentacleEnd, flailSpeed, flailDegree * 0.5F, false, 8.0F, -0.85F, ageInTicks, flailAmount);
        walk(left_BackMidTentacle, flailSpeed, flailDegree * 0.5F, false, 10.0F, -0.5F, ageInTicks, flailAmount);
        flap(left_BackMidTentacle, flailSpeed, flailDegree * 0.5F, false, 10.0F, -0.15F, ageInTicks, flailAmount);
        walk(left_BackMidTentacleEnd, flailSpeed, flailDegree * 0.5F, false, 10.0F, -0.85F, ageInTicks, flailAmount);
        walk(right_BackMidTentacle, flailSpeed, flailDegree * 0.5F, false, 12.0F, -0.5F, ageInTicks, flailAmount);
        flap(right_BackMidTentacle, flailSpeed, flailDegree * 0.5F, true, 12.0F, -0.15F, ageInTicks, flailAmount);
        walk(right_BackMidTentacleEnd, flailSpeed, flailDegree * 0.5F, false, 12.0F, -0.85F, ageInTicks, flailAmount);
        walk(left_FrontMidTentacle, flailSpeed, flailDegree * 0.5F, false, 14.0F, -0.5F, ageInTicks, flailAmount);
        flap(left_FrontMidTentacle, flailSpeed, flailDegree * 0.5F, false, 14.0F, -0.15F, ageInTicks, flailAmount);
        walk(left_FrontMidTentacleEnd, flailSpeed, flailDegree * 0.5F, false, 14.0F, -0.85F, ageInTicks, flailAmount);
        walk(right_FrontMidTentacle, flailSpeed, flailDegree * 0.5F, false, 16.0F, -0.5F, ageInTicks, flailAmount);
        flap(right_FrontMidTentacle, flailSpeed, flailDegree * 0.5F, true, 16.0F, -0.15F, ageInTicks, flailAmount);
        walk(right_FrontMidTentacleEnd, flailSpeed, flailDegree * 0.5F, false, 16.0F, -0.85F, ageInTicks, flailAmount);
        walk(left_FrontTentacle, idleSpeed, idleDegree, true, 0.0F, 0.05F, ageInTicks, 1.0F);
        flap(left_FrontTentacle, idleSpeed, idleDegree, true, 0.0F, 0.035F, ageInTicks, 1.0F);
        walk(right_FrontTentacle, idleSpeed, idleDegree, true, 0.0F, 0.05F, ageInTicks, 1.0F);
        flap(right_FrontTentacle, idleSpeed, idleDegree, false, 0.0F, 0.035F, ageInTicks, 1.0F);
        walk(left_BackTentacle, idleSpeed, idleDegree, true, 0.0F, 0.05F, ageInTicks, 1.0F);
        flap(left_BackTentacle, idleSpeed, idleDegree, true, 0.0F, 0.035F, ageInTicks, 1.0F);
        walk(right_BackTentacle, idleSpeed, idleDegree, true, 0.0F, 0.05F, ageInTicks, 1.0F);
        flap(right_BackTentacle, idleSpeed, idleDegree, false, 0.0F, 0.035F, ageInTicks, 1.0F);
        walk(right_BackMidTentacle, idleSpeed, idleDegree, true, 0.0F, 0.05F, ageInTicks, 1.0F);
        swing(right_BackMidTentacle, idleSpeed, idleDegree, true, 0.0F, -0.075F, ageInTicks, 1.0F);
        walk(right_FrontMidTentacle, idleSpeed, idleDegree, true, 0.0F, 0.05F, ageInTicks, 1.0F);
        swing(right_FrontMidTentacle, idleSpeed, idleDegree, false, 0.0F, -0.075F, ageInTicks, 1.0F);
        walk(left_BackMidTentacle, idleSpeed, idleDegree, true, 0.0F, 0.05F, ageInTicks, 1.0F);
        swing(left_BackMidTentacle, idleSpeed, idleDegree, false, 0.0F, -0.075F, ageInTicks, 1.0F);
        walk(left_FrontMidTentacle, idleSpeed, idleDegree, true, 0.0F, 0.05F, ageInTicks, 1.0F);
        swing(left_FrontMidTentacle, idleSpeed, idleDegree, true, 0.0F, -0.075F, ageInTicks, 1.0F);
        walk(left_FrontTentacleEnd, idleSpeed, idleDegree, true, -2.0F, 0.0F, ageInTicks, 1.0F);
        walk(right_tentacleEnd, idleSpeed, idleDegree, true, -2.0F, 0.0F, ageInTicks, 1.0F);
        walk(left_BackTentacleEnd, idleSpeed, idleDegree, true, -2.0F, 0.0F, ageInTicks, 1.0F);
        walk(right_BackTentacleEnd, idleSpeed, idleDegree, true, -2.0F, 0.0F, ageInTicks, 1.0F);
        walk(right_BackMidTentacleEnd, idleSpeed, idleDegree, true, -2.0F, 0.0F, ageInTicks, 1.0F);
        walk(left_BackMidTentacleEnd, idleSpeed, idleDegree, true, -2.0F, 0.0F, ageInTicks, 1.0F);
        walk(right_FrontMidTentacleEnd, idleSpeed, idleDegree, true, -2.0F, 0.0F, ageInTicks, 1.0F);
        walk(left_FrontMidTentacleEnd, idleSpeed, idleDegree, true, -2.0F, 0.0F, ageInTicks, 1.0F);
        walk(left_arm, idleSpeed, idleDegree * 0.1F, true, 0.0F, 0.01F, ageInTicks, 1.0F);
        walk(right_arm, idleSpeed, idleDegree * 0.1F, true, 0.0F, 0.01F, ageInTicks, 1.0F);
        walk(left_arm2, idleSpeed, idleDegree * 0.1F, false, -2.0F, 0.0F, ageInTicks, 1.0F);
        walk(right_arm2, idleSpeed, idleDegree * 0.1F, false, -2.0F, 0.0F, ageInTicks, 1.0F);
        walk(left_arm3, idleSpeed, idleDegree * 0.1F, true, -4.0F, 0.0F, ageInTicks, 1.0F);
        walk(right_arm3, idleSpeed, idleDegree * 0.1F, true, -4.0F, 0.0F, ageInTicks, 1.0F);
        walk(left_arm4, idleSpeed, idleDegree * 0.2F, true, -6.0F, 0.0F, ageInTicks, 1.0F);
        walk(right_arm4, idleSpeed, idleDegree * 0.2F, true, -6.0F, 0.0F, ageInTicks, 1.0F);
        left_pupil.rotateAngleX += f;
        right_pupil.rotateAngleX += f;
        if (grabProgress >= 5.0F) {
            walk(beak, 0.7F, 0.35F, true, 0.0F, 0.0F, ageInTicks, 1.0F);
            bob(beak, 0.7F, 0.35F, true, ageInTicks, 1.0F);
        }

        Entity look = net.minecraft.client.Minecraft.getMinecraft().renderViewEntity;
        if (look != null) {
            // The pupils follow the camera, wider the nearer it is.
            double lx = look.prevPosX + (look.posX - look.prevPosX) * partialTick,
                ly = look.prevPosY + (look.posY - look.prevPosY) * partialTick + look.getEyeHeight(),
                lz = look.prevPosZ + (look.posZ - look.prevPosZ) * partialTick;
            double ex = entity.prevPosX + (entity.posX - entity.prevPosX) * partialTick,
                ey = entity.prevPosY + (entity.posY - entity.prevPosY) * partialTick + entity.getEyeHeight(),
                ez = entity.prevPosZ + (entity.posZ - entity.prevPosZ) * partialTick;
            double dx = lx - ex, d0 = ly - ey, dz = lz - ez;
            float dist = MathHelper.clamp_float((float) Math.sqrt(dx * dx + d0 * d0 + dz * dz) * 0.2F, 0.4F, 1.0F);
            float eyeScale = 1.4F - dist;
            float maxEyeDist = 0.7F;
            double viewYaw = Math.toRadians(entity.prevRotationYaw + 180),
                viewPitch = Math.toRadians(entity.prevSquidPitch);
            double vx = -Math.sin(viewYaw) * Math.cos(viewPitch), vz = Math.cos(viewYaw) * Math.cos(viewPitch);
            double horizontal = Math.sqrt(dx * dx + dz * dz);
            double d1 = horizontal < 1.0E-4 ? 0 : (vx * dx + vz * dz) / horizontal;
            double eyeXz = (MathHelper.sqrt_float((float) Math.abs(d1)) * -2.0F * (float) Math.signum(d1));
            left_pupil.setScale(eyeScale, eyeScale, eyeScale);
            left_pupil.rotationPointZ -= (float) MathHelper
                .clamp_double(-eyeXz, (-maxEyeDist / eyeScale), (maxEyeDist / eyeScale));
            left_pupil.rotationPointY += (float) MathHelper
                .clamp_double(-d0, (-maxEyeDist / eyeScale), (maxEyeDist / eyeScale));
            right_pupil.setScale(eyeScale, eyeScale, eyeScale);
            right_pupil.rotationPointZ += (float) MathHelper
                .clamp_double(eyeXz, (-maxEyeDist / eyeScale), (maxEyeDist / eyeScale));
            right_pupil.rotationPointY += (float) MathHelper
                .clamp_double(-d0, (-maxEyeDist / eyeScale), (maxEyeDist / eyeScale));
        }

    }

    private float getArmRot(EntityGiantSquid entity, int offset, float partialTick, boolean pitch) {
        float rotWrap = MathHelper.wrapAngleTo180_float(
            entity.getRingBuffer(offset, partialTick, pitch) - entity.getRingBuffer(0, partialTick, pitch));
        return MathHelper.clamp_float(rotWrap, -50.0F, 50.0F) * 0.4F * ((float) Math.PI / 180F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityGiantSquid) entity, limbSwing, limbAmount, age, yaw, pitch);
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
