/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.common.entity.EntityHummingbird;

public final class ModelHummingbird extends AdvancedEntityModel<EntityHummingbird> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox head;
    public final AdvancedModelBox leftWing;
    public final AdvancedModelBox leftWingPlane;
    public final AdvancedModelBox rightWing;
    public final AdvancedModelBox rightWingPlane;
    public final AdvancedModelBox tail;
    public final AdvancedModelBox leftLeg;
    public final AdvancedModelBox rightLeg;
    private float partialTick;
    private int lastTraceEntity = -1;
    private int lastTraceTick = -1;

    public ModelHummingbird() {
        textureWidth = 32;
        textureHeight = 32;
        root = box("root", 0, 24, 0);
        body = box("body", 0, -0.5F, -0.5F);
        root.addChild(body);
        setRotation(body, 0.2618F, 0, 0);
        body.setTextureOffset(0, 6)
            .addBox(-1.5F, -4.7F, -1.4F, 3, 5, 3, 0, false);

        head = box("head", 0, -4.4F, 0.6F);
        body.addChild(head);
        setRotation(head, -0.2182F, 0, 0);
        head.setTextureOffset(10, 12)
            .addBox(-1.5F, -3.1F, -2.1F, 3, 3, 3, 0.1F, false);
        head.setTextureOffset(12, 0)
            .addBox(-0.5F, -2.1F, -5.2F, 1, 1, 3, 0, false);

        leftWing = box("left_wing", 1.5F, -4.5F, 0.5F);
        body.addChild(leftWing);
        leftWingPlane = box("left_wing_plane", -0.3F, 0, -1);
        leftWing.addChild(leftWingPlane);
        setRotation(leftWingPlane, 0, 0, -0.0873F);
        leftWingPlane.setTextureOffset(0, 15)
            .addBox(0, 0, -0.1F, 1, 5, 2, 0, false);

        rightWing = box("right_wing", -1.5F, -4.5F, 0.5F);
        body.addChild(rightWing);
        rightWingPlane = box("right_wing_plane", 0.3F, 0, -1);
        rightWing.addChild(rightWingPlane);
        setRotation(rightWingPlane, 0, 0, 0.0873F);
        rightWingPlane.setTextureOffset(0, 15)
            .addBox(-1, 0, -0.1F, 1, 5, 2, 0, true);

        tail = box("tail", 0, -0.1F, 1.5F);
        body.addChild(tail);
        setRotation(tail, -0.48F, 0, 0);
        tail.setTextureOffset(0, 0)
            .addBox(-1.5F, 0, 0, 3, 0, 5, 0, false);

        leftLeg = box("left_leg", 0.9F, -0.7F, -1.1F);
        body.addChild(leftLeg);
        setRotation(leftLeg, -0.2618F, 0, 0);
        leftLeg.setTextureOffset(0, 0)
            .addBox(-0.5F, 0, -1, 1, 1, 1, 0, false);

        rightLeg = box("right_leg", -0.9F, -0.7F, -1.1F);
        body.addChild(rightLeg);
        setRotation(rightLeg, -0.2618F, 0, 0);
        rightLeg.setTextureOffset(0, 0)
            .addBox(-0.5F, 0, -1, 1, 1, 1, 0, true);
        head.setShouldScaleChildren(true);
        updateDefaultPose();
    }

    @Override
    public void prepareMobModel(EntityHummingbird bird, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        if (((EntityHummingbird) entity).isChild()) {
            head.setScale(1.75F, 1.75F, 1.75F);
            GL11.glPushMatrix();
            GL11.glScalef(0.35F, 0.35F, 0.35F);
            GL11.glTranslatef(0, 2.75F, 0.125F);
            root.render(scale);
            GL11.glPopMatrix();
            head.setScale(1, 1, 1);
        } else root.render(scale);
    }

    @Override
    public void setupAnim(EntityHummingbird bird, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float flyProgress = lerp(partialTick, bird.prevFlyProgress, bird.flyProgress);
        float movingProgress = lerp(partialTick, bird.prevMovingProgress, bird.movingProgress);
        float sipProgress = lerp(partialTick, bird.prevSipProgress, bird.sipProgress);
        progressRotationPrev(body, flyProgress, rad(30), 0, 0, 5);
        progressRotationPrev(head, flyProgress, rad(-30), 0, 0, 5);
        progressRotationPrev(leftWing, flyProgress, rad(15), rad(55), rad(-100), 5);
        progressRotationPrev(rightWing, flyProgress, rad(15), rad(-55), rad(100), 5);
        progressRotationPrev(tail, flyProgress, rad(-45), 0, 0, 5);
        progressRotationPrev(leftLeg, flyProgress, rad(-45), 0, 0, 5);
        progressRotationPrev(rightLeg, flyProgress, rad(-45), 0, 0, 5);
        progressPositionPrev(leftWing, flyProgress, 0, 1, 0, 5);
        progressPositionPrev(rightWing, flyProgress, 0, 1, 0, 5);
        progressPositionPrev(leftLeg, flyProgress, 0, -0.4F, 0, 5);
        progressPositionPrev(rightLeg, flyProgress, 0, -0.4F, 0, 5);
        progressPositionPrev(head, flyProgress, 0, -0.5F, -1, 5);
        if (flyProgress > 0) {
            progressRotationPrev(body, movingProgress, rad(25), 0, 0, 5);
            progressRotationPrev(head, movingProgress, rad(-25), 0, 0, 5);
            progressRotationPrev(leftWing, movingProgress, rad(20), 0, 0, 5);
            progressRotationPrev(rightWing, movingProgress, rad(20), 0, 0, 5);
        }
        progressPositionPrev(body, sipProgress, 0, -1, 3, 5);
        progressRotationPrev(head, sipProgress, rad(60), 0, 0, 5);
        if (bird.isFlying()) animateFlight(ageInTicks);
        if ("FeederTrace".equals(bird.getCustomNameTag())
            && (lastTraceEntity != bird.getEntityId() || lastTraceTick != bird.ticksExisted)) {
            lastTraceEntity = bird.getEntityId();
            lastTraceTick = bird.ticksExisted;
            MobRewind.LOG.info(
                "[HBTRACE17] MODEL tick={} flyProgress={} movingProgress={} sipProgress={} bodyX={} bodyY={} bodyZ={} headX={}",
                bird.ticksExisted,
                flyProgress,
                movingProgress,
                sipProgress,
                body.rotateAngleX,
                body.rotationPointY,
                body.rotationPointZ,
                head.rotateAngleX);
        }
        if (flyProgress > 0) WingClearance.apply(bird, ageInTicks, .75F, leftWing, rightWing);
    }

    private void animateFlight(float ageInTicks) {
        float speed = 1;
        float degree = 0.8F;
        flap(leftWing, speed * 2.3F, degree * 2.3F, false, 0, 0, ageInTicks, 1);
        walk(leftWing, speed * 2.3F, degree, false, 0, -0.4F, ageInTicks, 1);
        flap(rightWing, speed * 2.3F, degree * 2.3F, true, 0, 0, ageInTicks, 1);
        walk(rightWing, speed * 2.3F, degree, false, 0, -0.4F, ageInTicks, 1);
        bob(leftLeg, speed * 0.3F, degree * -0.2F, false, ageInTicks, 1);
        bob(rightLeg, speed * 0.3F, degree * -0.2F, false, ageInTicks, 1);
        walk(body, speed * 0.3F, degree * 0.05F, false, 0, 0.1F, ageInTicks, 1);
        walk(tail, speed * 0.3F, degree * 0.1F, false, 1, 0.1F, ageInTicks, 1);
        walk(head, speed * 0.3F, degree * 0.05F, true, 2, 0.1F, ageInTicks, 1);
        bob(body, speed * 0.3F, degree * 0.3F, true, ageInTicks, 1);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scaleFactor, Entity entity) {
        setupAnim((EntityHummingbird) entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.<BasicModelPart>singletonList(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays
            .asList(root, body, head, leftWing, leftWingPlane, rightWing, rightWingPlane, tail, leftLeg, rightLeg);
    }

    private AdvancedModelBox box(String name, float x, float y, float z) {
        AdvancedModelBox box = new AdvancedModelBox(this, name);
        box.setRotationPoint(x, y, z);
        return box;
    }

    private static void setRotation(AdvancedModelBox box, float x, float y, float z) {
        box.rotateAngleX = x;
        box.rotateAngleY = y;
        box.rotateAngleZ = z;
    }

    private static float rad(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    private static float lerp(float amount, float previous, float current) {
        return previous + amount * (current - previous);
    }
}
