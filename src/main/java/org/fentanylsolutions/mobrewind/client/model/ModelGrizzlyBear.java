/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.Entity;

import org.fentanylsolutions.mobrewind.common.entity.EntityGrizzlyBear;
import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

public final class ModelGrizzlyBear extends AdvancedEntityModel<EntityGrizzlyBear> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox midBody;
    public final AdvancedModelBox head;
    public final AdvancedModelBox snout;
    public final AdvancedModelBox leftEar;
    public final AdvancedModelBox rightEar;
    public final AdvancedModelBox leftLeg;
    public final AdvancedModelBox rightLeg;
    public final AdvancedModelBox leftArm;
    public final AdvancedModelBox rightArm;

    private final ModelAnimator animator = ModelAnimator.create();
    private float partialTick;

    public ModelGrizzlyBear() {
        texWidth = 128;
        texHeight = 128;

        root = new AdvancedModelBox(this, "root");
        root.setPos(0, 24, 0);

        body = new AdvancedModelBox(this, "body");
        body.setPos(0, -19, 6);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-7, -7, -19, 14F, 15F, 28F, 0, false);
        body.setTextureOffset(0, 44)
            .addBox(-6, 8, -19, 12F, 3F, 28F, 0, false);

        midBody = new AdvancedModelBox(this, "mid_body");
        midBody.setPos(0, 0.5F, -4);
        body.addChild(midBody);
        midBody.setTextureOffset(27, 99)
            .addBox(-8, -8.5F, -6, 16F, 17F, 12F, 0.1F, false);

        head = new AdvancedModelBox(this, "head");
        head.setPos(0, -0.8F, -21);
        body.addChild(head);
        head.setTextureOffset(57, 0)
            .addBox(-5, -5, -6, 10F, 10F, 8F, 0, false);

        snout = new AdvancedModelBox(this, "snout");
        snout.setPos(0, 0, -6);
        head.addChild(snout);
        snout.setTextureOffset(0, 17)
            .addBox(-2, 0, -5, 4F, 5F, 5F, 0, false);

        leftEar = new AdvancedModelBox(this, "left_ear");
        leftEar.setPos(3.5F, -5, -3);
        head.addChild(leftEar);
        leftEar.setTextureOffset(14, 17)
            .addBox(-1.5F, -2, -1, 3F, 2F, 2F, 0, false);

        rightEar = new AdvancedModelBox(this, "right_ear");
        rightEar.setPos(-3.5F, -5, -3);
        head.addChild(rightEar);
        rightEar.setTextureOffset(14, 17)
            .addBox(-1.5F, -2, -1, 3F, 2F, 2F, 0, true);

        leftLeg = new AdvancedModelBox(this, "left_leg");
        leftLeg.setPos(3.8F, 8, 4);
        body.addChild(leftLeg);
        leftLeg.setTextureOffset(0, 76)
            .addBox(-3, 0, -3, 6F, 11F, 8F, 0, false);

        rightLeg = new AdvancedModelBox(this, "right_leg");
        rightLeg.setPos(-3.8F, 8, 4);
        body.addChild(rightLeg);
        rightLeg.setTextureOffset(0, 76)
            .addBox(-3, 0, -3, 6F, 11F, 8F, 0, true);

        leftArm = new AdvancedModelBox(this, "left_arm");
        leftArm.setPos(4.5F, 4, -13);
        body.addChild(leftArm);
        leftArm.setTextureOffset(74, 78)
            .addBox(-3, -3, -3, 6F, 18F, 7F, 0, false);

        rightArm = new AdvancedModelBox(this, "right_arm");
        rightArm.setPos(-4.5F, 4, -13);
        body.addChild(rightArm);
        rightArm.setTextureOffset(74, 78)
            .addBox(-3, -3, -3, 6F, 18F, 7F, 0, true);

        head.setShouldScaleChildren(true);
        updateDefaultPose();
    }

    @Override
    public void prepareMobModel(EntityGrizzlyBear bear, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        EntityGrizzlyBear bear = (EntityGrizzlyBear) entity;
        if (bear.isChild()) {
            head.setScale(1.75F, 1.75F, 1.75F);
            GL11.glPushMatrix();
            GL11.glScalef(0.35F, 0.35F, 0.35F);
            GL11.glTranslatef(0, 2.75F, 0.125F);
            root.render(scale);
            GL11.glPopMatrix();
            head.setScale(1, 1, 1);
        } else {
            root.render(scale);
        }
    }

    @Override
    public void setupAnim(EntityGrizzlyBear bear, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        animate(bear);

        float walkSpeed = 0.7F;
        float walkDegree = 0.7F;
        float eatSpeed = 0.8F;
        float eatDegree = 0.3F;
        float sit = bear.prevSitProgress + (bear.sitProgress - bear.prevSitProgress) * partialTick;
        float stand = bear.prevStandProgress + (bear.standProgress - bear.prevStandProgress) * partialTick;

        progressRotationPrev(body, sit, rad(-80), 0, 0, 10);
        progressRotationPrev(head, sit, rad(80), 0, 0, 10);
        progressPositionPrev(body, sit, 0, 10, 0, 10);
        progressRotationPrev(leftLeg, sit, 0, rad(10), rad(-30), 10);
        progressRotationPrev(rightLeg, sit, 0, rad(-10), rad(30), 10);
        progressRotationPrev(leftArm, sit, rad(25), rad(10), 0, 10);
        progressRotationPrev(rightArm, sit, rad(25), rad(-10), 0, 10);
        progressPositionPrev(head, sit, 0, 4, -1, 10);

        if (Math.max(stand, sit) > 5) {
            head.rotateAngleZ += rad(netHeadYaw);
        } else {
            head.rotateAngleY += rad(netHeadYaw);
        }
        head.rotateAngleX += rad(headPitch);

        progressRotationPrev(leftLeg, stand, rad(80), 0, 0, 10);
        progressRotationPrev(rightLeg, stand, rad(80), 0, 0, 10);
        progressPositionPrev(leftLeg, stand, 0, -4, 4, 10);
        progressPositionPrev(rightLeg, stand, 0, -4, 4, 10);
        progressPositionPrev(head, stand, 0, 1, -1, 10);
        progressPositionPrev(body, stand, 0, -1, -5, 10);
        progressRotationPrev(body, stand, rad(-80), 0, 0, 10);
        progressRotationPrev(head, stand, rad(80), 0, 0, 10);
        progressRotationPrev(leftArm, stand, rad(35), rad(-10), 0, 10);
        progressRotationPrev(rightArm, stand, rad(35), rad(10), 0, 10);

        walk(leftLeg, walkSpeed, walkDegree, false, 0, 0, limbSwing, limbSwingAmount);
        bob(leftLeg, walkSpeed, walkDegree, false, limbSwing, limbSwingAmount);
        walk(rightLeg, walkSpeed, walkDegree, true, 0, 0, limbSwing, limbSwingAmount);
        bob(rightLeg, walkSpeed, walkDegree, false, limbSwing, limbSwingAmount);

        if (stand == 0 && sit == 0) {
            walk(rightArm, walkSpeed, walkDegree, false, 0, 0, limbSwing, limbSwingAmount);
            walk(leftArm, walkSpeed, walkDegree, true, 0, 0, limbSwing, limbSwingAmount);
            flap(midBody, walkSpeed, walkDegree * 0.2F, false, 1, 0, limbSwing, limbSwingAmount);
            flap(body, walkSpeed, walkDegree * 0.2F, false, 2, 0, limbSwing, limbSwingAmount);
        } else {
            walk(rightArm, walkSpeed, walkDegree * 0.1F, false, 0, 0, limbSwing, limbSwingAmount);
            walk(leftArm, walkSpeed, walkDegree * 0.1F, true, 0, 0, limbSwing, limbSwingAmount);
            if (bear.isEating()) {
                walk(rightArm, eatSpeed, eatDegree, true, 1, 0.6F, ageInTicks, 1);
                walk(leftArm, eatSpeed, eatDegree, true, 1, 0.6F, ageInTicks, 1);
                walk(body, eatSpeed, eatDegree * 0.1F, true, 2, 0.1F, ageInTicks, 1);
                walk(head, eatSpeed, eatDegree * 0.3F, false, 1, 0.3F, ageInTicks, 1);
            }
        }

        flap(head, walkSpeed, walkDegree * -0.1F, false, 2, 0, limbSwing, limbSwingAmount);
        bob(body, walkSpeed, walkDegree, true, limbSwing, limbSwingAmount);
    }

    private void animate(EntityGrizzlyBear bear) {
        animator.update(bear);

        animator.setAnimation(EntityGrizzlyBear.ANIMATION_MAUL);
        maulKeyframe(4, 6, 70, -25);
        maulKeyframe(4, 2, -25, 70);
        maulKeyframe(4, 6, 70, -25);
        maulKeyframe(4, 2, -25, 70);
        animator.resetKeyframe(4);

        animator.setAnimation(EntityGrizzlyBear.ANIMATION_SWIPE_RIGHT);
        animator.startKeyframe(7);
        animator.rotate(body, 0, rad(20), 0);
        animator.rotate(midBody, 0, rad(10), 0);
        animator.rotate(head, 0, 0, rad(10));
        animator.rotate(leftArm, rad(65), 0, rad(-100));
        animator.rotate(rightArm, rad(-15), 0, rad(10));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.rotate(body, 0, rad(-30), 0);
        animator.rotate(midBody, 0, rad(-15), 0);
        animator.rotate(leftArm, rad(20), 0, rad(80));
        animator.rotate(rightArm, rad(-15), 0, rad(20));
        animator.endKeyframe();
        animator.resetKeyframe(3);

        animator.setAnimation(EntityGrizzlyBear.ANIMATION_SWIPE_LEFT);
        animator.startKeyframe(7);
        animator.rotate(body, 0, rad(-20), 0);
        animator.rotate(midBody, 0, rad(-10), 0);
        animator.rotate(head, 0, 0, rad(-10));
        animator.rotate(rightArm, rad(65), 0, rad(100));
        animator.rotate(leftArm, rad(-15), 0, rad(-10));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.rotate(body, 0, rad(30), 0);
        animator.rotate(midBody, 0, rad(15), 0);
        animator.rotate(rightArm, rad(-20), 0, rad(-80));
        animator.rotate(leftArm, rad(15), 0, rad(-20));
        animator.endKeyframe();
        animator.resetKeyframe(3);

        animator.setAnimation(EntityGrizzlyBear.ANIMATION_SNIFF);
        animator.startKeyframe(3);
        animator.rotate(head, rad(20), rad(3), 0);
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(head, rad(-10), 0, 0);
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(head, rad(20), rad(-3), 0);
        animator.endKeyframe();
        animator.resetKeyframe(3);
    }

    private void maulKeyframe(int duration, float bodyX, float leftArmX, float rightArmX) {
        animator.startKeyframe(duration);
        animator.rotate(body, rad(bodyX), 0, 0);
        animator.rotate(leftArm, rad(leftArmX), 0, 0);
        animator.rotate(rightArm, rad(rightArmX), 0, 0);
        animator.endKeyframe();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.<BasicModelPart>singletonList(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays.asList(root, body, midBody, head, snout, leftEar, rightEar, leftLeg, rightLeg, leftArm, rightArm);
    }

    private static float rad(float degrees) {
        return degrees * (float) Math.PI / 180;
    }
}
