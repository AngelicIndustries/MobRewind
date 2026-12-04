/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityCaiman;

/** Alex's Mobs' caiman model: it walks, swims, bellows with its back vibrating, and holds prey in its jaws. */
public class ModelCaiman extends AdvancedEntityModel<EntityCaiman> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox leftLeg;
    private final AdvancedModelBox leftFoot;
    private final AdvancedModelBox rightLeg;
    private final AdvancedModelBox rightFoot;
    private final AdvancedModelBox leftArm;
    private final AdvancedModelBox leftHand;
    private final AdvancedModelBox rightArm;
    private final AdvancedModelBox rightHand;
    private final AdvancedModelBox tail1;
    private final AdvancedModelBox tail2;
    private final AdvancedModelBox tail3;
    private final AdvancedModelBox head;
    private final AdvancedModelBox bottomJaw;
    private final AdvancedModelBox topJaw;

    public ModelCaiman() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this);
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this);
        body.setRotationPoint(0.0F, -4.0F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-4.0F, -3.0F, -8.0F, 8.0F, 6.0F, 16.0F, 0.0F, false);
        leftLeg = new AdvancedModelBox(this);
        leftLeg.setRotationPoint(4.0F, 1.0F, 6.0F);
        body.addChild(leftLeg);
        leftLeg.setTextureOffset(56, 13)
            .addBox(-1.0F, -1.0F, -4.0F, 3.0F, 4.0F, 5.0F, 0.0F, false);
        leftFoot = new AdvancedModelBox(this);
        leftFoot.setRotationPoint(1.0F, 3.0F, -3.0F);
        leftLeg.addChild(leftFoot);
        leftFoot.setTextureOffset(26, 55)
            .addBox(-2.0F, -0.01F, -4.0F, 5.0F, 0.0F, 5.0F, 0.0F, false);
        rightLeg = new AdvancedModelBox(this);
        rightLeg.setRotationPoint(-4.0F, 1.0F, 6.0F);
        body.addChild(rightLeg);
        rightLeg.setTextureOffset(56, 13)
            .addBox(-2.0F, -1.0F, -4.0F, 3.0F, 4.0F, 5.0F, 0.0F, true);
        rightFoot = new AdvancedModelBox(this);
        rightFoot.setRotationPoint(-1.0F, 3.0F, -3.0F);
        rightLeg.addChild(rightFoot);
        rightFoot.setTextureOffset(26, 55)
            .addBox(-3.0F, -0.01F, -4.0F, 5.0F, 0.0F, 5.0F, 0.0F, true);
        leftArm = new AdvancedModelBox(this);
        leftArm.setRotationPoint(4.2F, 0.2F, -5.5F);
        body.addChild(leftArm);
        leftArm.setTextureOffset(0, 0)
            .addBox(-1.2F, -1.2F, -1.5F, 3.0F, 5.0F, 3.0F, 0.0F, false);
        leftHand = new AdvancedModelBox(this);
        leftHand.setRotationPoint(0.3F, 3.8F, -0.5F);
        leftArm.addChild(leftHand);
        leftHand.setTextureOffset(55, 39)
            .addBox(-2.5F, -0.01F, -4.0F, 5.0F, 0.0F, 5.0F, 0.0F, false);
        rightArm = new AdvancedModelBox(this);
        rightArm.setRotationPoint(-4.2F, 0.2F, -5.5F);
        body.addChild(rightArm);
        rightArm.setTextureOffset(0, 0)
            .addBox(-1.8F, -1.2F, -1.5F, 3.0F, 5.0F, 3.0F, 0.0F, true);
        rightHand = new AdvancedModelBox(this);
        rightHand.setRotationPoint(-0.3F, 3.8F, -0.5F);
        rightArm.addChild(rightHand);
        rightHand.setTextureOffset(55, 39)
            .addBox(-2.5F, -0.01F, -4.0F, 5.0F, 0.0F, 5.0F, 0.0F, true);
        tail1 = new AdvancedModelBox(this);
        tail1.setRotationPoint(0.0F, 0.0F, 7.0F);
        body.addChild(tail1);
        tail1.setTextureOffset(0, 23)
            .addBox(-3.0F, -2.0F, 1.0F, 6.0F, 5.0F, 11.0F, 0.0F, false);
        tail1.setTextureOffset(24, 23)
            .addBox(-2.0F, -3.0F, 7.0F, 4.0F, 1.0F, 5.0F, 0.0F, false);
        tail1.setTextureOffset(50, 28)
            .addBox(-4.0F, -2.0F, 1.0F, 8.0F, 0.0F, 6.0F, 0.0F, false);
        tail2 = new AdvancedModelBox(this);
        tail2.setRotationPoint(0.0F, 1.0F, 12.0F);
        tail1.addChild(tail2);
        tail2.setTextureOffset(39, 13)
            .addBox(-1.5F, -2.0F, 0.0F, 3.0F, 4.0F, 10.0F, 0.0F, false);
        tail2.setTextureOffset(43, 45)
            .addBox(-1.5F, -4.0F, 0.0F, 3.0F, 2.0F, 10.0F, 0.0F, false);
        tail3 = new AdvancedModelBox(this);
        tail3.setRotationPoint(0.0F, 0.0F, 10.0F);
        tail2.addChild(tail3);
        tail3.setTextureOffset(15, 55)
            .addBox(0.0F, -3.0F, 0.0F, 0.0F, 5.0F, 10.0F, 0.0F, false);
        head = new AdvancedModelBox(this);
        head.setRotationPoint(0.0F, 0.0F, -10.0F);
        body.addChild(head);
        head.setTextureOffset(0, 52)
            .addBox(-3.5F, -5.0F, -3.0F, 7.0F, 7.0F, 5.0F, 0.0F, false);
        head.setTextureOffset(58, 0)
            .addBox(-2.5F, -6.0F, -3.0F, 5.0F, 1.0F, 3.0F, 0.0F, false);
        bottomJaw = new AdvancedModelBox(this);
        bottomJaw.setRotationPoint(0.0F, -3.0F, -2.0F);
        head.addChild(bottomJaw);
        bottomJaw.setTextureOffset(0, 40)
            .addBox(-3.0F, 0.0F, -10.0F, 6.0F, 2.0F, 9.0F, 0.0F, false);
        bottomJaw.setTextureOffset(22, 44)
            .addBox(-3.0F, -1.0F, -10.0F, 6.0F, 1.0F, 9.0F, 0.0F, false);
        topJaw = new AdvancedModelBox(this);
        topJaw.setRotationPoint(0.0F, -4.0F, -3.0F);
        head.addChild(topJaw);
        topJaw.setTextureOffset(33, 0)
            .addBox(-3.5F, -1.0F, -10.0F, 7.0F, 2.0F, 10.0F, 0.0F, false);
        topJaw.setTextureOffset(25, 30)
            .addBox(-3.5F, 1.0F, -10.0F, 7.0F, 3.0F, 10.0F, 0.0F, false);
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
            bottomJaw,
            head,
            topJaw,
            tail1,
            tail2,
            tail3,
            leftLeg,
            leftFoot,
            rightLeg,
            rightFoot,
            rightArm,
            rightHand,
            leftArm,
            leftHand);
    }

    @Override
    public void setupAnim(EntityCaiman entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float idleSpeed = 0.05F;
        float idleDegree = 0.1F;
        float walkSpeed = 1.0F;
        float walkDegree = 1.0F;
        float swimSpeed = 0.65F;
        float swimDegree = 0.65F;
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float swimProgress = (entity.prevSwimProgress + (entity.swimProgress - entity.prevSwimProgress) * partialTick)
            * 0.2F;
        float grabProgress = entity.prevHoldProgress + (entity.holdProgress - entity.prevHoldProgress) * partialTick;
        float vibrateProgress = (entity.prevVibrateProgress
            + (entity.vibrateProgress - entity.prevVibrateProgress) * partialTick) * 0.2F;
        float sitProgress = entity.prevSitProgress + (entity.sitProgress - entity.prevSitProgress) * partialTick;
        float walkAmount = (1.0F - swimProgress) * limbSwingAmount;
        float swimAmount = swimProgress * limbSwingAmount;
        progressRotationPrev(rightArm, swimProgress, rad(75.0), 0.0F, rad(60.0), 1.0F);
        progressRotationPrev(leftArm, swimProgress, rad(75.0), 0.0F, rad(-60.0), 1.0F);
        progressRotationPrev(rightLeg, swimProgress, rad(75.0), 0.0F, rad(60.0), 1.0F);
        progressRotationPrev(leftLeg, swimProgress, rad(75.0), 0.0F, rad(-60.0), 1.0F);
        progressPositionPrev(head, swimAmount, 0.0F, 2.0F, 0.0F, 1.0F);
        progressPositionPrev(head, entity.holdProgress, 0.0F, 0.0F, 2.0F, 5.0F);
        progressPositionPrev(bottomJaw, grabProgress, 0.0F, 1.0F, 0.0F, 5.0F);
        progressRotationPrev(topJaw, grabProgress, rad(-15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(bottomJaw, grabProgress, rad(25.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, sitProgress, rad(10.0), rad(-20.0), 0.0F, 5.0F);
        progressRotationPrev(body, sitProgress, 0.0F, rad(10.0), 0.0F, 5.0F);
        progressPositionPrev(tail1, sitProgress, -1.0F, 0.0F, -1.0F, 5.0F);
        progressRotationPrev(tail1, sitProgress, 0.0F, rad(40.0), 0.0F, 5.0F);
        progressRotationPrev(tail2, sitProgress, 0.0F, rad(40.0), 0.0F, 5.0F);
        progressRotationPrev(tail3, sitProgress, 0.0F, rad(50.0), 0.0F, 5.0F);
        bob(head, idleSpeed, idleDegree * 5.0F, false, ageInTicks, 1.0F);
        bob(body, 20.0F, 0.5F, false, ageInTicks, vibrateProgress);
        swing(body, 20.0F, 0.04F, false, 3.0F, 0.0F, ageInTicks, vibrateProgress);
        swing(head, 0.5F, 0.4F, true, 2.0F, 0.0F, ageInTicks, grabProgress * 0.2F);
        swing(body, 0.5F, 0.4F, false, 2.0F, 0.0F, ageInTicks, grabProgress * 0.2F);
        swing(tail1, 0.5F, 0.4F, false, 4.0F, 0.0F, ageInTicks, grabProgress * 0.2F);
        swing(tail2, 0.5F, 0.4F, false, 3.0F, 0.0F, ageInTicks, grabProgress * 0.2F);
        head.rotationPointX += walkValue(ageInTicks, grabProgress * 0.2F, 0.5F, 2.0F, 2.0F, false);
        swing(tail1, idleSpeed, idleDegree, false, 3.0F, 0.0F, ageInTicks, 1.0F);
        swing(tail2, idleSpeed, idleDegree, false, 2.0F, 0.0F, ageInTicks, 1.0F);
        swing(tail3, idleSpeed, idleDegree, false, 1.0F, 0.0F, ageInTicks, 1.0F);
        flap(body, walkSpeed, walkDegree * 0.1F, true, 1.0F, 0.0F, limbSwing, walkAmount);
        flap(head, walkSpeed, walkDegree * 0.1F, false, 1.0F, 0.0F, limbSwing, walkAmount);
        flap(leftLeg, walkSpeed, walkDegree * 0.1F, false, 1.0F, 0.0F, limbSwing, walkAmount);
        flap(rightLeg, walkSpeed, walkDegree * 0.1F, false, 1.0F, 0.0F, limbSwing, walkAmount);
        flap(leftArm, walkSpeed, walkDegree * 0.1F, false, 1.0F, 0.0F, limbSwing, walkAmount);
        flap(rightArm, walkSpeed, walkDegree * 0.1F, false, 1.0F, 0.0F, limbSwing, walkAmount);
        flap(tail1, walkSpeed, walkDegree * 0.1F, true, -1.0F, 0.0F, limbSwing, walkAmount);
        swing(tail1, walkSpeed, walkDegree * 0.3F, false, 0.0F, 0.0F, limbSwing, walkAmount);
        swing(tail2, walkSpeed, walkDegree * 0.3F, false, 1.0F, 0.0F, limbSwing, walkAmount);
        swing(tail3, walkSpeed, walkDegree * 0.3F, false, -1.0F, 0.0F, limbSwing, walkAmount);
        bob(head, walkSpeed, walkDegree * -1.0F, false, limbSwing, walkAmount);
        float bodyBob = walkValue(limbSwing, walkAmount, walkSpeed, 0.5F, 1.0F, true) - walkAmount * 2.0F;
        body.rotationPointY += bodyBob;
        walk(leftArm, walkSpeed, walkDegree * 0.4F, true, 0.0F, 0.0F, limbSwing, walkAmount);
        walk(leftHand, walkSpeed, walkDegree * 0.2F, true, -3.0F, 0.1F, limbSwing, walkAmount);
        leftArm.rotationPointY += Math.min(0.0F, walkValue(limbSwing, walkAmount, walkSpeed, -1.5F, 3.0F, false))
            - bodyBob;
        leftArm.rotationPointZ += walkValue(limbSwing, walkAmount, walkSpeed, -1.5F, walkDegree * 3.0F, false);
        leftHand.rotationPointY += Math
            .min(0.0F, walkValue(limbSwing, walkAmount, walkSpeed, -2.5F, walkDegree * 1.0F, true));
        walk(rightArm, walkSpeed, walkDegree * 0.4F, false, 0.0F, 0.0F, limbSwing, walkAmount);
        walk(rightHand, walkSpeed, walkDegree * 0.2F, false, -3.0F, -0.1F, limbSwing, walkAmount);
        rightArm.rotationPointY += Math.min(0.0F, walkValue(limbSwing, walkAmount, walkSpeed, -1.5F, 3.0F, true))
            - bodyBob;
        rightArm.rotationPointZ += walkValue(limbSwing, walkAmount, walkSpeed, -1.5F, walkDegree * 3.0F, true);
        rightHand.rotationPointY += Math
            .min(0.0F, walkValue(limbSwing, walkAmount, walkSpeed, -2.5F, walkDegree * 1.0F, false));
        walk(leftLeg, walkSpeed, walkDegree * 0.3F, false, 1.0F, 0.0F, limbSwing, walkAmount);
        walk(leftFoot, walkSpeed, walkDegree * 0.2F, false, -2.0F, -0.1F, limbSwing, walkAmount);
        leftLeg.rotationPointY += Math.min(0.0F, walkValue(limbSwing, walkAmount, walkSpeed, -0.5F, 3.0F, true))
            - bodyBob;
        leftLeg.rotationPointZ += walkValue(limbSwing, walkAmount, walkSpeed, -0.5F, walkDegree * 3.0F, true);
        leftLeg.rotationPointY += Math
            .min(0.0F, walkValue(limbSwing, walkAmount, walkSpeed, -2.0F, walkDegree * 0.5F, false));
        walk(rightLeg, walkSpeed, walkDegree * 0.3F, true, 1.0F, 0.0F, limbSwing, walkAmount);
        walk(rightFoot, walkSpeed, walkDegree * 0.2F, true, -2.0F, 0.1F, limbSwing, walkAmount);
        rightLeg.rotationPointY += Math.min(0.0F, walkValue(limbSwing, walkAmount, walkSpeed, -0.5F, 3.0F, false))
            - bodyBob;
        rightLeg.rotationPointZ += walkValue(limbSwing, walkAmount, walkSpeed, -0.5F, walkDegree * 3.0F, false);
        rightFoot.rotationPointY += Math
            .min(0.0F, walkValue(limbSwing, walkAmount, walkSpeed, -2.0F, walkDegree * 0.5F, true));
        walk(rightArm, swimSpeed, swimDegree, false, 0.0F, -0.25F, limbSwing, swimAmount);
        walk(leftArm, swimSpeed, swimDegree, false, 0.0F, -0.25F, limbSwing, swimAmount);
        walk(rightLeg, swimSpeed, swimDegree, true, 0.0F, 0.25F, limbSwing, swimAmount);
        walk(leftLeg, swimSpeed, swimDegree, true, 0.0F, 0.25F, limbSwing, swimAmount);
        swing(body, swimSpeed, swimDegree * 0.4F, false, 1.5F, 0.0F, limbSwing, swimAmount);
        swing(head, swimSpeed, swimDegree * 0.1F, true, 2.0F, 0.0F, limbSwing, swimAmount);
        chainSwing(
            new AdvancedModelBox[] { tail1, tail2, tail3 },
            swimSpeed,
            swimDegree * 1.0F,
            -2.5,
            limbSwing,
            swimAmount);
        ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1.0F, head);
    }

    private float walkValue(float limbSwing, float limbSwingAmount, float speed, float offset, float degree,
        boolean inverse) {
        return (float) (Math.cos((limbSwing * speed + offset)) * degree * limbSwingAmount * (inverse ? -1 : 1));
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityCaiman) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                float f = 1.25F;
                head.setScale(f, f, f);
                head.setShouldScaleChildren(true);
                GL11.glScalef(0.25F, 0.25F, 0.25F);
                GL11.glTranslatef(0.0F, 4.5F, 0.125F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
            if (isChild) {
                head.setScale(1.0F, 1.0F, 1.0F);
            }
        }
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
