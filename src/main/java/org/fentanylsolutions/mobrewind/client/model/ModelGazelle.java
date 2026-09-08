/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.Entity;

import org.fentanylsolutions.mobrewind.common.entity.EntityGazelle;
import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

public final class ModelGazelle extends AdvancedEntityModel<EntityGazelle> {

    public final AdvancedModelBox body;
    public final AdvancedModelBox neck;
    public final AdvancedModelBox head;
    public final AdvancedModelBox leftEar;
    public final AdvancedModelBox rightEar;
    public final AdvancedModelBox snout;
    public final AdvancedModelBox leftHorn;
    public final AdvancedModelBox rightHorn;
    public final AdvancedModelBox tail;
    public final AdvancedModelBox rightFrontLeg;
    public final AdvancedModelBox leftFrontLeg;
    public final AdvancedModelBox leftBackLeg;
    public final AdvancedModelBox rightBackLeg;

    private final ModelAnimator animator = ModelAnimator.create();

    public ModelGazelle() {
        texWidth = 64;
        texHeight = 64;

        body = box("body", 0, 20.8F, 0);
        body.setTextureOffset(0, 0)
            .addBox(-4, -16.8F, -9, 8, 8, 18, 0, false);

        neck = box("neck", 0, -14.8F, -8);
        body.addChild(neck);
        setRotation(neck, 0.2618F, 0, 0);
        neck.setTextureOffset(0, 0)
            .addBox(-2, -7, -2, 4, 9, 4, 0, false);

        head = box("head", 0, -7, 0);
        neck.addChild(head);
        setRotation(head, -0.2618F, 0, 0);
        head.setTextureOffset(0, 27)
            .addBox(-2.5F, -4, -3, 5, 5, 5, 0, false);

        leftEar = box("left_ear", 1.5F, -3.3F, 0.5F);
        head.addChild(leftEar);
        setRotation(leftEar, -0.2618F, -0.5236F, 0.6109F);
        leftEar.setTextureOffset(0, 38)
            .addBox(-0.5F, -3.7F, -0.5F, 2, 4, 1, 0, false);

        rightEar = box("right_ear", -1.5F, -3.3F, 0.5F);
        head.addChild(rightEar);
        setRotation(rightEar, -0.2618F, 0.5236F, -0.6109F);
        rightEar.setTextureOffset(0, 38)
            .addBox(-1.5F, -3.7F, -0.5F, 2, 4, 1, 0, true);

        snout = box("snout", 0, -0.5F, -2.9F);
        head.addChild(snout);
        snout.setTextureOffset(34, 27)
            .addBox(-1.5F, -1.5F, -3.1F, 3, 3, 3, 0, false);

        leftHorn = box("left_horn", 1.3F, -3.4F, -1.9F);
        head.addChild(leftHorn);
        setRotation(leftHorn, -0.2618F, 0, 0.2618F);
        leftHorn.setTextureOffset(35, 0)
            .addBox(-1, -9, -1, 2, 9, 2, 0, false);

        rightHorn = box("right_horn", -1.3F, -3.4F, -1.9F);
        head.addChild(rightHorn);
        setRotation(rightHorn, -0.2618F, 0, -0.2618F);
        rightHorn.setTextureOffset(35, 0)
            .addBox(-1, -9, -1, 2, 9, 2, 0, true);

        tail = box("tail", 0, -13.8F, 9);
        body.addChild(tail);
        setRotation(tail, 0.3491F, 0, 0);
        tail.setTextureOffset(35, 12)
            .addBox(-2, 0, 0, 4, 5, 0, 0, false);

        rightFrontLeg = box("right_front_leg", 2.5F, -6.8F, -6.5F);
        body.addChild(rightFrontLeg);
        rightFrontLeg.setTextureOffset(34, 34)
            .addBox(-6.5F, -2, -1.5F, 3, 12, 3, 0, true);

        leftFrontLeg = box("left_front_leg", 2.5F, -6.8F, -6.5F);
        body.addChild(leftFrontLeg);
        leftFrontLeg.setTextureOffset(34, 34)
            .addBox(-1.5F, -2, -1.5F, 3, 12, 3, 0, false);

        leftBackLeg = box("left_back_leg", 2.5F, -7.8F, 7.5F);
        body.addChild(leftBackLeg);
        leftBackLeg.setTextureOffset(21, 27)
            .addBox(-1.5F, -1, -1.5F, 3, 12, 3, 0, false);

        rightBackLeg = box("right_back_leg", -2.5F, -7.8F, 7.5F);
        body.addChild(rightBackLeg);
        rightBackLeg.setTextureOffset(21, 27)
            .addBox(-1.5F, -1, -1.5F, 3, 12, 3, 0, true);

        head.setShouldScaleChildren(true);
        updateDefaultPose();
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        EntityGazelle gazelle = (EntityGazelle) entity;
        if (gazelle.isChild()) {
            head.setScale(1.75F, 1.75F, 1.75F);
            leftHorn.setScale(0.4F, 0.4F, 0.4F);
            rightHorn.setScale(0.4F, 0.4F, 0.4F);
            GL11.glPushMatrix();
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            GL11.glTranslatef(0, 1.5F, 0.125F);
            body.render(scale);
            GL11.glPopMatrix();
            head.setScale(1, 1, 1);
            leftHorn.setScale(1, 1, 1);
            rightHorn.setScale(1, 1, 1);
        } else {
            body.render(scale);
        }
    }

