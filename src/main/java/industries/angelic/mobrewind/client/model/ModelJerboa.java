/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityJerboa;

/** Alex's Mobs' jerboa model: it bounds on its hind legs, begs, and sleeps curled up. */
public class ModelJerboa extends AdvancedEntityModel<EntityJerboa> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox leftEar;
    private final AdvancedModelBox rightEar;
    private final AdvancedModelBox leftArm;
    private final AdvancedModelBox rightArm;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox legs;
    private final AdvancedModelBox feet;

    public ModelJerboa() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -7.0F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 19)
            .addBox(-2.5F, -2.0F, -4.0F, 5.0F, 4.0F, 8.0F, 0.0F, false);
        leftEar = new AdvancedModelBox(this, "leftEar");
        leftEar.setRotationPoint(2.0F, -1.0F, -2.0F);
        body.addChild(leftEar);
        setRotationAngle(leftEar, -0.6981F, -0.6545F, 1.0036F);
        leftEar.setTextureOffset(0, 0)
            .addBox(-2.0F, -5.0F, 0.0F, 4.0F, 5.0F, 0.0F, 0.0F, false);
        rightEar = new AdvancedModelBox(this, "rightEar");
        rightEar.setRotationPoint(-2.0F, -1.0F, -2.0F);
        body.addChild(rightEar);
        setRotationAngle(rightEar, -0.6981F, 0.6545F, -1.0036F);
        rightEar.setTextureOffset(0, 0)
            .addBox(-2.0F, -5.0F, 0.0F, 4.0F, 5.0F, 0.0F, 0.0F, true);
        leftArm = new AdvancedModelBox(this, "leftArm");
        leftArm.setRotationPoint(1.0F, 2.0F, -2.0F);
        body.addChild(leftArm);
        setRotationAngle(leftArm, 1.309F, 0.0F, 0.0F);
        leftArm.setTextureOffset(0, 6)
            .addBox(-0.5F, 0.0F, 0.0F, 1.0F, 2.0F, 0.0F, 0.0F, false);
        rightArm = new AdvancedModelBox(this, "rightArm");
        rightArm.setRotationPoint(-1.0F, 2.0F, -2.0F);
        body.addChild(rightArm);
        setRotationAngle(rightArm, 1.309F, 0.0F, 0.0F);
        rightArm.setTextureOffset(0, 6)
            .addBox(-0.5F, 0.0F, 0.0F, 1.0F, 2.0F, 0.0F, 0.0F, true);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, 1.0F, 4.0F);
        body.addChild(tail);
        setRotationAngle(tail, -0.3491F, 0.0F, 0.0F);
        tail.setTextureOffset(0, 0)
            .addBox(-1.5F, -6.0F, 0.0F, 3.0F, 6.0F, 12.0F, 0.0F, false);
        legs = new AdvancedModelBox(this, "legs");
        legs.setRotationPoint(0.0F, 1.9F, 2.8F);
        body.addChild(legs);
        setRotationAngle(legs, 0.5236F, 0.0F, 0.0F);
        legs.setTextureOffset(19, 0)
            .addBox(-2.0F, 0.0F, -5.0F, 4.0F, 3.0F, 5.0F, 0.0F, false);
        feet = new AdvancedModelBox(this, "feet");
        feet.setRotationPoint(0.0F, 3.0F, -5.0F);
        legs.addChild(feet);
        setRotationAngle(feet, -0.5236F, 0.0F, 0.0F);
        feet.setTextureOffset(19, 9)
            .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 0.0F, 2.0F, 0.0F, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, leftEar, rightEar, leftArm, rightArm, tail, legs, feet);
    }

    @Override
    public void setupAnim(EntityJerboa entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float partialTicks = ageInTicks - (float) entity.ticksExisted;
        float idleSpeed = 0.1F;
        float idleDegree = 0.2F;
        float sleepProgress = entity.prevSleepProgress
            + (entity.sleepProgress - entity.prevSleepProgress) * partialTicks;
        float reboundProgress = entity.prevReboundProgress
            + (entity.reboundProgress - entity.prevReboundProgress) * partialTicks;
        float jumpProgress = Math.max(
            0.0F,
            entity.prevJumpProgress + (entity.jumpProgress - entity.prevJumpProgress) * partialTicks - reboundProgress);
        float begProgress = entity.prevBegProgress + (entity.begProgress - entity.prevBegProgress) * partialTicks;
        walk(leftArm, idleSpeed, idleDegree, true, 2.0F, 0.3F, ageInTicks, 1.0F);
        walk(rightArm, idleSpeed, idleDegree, true, 2.0F, 0.3F, ageInTicks, 1.0F);
        walk(tail, idleSpeed, idleDegree * 0.5F, true, 1.0F, -0.05F, ageInTicks, 1.0F);
        walk(leftEar, idleSpeed, idleDegree * 0.5F, false, 0.0F, 0.0F, ageInTicks, 1.0F);
        walk(rightEar, idleSpeed, idleDegree * 0.5F, false, 0.0F, 0.0F, ageInTicks, 1.0F);
        progressRotationPrev(legs, jumpProgress, rad(65.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(body, jumpProgress, rad(-5.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, jumpProgress, rad(-20.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(body, jumpProgress, 0.0F, -2.0F, 0.0F, 5.0F);
        progressRotationPrev(legs, reboundProgress, rad(-30.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(body, reboundProgress, rad(20.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, reboundProgress, rad(35.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftEar, reboundProgress, 0.0F, rad(35.0), 0.0F, 5.0F);
        progressRotationPrev(rightEar, reboundProgress, 0.0F, rad(-35.0), 0.0F, 5.0F);
        progressPositionPrev(body, reboundProgress, 0.0F, -1.0F, 0.0F, 5.0F);
        progressPositionPrev(body, sleepProgress, 0.0F, 5.0F, 0.0F, 5.0F);
        progressPositionPrev(legs, sleepProgress, 0.0F, -2.2F, 0.0F, 5.0F);
        progressRotationPrev(legs, sleepProgress, rad(-30.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, sleepProgress, rad(50.0), 0.0F, rad(90.0), 5.0F);
        progressRotationPrev(leftEar, sleepProgress, 0.0F, rad(35.0), 0.0F, 5.0F);
        progressRotationPrev(rightEar, sleepProgress, 0.0F, rad(-35.0), 0.0F, 5.0F);
        progressRotationPrev(leftArm, begProgress, rad(-15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightArm, begProgress, rad(-15.0), 0.0F, 0.0F, 5.0F);
        if (begProgress > 0.0F) {
            float f = body.rotateAngleX;
            walk(body, 0.7F, 0.1F, false, 2.0F, -0.7F, ageInTicks, begProgress * 0.2F);
            float f1 = body.rotateAngleX - f;
            legs.rotateAngleX -= f1;
            tail.rotateAngleX -= f1;
            legs.rotationPointY += f1 * 3.0F;
            walk(rightArm, 0.7F, 1.2F, false, 0.0F, -1.0F, ageInTicks, begProgress * 0.2F);
            flap(rightArm, 0.7F, 0.25F, false, -1.0F, 0.2F, ageInTicks, begProgress * 0.2F);
            walk(leftArm, 0.7F, 1.2F, false, 0.0F, -1.0F, ageInTicks, begProgress * 0.2F);
            flap(leftArm, 0.7F, 0.25F, true, -1.0F, 0.2F, ageInTicks, begProgress * 0.2F);
        }

        float headY = netHeadYaw * 0.35F * ((float) Math.PI / 180F);
        float headZ = headPitch * 0.65F * ((float) Math.PI / 180F);
        if (Math.max(sleepProgress, begProgress) == 0.0F) {
            body.rotateAngleY += headY;
            legs.rotateAngleY -= headY * 0.6F;
            body.rotateAngleX += headZ;
            legs.rotateAngleX -= headZ;
            tail.rotateAngleX -= headZ * 1.2F;
            if (headPitch > 0.0F) {
                body.rotationPointY += Math.abs(headPitch) * 0.015F;
                legs.rotationPointZ -= Math.abs(headPitch) * 0.02F;
            } else {
                legs.rotationPointY -= Math.abs(headPitch) * 0.0225F;
                legs.rotationPointZ -= Math.abs(headPitch) * 0.015F;
            }
        }

    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityJerboa) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                float f = 1.75F;
                GL11.glScalef(0.65F, 0.65F, 0.65F);
                GL11.glTranslatef(0.0F, 0.815F, 0.125F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
            if (isChild) {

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
