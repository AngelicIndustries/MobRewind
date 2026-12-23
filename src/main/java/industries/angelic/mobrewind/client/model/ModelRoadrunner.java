/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

import industries.angelic.mobrewind.common.entity.EntityRoadrunner;

public final class ModelRoadrunner extends AdvancedEntityModel<EntityRoadrunner> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox leftWing;
    public final AdvancedModelBox rightWing;
    public final AdvancedModelBox tail;
    public final AdvancedModelBox neck;
    public final AdvancedModelBox beak;
    public final AdvancedModelBox rightSpin;
    public final AdvancedModelBox leftSpin;
    public final AdvancedModelBox leftLeg;
    public final AdvancedModelBox leftKnee;
    public final AdvancedModelBox leftFoot;
    public final AdvancedModelBox rightLeg;
    public final AdvancedModelBox rightKnee;
    public final AdvancedModelBox rightFoot;

    private float partialTick;

    public ModelRoadrunner() {
        texWidth = 64;
        texHeight = 64;

        root = box("root", 0, 24, 0);

        body = box("body", 0, -7, 0);
        root.addChild(body);
        body.setTextureOffset(23, 14)
            .addBox(-2, -2, -3, 4, 4, 7, 0, false);

        leftWing = box("left_wing", 2, -1, -3);
        body.addChild(leftWing);
        setRotation(leftWing, -0.0873F, 0.1309F, -0.1745F);
        leftWing.setTextureOffset(0, 14)
            .addBox(0, 0, 0, 0, 4, 11, 0, false);

        rightWing = box("right_wing", -2, -1, -3);
        body.addChild(rightWing);
        setRotation(rightWing, -0.0873F, -0.1309F, 0.1745F);
        rightWing.setTextureOffset(0, 14)
            .addBox(0, 0, 0, 0, 4, 11, 0, true);

        tail = box("tail", 0, -1.6F, 4);
        body.addChild(tail);
        setRotation(tail, 0.6545F, 0, 0);
        tail.setTextureOffset(0, 0)
            .addBox(-4, 0, 0, 8, 0, 13, 0, false);

        neck = box("neck", 0, -0.7F, -2.9F);
        body.addChild(neck);
        setRotation(neck, 0.6545F, 0, 0);
        neck.setTextureOffset(0, 0)
            .addBox(-1.5F, -6, -1.3F, 3, 8, 3, 0, false);
        neck.setTextureOffset(0, 14)
            .addBox(0, -8, -1.3F, 0, 4, 5, 0, false);
        neck.setShouldScaleChildren(true);

        beak = box("beak", 0, -4.5F, -0.8F);
        neck.addChild(beak);
        setRotation(beak, -0.3491F, 0, 0);
        beak.setTextureOffset(12, 14)
            .addBox(-0.5F, -0.5F, -4.2F, 1, 1, 4, 0, false);
        beak.setTextureOffset(47, 22)
            .addBox(-1, -0.1F, -2.1F, 2, 1, 2, 0, false);

        rightSpin = box("right_spin", -1.5F, 4.5F, 1.5F);
        body.addChild(rightSpin);
        setRotation(rightSpin, 0.5236F, 0, 0);
        rightSpin.setTextureOffset(42, 9)
            .addBox(-1, -2.5F, -2.5F, 2, 5, 5, 0, true);

        leftSpin = box("left_spin", 1.5F, 4.5F, 1.5F);
        body.addChild(leftSpin);
        setRotation(leftSpin, 0.5236F, 0, 0);
        leftSpin.setTextureOffset(42, 9)
            .addBox(-1, -2.5F, -2.5F, 2, 5, 5, 0, false);

        leftLeg = box("left_leg", 1.5F, 2, 3);
        body.addChild(leftLeg);
        setRotation(leftLeg, 0.5672F, 0, 0);
        leftLeg.setTextureOffset(0, 0)
            .addBox(-0.5F, 0, 0, 1, 2, 0, 0, false);

        leftKnee = box("left_knee", 0, 2, 0);
        leftLeg.addChild(leftKnee);
        setRotation(leftKnee, -1.1781F, 0, 0);
        leftKnee.setTextureOffset(0, 14)
            .addBox(-0.5F, 0, 0, 1, 4, 0, 0, false);

        leftFoot = box("left_foot", 0, 4, 0);
        leftKnee.addChild(leftFoot);
        setRotation(leftFoot, -0.9599F, 0, 0);
        leftFoot.setTextureOffset(23, 14)
            .addBox(-1.5F, -2.5F, 0, 3, 5, 0, 0, false);

        rightLeg = box("right_leg", -1.5F, 2, 3);
        body.addChild(rightLeg);
        setRotation(rightLeg, 0.5672F, 0, 0);
        rightLeg.setTextureOffset(0, 0)
            .addBox(-0.5F, 0, 0, 1, 2, 0, 0, true);

        rightKnee = box("right_knee", 0, 2, 0);
        rightLeg.addChild(rightKnee);
        setRotation(rightKnee, -1.1781F, 0, 0);
        rightKnee.setTextureOffset(0, 14)
            .addBox(-0.5F, 0, 0, 1, 4, 0, 0, true);

        rightFoot = box("right_foot", 0, 4, 0);
        rightKnee.addChild(rightFoot);
        setRotation(rightFoot, -0.9599F, 0, 0);
        rightFoot.setTextureOffset(23, 14)
            .addBox(-1.5F, -2.5F, 0, 3, 5, 0, 0, true);

        updateDefaultPose();
    }

    @Override
    public void prepareMobModel(EntityRoadrunner roadrunner, float limbSwing, float limbSwingAmount,
        float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        EntityRoadrunner roadrunner = (EntityRoadrunner) entity;
        if (roadrunner.isChild()) {
            neck.setScale(1.75F, 1.75F, 1.75F);
            GL11.glPushMatrix();
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            GL11.glTranslatef(0, 1.5F, 0.125F);
            root.render(scale);
            GL11.glPopMatrix();
            neck.setScale(1, 1, 1);
        } else {
            root.render(scale);
        }
    }

    @Override
    public void setupAnim(EntityRoadrunner roadrunner, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float walkSpeed = 0.9F;
        float walkDegree = 0.4F;
        float idleSpeed = 0.1F;
        float idleDegree = 0.4F;
        float runProgress = 5 * limbSwingAmount;
        float biteProgress = roadrunner.previousAttackProgress
            + (roadrunner.attackProgress - roadrunner.previousAttackProgress) * partialTick;

        progressRotationPrev(neck, biteProgress, rad(55), 0, 0, 5);
        progressRotationPrev(body, runProgress, rad(-5), 0, 0, 5);
        progressRotationPrev(neck, runProgress, rad(25), 0, 0, 5);
        progressRotationPrev(rightLeg, runProgress, rad(-15), 0, 0, 5);
        progressRotationPrev(leftLeg, runProgress, rad(-15), 0, 0, 5);
        progressRotationPrev(tail, runProgress, rad(-10), 0, 0, 5);
        progressRotationPrev(rightWing, runProgress, rad(-10), rad(-30), rad(40), 5);
        progressRotationPrev(leftWing, runProgress, rad(-10), rad(30), rad(-40), 5);

        swing(tail, idleSpeed, idleDegree, false, 0, 0, ageInTicks, 1);
        walk(neck, idleSpeed, idleDegree * 0.2F, false, 0, -0.1F, ageInTicks, 1);
        walk(rightLeg, walkSpeed, walkDegree * 1.2F, false, 0, 0, limbSwing, limbSwingAmount);
        walk(leftLeg, walkSpeed, walkDegree * 1.2F, true, 0, 0, limbSwing, limbSwingAmount);
        walk(rightKnee, walkSpeed, walkDegree * 0.5F, false, 0, 0, limbSwing, limbSwingAmount);
        walk(leftKnee, walkSpeed, walkDegree * 0.5F, true, 0, 0, limbSwing, limbSwingAmount);
        flap(leftWing, walkSpeed, walkDegree, true, 2, 0.1F, limbSwing, limbSwingAmount);
        flap(rightWing, walkSpeed, walkDegree, false, 2, 0.1F, limbSwing, limbSwingAmount);

        leftFoot.rotateAngleX = -(leftLeg.rotateAngleX + leftKnee.rotateAngleX + body.rotateAngleX) - rad(90);
        rightFoot.rotateAngleX = -(rightLeg.rotateAngleX + rightKnee.rotateAngleX + body.rotateAngleX) - rad(90);
        leftLeg.rotationPointY += 1.5F * ((float) Math.sin(limbSwing * walkSpeed + 2) * limbSwingAmount * walkDegree
            - limbSwingAmount * walkDegree);
        rightLeg.rotationPointY += 1.5F * ((float) Math.sin(-limbSwing * walkSpeed - 2) * limbSwingAmount * walkDegree
            - limbSwingAmount * walkDegree);

        float flapRotation = lerp(partialTick, roadrunner.previousWingRotation, roadrunner.wingRotation);
        float flapStrength = lerp(partialTick, roadrunner.previousFlapAmount, roadrunner.flapAmount);
        float wingSwing = (MathHelper.sin(flapRotation) + 1) * flapStrength;
        flap(leftWing, 0.95F, 0.9F, true, 0, 0.2F, wingSwing, wingSwing > 0 ? 1 : 0);
        flap(rightWing, 0.95F, 0.9F, false, 0, 0.2F, wingSwing, wingSwing > 0 ? 1 : 0);

        if (limbSwingAmount > 0.5F && roadrunner.isMeep()) {
            rightSpin.showModel = true;
            leftSpin.showModel = true;
            rightLeg.showModel = false;
            leftLeg.showModel = false;
            float wobbleXZ = 1 + (1 + MathHelper.sin(ageInTicks * 0.6F - 3)) * 0.6F;
            float wobbleY = 1 + (1 + MathHelper.sin(ageInTicks * 0.6F - 2)) * 0.6F;
            rightSpin.setScale(1, wobbleY, wobbleXZ);
            leftSpin.setScale(1, wobbleY, wobbleXZ);
            rightSpin.rotateAngleX += limbSwingAmount * ageInTicks * 2;
            leftSpin.rotateAngleX += limbSwingAmount * ageInTicks * 2;
            bob(body, walkSpeed, walkDegree * 5, true, limbSwing, limbSwingAmount);
        } else {
            rightSpin.showModel = false;
            leftSpin.showModel = false;
            rightLeg.showModel = true;
            leftLeg.showModel = true;
            walk(tail, walkSpeed, walkDegree, false, 2, 0, limbSwing, limbSwingAmount);
            walk(neck, walkSpeed, walkDegree * 0.7F, false, 1, -0.2F, limbSwing, limbSwingAmount);
            bob(body, walkSpeed * 2, walkDegree * 2, false, limbSwing, limbSwingAmount);
        }

        neck.rotateAngleY += rad(netHeadYaw);
        neck.rotateAngleX += rad(headPitch);
        if (wingSwing > 0 || runProgress > 0) WingClearance.apply(roadrunner, ageInTicks, 1, leftWing, rightWing);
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
            beak,
            leftLeg,
            rightLeg,
            leftWing,
            rightWing,
            tail,
            rightSpin,
            leftSpin,
            leftKnee,
            rightKnee,
            leftFoot,
            rightFoot);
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