    @Override
    public void setupAnim(EntityGazelle gazelle, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        animate(gazelle);

        float idleSpeed = 0.05F;
        float idleDegree = 0.1F;
        ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 2, neck, head);
        walk(neck, idleSpeed, idleDegree, false, 0, 0, ageInTicks, 1);
        flap(tail, idleSpeed * 3, idleDegree, false, 1, 0, ageInTicks, 1);
        walk(head, idleSpeed, -idleDegree, false, 0.5F, 0, ageInTicks, 1);

        if (gazelle.isRunning()) {
            float speed = 0.7F;
            float degree = 0.7F;
            walk(body, speed, degree * 0.2F, true, 0, 0, limbSwing, limbSwingAmount);
            walk(neck, speed, degree * 0.2F, true, 1, 0, limbSwing, limbSwingAmount);
            walk(rightFrontLeg, speed, degree * 1.2F, true, 0, 0, limbSwing, limbSwingAmount);
            walk(leftFrontLeg, speed, degree * 1.2F, true, 0, 0, limbSwing, limbSwingAmount);
            bob(rightFrontLeg, speed, degree * 2, true, limbSwing, limbSwingAmount);
            bob(leftFrontLeg, speed, degree * 2, true, limbSwing, limbSwingAmount);
            walk(rightBackLeg, speed, degree * 1.2F, false, 0, 0, limbSwing, limbSwingAmount);
            walk(leftBackLeg, speed, degree * 1.2F, false, 0, 0, limbSwing, limbSwingAmount);
            flap(rightBackLeg, speed, degree * 0.2F, true, 0, -0.2F, limbSwing, limbSwingAmount);
            flap(leftBackLeg, speed, degree * 0.2F, false, 0, -0.2F, limbSwing, limbSwingAmount);
            bob(body, speed, degree * 8, false, limbSwing, limbSwingAmount);
        } else {
            float speed = 0.7F;
            float degree = 0.4F;
            walk(body, speed, degree * 0.05F, true, 0, 0, limbSwing, limbSwingAmount);
            walk(neck, speed, degree * 0.5F, true, 1, 0, limbSwing, limbSwingAmount);
            walk(head, speed, -degree * 0.5F, true, 1, 0, limbSwing, limbSwingAmount);
            walk(rightFrontLeg, speed, degree * 1.2F, true, 0, 0, limbSwing, limbSwingAmount);
            walk(leftFrontLeg, speed, degree * 1.2F, false, 0, 0, limbSwing, limbSwingAmount);
            walk(rightBackLeg, speed, degree * 1.2F, false, 0, 0, limbSwing, limbSwingAmount);
            walk(leftBackLeg, speed, degree * 1.2F, true, 0, 0, limbSwing, limbSwingAmount);
        }
    }

    private void animate(EntityGazelle gazelle) {
        animator.update(gazelle);

        animator.setAnimation(EntityGazelle.ANIMATION_FLICK_TAIL);
        tailKeyframe(50);
        tailKeyframe(0);
        tailKeyframe(-50);
        tailKeyframe(50);
        tailKeyframe(0);
        tailKeyframe(-50);
        animator.resetKeyframe(2);

        animator.setAnimation(EntityGazelle.ANIMATION_FLICK_EARS);
        earKeyframe(20, 10, 5, 25, 40, -25, -40);
        earKeyframe(-20, -10, -5, 0, 0, 0, 0);
        earKeyframe(20, 10, 5, 5, -40, -5, 40);
        earKeyframe(-20, -10, -5, 25, 40, -25, -40);
        earKeyframe(20, 10, 5, 0, 0, 0, 0);
        animator.startKeyframe(2);
        animator.rotate(body, 0, rad(-5), 0);
        animator.rotate(rightEar, 0, rad(5), rad(-40));
        animator.rotate(leftEar, 0, rad(-5), rad(40));
        animator.endKeyframe();
        animator.resetKeyframe(7);

        animator.setAnimation(EntityGazelle.ANIMATION_EAT_GRASS);
        eatKeyframe(5, 100, -40);
        eatKeyframe(4, 120, -50);
        eatKeyframe(4, 100, -40);
        eatKeyframe(4, 120, -50);
        eatKeyframe(4, 100, -40);
        eatKeyframe(4, 120, -50);
        animator.resetKeyframe(5);
    }

    private void tailKeyframe(float zRotation) {
        animator.startKeyframe(2);
        animator.rotate(tail, 0, 0, rad(zRotation));
        animator.endKeyframe();
    }

    private void earKeyframe(float neckYaw, float headRoll, float bodyYaw, float rightEarYaw, float rightEarRoll,
        float leftEarYaw, float leftEarRoll) {
        animator.startKeyframe(2);
        animator.rotate(neck, rad(25), rad(neckYaw), 0);
        animator.rotate(head, rad(5), 0, rad(headRoll));
        animator.rotate(body, 0, rad(bodyYaw), 0);
        animator.rotate(rightEar, 0, rad(rightEarYaw), rad(rightEarRoll));
        animator.rotate(leftEar, 0, rad(leftEarYaw), rad(leftEarRoll));
        animator.endKeyframe();
    }

    private void eatKeyframe(int duration, float neckPitch, float headPitch) {
        animator.startKeyframe(duration);
        animator.rotate(neck, rad(neckPitch), 0, 0);
        animator.rotate(head, rad(headPitch), 0, 0);
        animator.rotate(body, rad(10), 0, 0);
        animator.move(body, 0, 2, 0);
        animator.rotate(leftBackLeg, rad(-10), 0, 0);
        animator.rotate(rightBackLeg, rad(-10), 0, 0);
        animator.rotate(leftFrontLeg, rad(-10), 0, 0);
        animator.rotate(rightFrontLeg, rad(-10), 0, 0);
        animator.move(leftFrontLeg, 0.1F, -3, 0);
        animator.move(rightFrontLeg, -0.1F, -3, 0);
        animator.move(leftBackLeg, 0, -1, 0);
        animator.move(rightBackLeg, 0, -1, 0);
        animator.move(neck, 0, 1, 0);
        animator.endKeyframe();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.<BasicModelPart>singletonList(body);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays.asList(
            body,
            neck,
            head,
            leftEar,
            rightEar,
            snout,
            leftHorn,
            rightHorn,
            tail,
            rightFrontLeg,
            leftFrontLeg,
            leftBackLeg,
            rightBackLeg);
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
}
