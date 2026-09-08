/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.Entity;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityGorilla;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

public final class ModelGorilla extends AdvancedEntityModel<EntityGorilla> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox chest;
    public final AdvancedModelBox head;
    public final AdvancedModelBox foreheadDK;
    public final AdvancedModelBox mouth;
    public final AdvancedModelBox leftArm;
    public final AdvancedModelBox rightArm;
    public final AdvancedModelBox leftLeg;
    public final AdvancedModelBox rightLeg;

    private final ModelAnimator animator = ModelAnimator.create();
    private float partialTick;
    private static final Map<Integer, Integer> LAST_TRACE_TICKS = new HashMap<>();

    public ModelGorilla() {
        texWidth = 128;
        texHeight = 128;

        root = new AdvancedModelBox(this, "root");
        root.setPos(0, 24, 0);

        body = new AdvancedModelBox(this, "body");
        body.setPos(0, -14, 3);
        root.addChild(body);
        body.setTextureOffset(0, 23)
            .addBox(-4.5F, -4, -3, 9F, 9F, 7F, 0, false);

        chest = new AdvancedModelBox(this, "chest");
        chest.setPos(0, 4, -3);
        body.addChild(chest);
        chest.setTextureOffset(0, 0)
            .addBox(-6.5F, -8, -11, 13F, 11F, 11F, 0, false);

        head = new AdvancedModelBox(this, "head");
        head.setPos(0, -8, -11);
        chest.addChild(head);
        head.setTextureOffset(22, 48)
            .addBox(-3, -5, -4, 6F, 7F, 7F, 0, false);
        head.setTextureOffset(38, 0)
            .addBox(-3, -6, -4, 6F, 1F, 7F, 0, false);
        head.setTextureOffset(0, 40)
            .addBox(-3, -8, -5, 6F, 4F, 8F, 0, false);

        foreheadDK = new AdvancedModelBox(this, "forehead_dk");
        foreheadDK.setPos(0, -6, -2);
        foreheadDK.rotateAngleY = rad(12.5F);
        head.addChild(foreheadDK);
        foreheadDK.setTextureOffset(0, 56)
            .addBox(0, -6, -4, 0F, 6F, 10F, 0, false);

        mouth = new AdvancedModelBox(this, "mouth");
        mouth.setPos(0, 0, -1);
        head.addChild(mouth);
        mouth.setTextureOffset(49, 9)
            .addBox(-2, -2, -5, 4F, 5F, 4F, 0, false);

        leftArm = new AdvancedModelBox(this, "left_arm");
        leftArm.setPos(6, -6.5F, -9.5F);
        chest.addChild(leftArm);
        leftArm.setTextureOffset(33, 23)
            .addBox(-3, -2.5F, -2.5F, 6F, 19F, 5F, 0, false);

        rightArm = new AdvancedModelBox(this, "right_arm");
        rightArm.setPos(-6, -6.5F, -9.5F);
        chest.addChild(rightArm);
        rightArm.setTextureOffset(33, 23)
            .addBox(-3, -2.5F, -2.5F, 6F, 19F, 5F, 0, true);

        leftLeg = new AdvancedModelBox(this, "left_leg");
        leftLeg.setPos(3, 4.5F, 2.5F);
        body.addChild(leftLeg);
        leftLeg.setTextureOffset(49, 48)
            .addBox(-2.5F, 0.5F, -2.5F, 5F, 9F, 5F, 0, false);

        rightLeg = new AdvancedModelBox(this, "right_leg");
        rightLeg.setPos(-3, 4.5F, 2.5F);
        body.addChild(rightLeg);
        rightLeg.setTextureOffset(49, 48)
            .addBox(-2.5F, 0.5F, -2.5F, 5F, 9F, 5F, 0, true);

        head.setShouldScaleChildren(true);
        updateDefaultPose();
    }

    @Override
    public void prepareMobModel(EntityGorilla gorilla, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        EntityGorilla gorilla = (EntityGorilla) entity;
        if (gorilla.isChild()) head.setScale(1.35F, 1.35F, 1.35F);
        root.render(scale);
        if (gorilla.isChild()) head.setScale(1, 1, 1);
    }

    @Override
    public void setupAnim(EntityGorilla gorilla, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        animate(gorilla);

        float walkSpeed = 0.7F;
        float walkDegree = 0.5F;
        float eatSpeed = 0.8F;
        float eatDegree = 0.3F;
        float sit = gorilla.prevSitProgress + (gorilla.sitProgress - gorilla.prevSitProgress) * partialTick;
        float stand = gorilla.prevStandProgress + (gorilla.standProgress - gorilla.prevStandProgress) * partialTick;
        boolean mountedBaby = gorilla.ridingEntity instanceof EntityGorilla && gorilla.isChild();
        float ride = mountedBaby ? 5 : 0;
        float locomotionAmount = mountedLocomotionAmount(mountedBaby, limbSwingAmount);

        ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1, head);
        progressRotationPrev(leftArm, ride, rad(-20), rad(-20), rad(-40), 5);
        progressRotationPrev(rightArm, ride, rad(-20), rad(20), rad(40), 5);
        progressRotationPrev(leftLeg, ride, rad(-20), 0, rad(-80), 5);
        progressRotationPrev(rightLeg, ride, rad(-20), 0, rad(80), 5);
        progressRotationPrev(head, ride, rad(15), 0, 0, 5);
        progressRotationPrev(body, ride, rad(-10), 0, 0, 5);
        progressPositionPrev(body, ride, 0, 5, 3, 5);

        progressRotationPrev(body, sit, rad(-80), 0, 0, 10);
        progressRotationPrev(rightLeg, sit, rad(-10), rad(-30), rad(30), 10);
        progressRotationPrev(leftLeg, sit, rad(-10), rad(30), rad(-30), 10);
        progressRotationPrev(head, sit, rad(80), 0, 0, 10);
        progressRotationPrev(leftArm, sit, rad(20), 0, 0, 10);
        progressRotationPrev(rightArm, sit, rad(20), 0, 0, 10);
        progressPositionPrev(body, sit, 0, 8, 0, 10);
        progressPositionPrev(chest, sit, 0, -0.5F, 1.5F, 10);
        progressPositionPrev(head, sit, 0, 4, -2, 10);
        progressPositionPrev(leftArm, sit, 0, 0, 2, 10);
        progressPositionPrev(rightArm, sit, 0, 0, 2, 10);

        progressRotationPrev(body, stand, rad(-80), 0, 0, 10);
        progressRotationPrev(rightLeg, stand, rad(80), 0, 0, 10);
        progressRotationPrev(leftLeg, stand, rad(80), 0, 0, 10);
        progressRotationPrev(head, stand, rad(80), 0, 0, 10);
        progressRotationPrev(leftArm, stand, rad(80), 0, 0, 10);
        progressRotationPrev(rightArm, stand, rad(80), 0, 0, 10);
        progressPositionPrev(body, stand, 0, 1, 0, 10);
        progressPositionPrev(rightLeg, stand, -1, -3, 1.2F, 10);
        progressPositionPrev(leftLeg, stand, 1, -3, 1.2F, 10);
        progressPositionPrev(leftArm, stand, 2, 1, 0, 10);
        progressPositionPrev(rightArm, stand, -2, 1, 0, 10);
        progressPositionPrev(head, stand, 0, 4, -2, 10);

        walk(leftLeg, walkSpeed, walkDegree * 1.2F, true, 0, 0, limbSwing, locomotionAmount);
        walk(rightLeg, walkSpeed, walkDegree * 1.2F, false, 0, 0, limbSwing, locomotionAmount);
        walk(leftArm, walkSpeed, walkDegree * 1.2F, false, 0, 0, limbSwing, locomotionAmount);
        walk(rightArm, walkSpeed, walkDegree * 1.2F, true, 0, 0, limbSwing, locomotionAmount);
        flap(body, walkSpeed, walkDegree * 0.2F, true, 1, 0, limbSwing, locomotionAmount);
        if (gorilla.isEating()) {
            walk(rightArm, eatSpeed, eatDegree, false, 1, -0.3F, ageInTicks, 1);
            walk(leftArm, eatSpeed, eatDegree, false, 1, -0.3F, ageInTicks, 1);
            walk(chest, eatSpeed, eatDegree * 0.1F, false, 2, 0.3F, ageInTicks, 1);
            walk(head, eatSpeed, eatDegree * 0.3F, true, 1, 0.3F, ageInTicks, 1);
        }
        Integer lastTraceTick = LAST_TRACE_TICKS.get(gorilla.getEntityId());
        if (gorilla.isTraceGorilla() && gorilla.ticksExisted <= 1_200
            && (lastTraceTick == null || lastTraceTick != gorilla.ticksExisted)) {
            LAST_TRACE_TICKS.put(gorilla.getEntityId(), gorilla.ticksExisted);
            MobRewind.LOG.info(
                "[GORILLATRACE17] MODEL id={} name={} tick={} input=(limb={}/{},applied={},age={},head={}/{}) ride={} child={} pose=(sit={}/{},stand={}/{}) entityLimb=({},{},{}) arms=({},{},{};{},{},{})",
                gorilla.getEntityId(),
                gorilla.getCustomNameTag(),
                gorilla.ticksExisted,
                limbSwing,
                limbSwingAmount,
                locomotionAmount,
                ageInTicks,
                netHeadYaw,
                headPitch,
                gorilla.ridingEntity == null ? -1 : gorilla.ridingEntity.getEntityId(),
                gorilla.isChild(),
                gorilla.prevSitProgress,
                gorilla.sitProgress,
                gorilla.prevStandProgress,
                gorilla.standProgress,
                gorilla.prevLimbSwingAmount,
                gorilla.limbSwingAmount,
                gorilla.limbSwing,
                leftArm.rotateAngleX,
                leftArm.rotateAngleY,
                leftArm.rotateAngleZ,
                rightArm.rotateAngleX,
                rightArm.rotateAngleY,
                rightArm.rotateAngleZ);
        }
    }

    static float mountedLocomotionAmount(boolean mountedBaby, float limbSwingAmount) {
        // The legacy client derives passenger movement from packet interpolation, then RendererLivingEntity triples
        // the limb phase for every child. Applying that synthetic walk cycle on top of Gorilla's gripping pose makes
        // a mounted baby's arms whip back and forth while its parent moves.
        return mountedBaby ? 0 : limbSwingAmount;
    }

    private void animate(EntityGorilla gorilla) {
        animator.update(gorilla);

        animator.setAnimation(EntityGorilla.ANIMATION_BREAKBLOCK_R);
        animator.startKeyframe(7);
        animator.rotate(chest, 0, rad(-10), 0);
        animator.rotate(head, 0, 0, rad(-10));
        animator.rotate(rightArm, rad(65), rad(-20), 0);
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.rotate(chest, 0, rad(20), 0);
        animator.rotate(rightArm, rad(-80), rad(-30), 0);
        animator.endKeyframe();
        animator.resetKeyframe(6);

        animator.setAnimation(EntityGorilla.ANIMATION_BREAKBLOCK_L);
        animator.startKeyframe(7);
        animator.rotate(chest, 0, rad(10), 0);
        animator.rotate(head, 0, 0, rad(10));
        animator.rotate(leftArm, rad(65), rad(20), 0);
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.rotate(chest, 0, rad(-20), 0);
        animator.rotate(leftArm, rad(-80), rad(30), 0);
        animator.endKeyframe();
        animator.resetKeyframe(6);

        animator.setAnimation(EntityGorilla.ANIMATION_POUNDCHEST);
        animator.startKeyframe(5);
        animator.rotate(rightArm, rad(-60), 0, rad(20));
        animator.rotate(leftArm, rad(-60), 0, rad(-20));
        animator.endKeyframe();
        poundKeyframe(true, true);
        poundKeyframe(false, true);
        poundKeyframe(true, false);
        poundKeyframe(false, true);
        poundKeyframe(true, true);
        poundKeyframe(false, true);
        animator.resetKeyframe(5);

        animator.setAnimation(EntityGorilla.ANIMATION_ATTACK);
        animator.startKeyframe(7);
        animator.rotate(leftArm, rad(65), rad(10), 0);
        animator.rotate(rightArm, rad(65), rad(-10), 0);
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.rotate(leftArm, rad(-90), rad(30), 0);
        animator.rotate(rightArm, rad(-90), rad(-30), 0);
        animator.endKeyframe();
        animator.resetKeyframe(6);
    }

    private void poundKeyframe(boolean right, boolean rotateChest) {
        animator.startKeyframe(5);
        animator.move(right ? rightArm : leftArm, 0, 5, 0);
        animator.rotate(head, 0, rad(right ? 10 : -10), 0);
        if (rotateChest) animator.rotate(chest, 0, 0, rad(right ? 10 : -10));
        animator.rotate(rightArm, rad(-60), 0, rad(right ? -80 : 20));
        animator.rotate(leftArm, rad(-60), 0, rad(right ? -40 : 60));
        animator.endKeyframe();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.<BasicModelPart>singletonList(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays.asList(root, body, chest, head, foreheadDK, mouth, leftArm, rightArm, leftLeg, rightLeg);
    }

    private static float rad(float degrees) {
        return degrees * (float) Math.PI / 180;
    }
}
