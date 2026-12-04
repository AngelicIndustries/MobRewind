/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityRhinoceros;

/** Alex's Mobs' rhinoceros model: it flicks its ears, grazes, flings and slashes with its horn. */
public class ModelRhinoceros extends AdvancedEntityModel<EntityRhinoceros> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox leftLeg;
    private final AdvancedModelBox rightLeg;
    private final AdvancedModelBox chest;
    private final AdvancedModelBox head;
    private final AdvancedModelBox horns;
    private final AdvancedModelBox leftEar;
    private final AdvancedModelBox rightEar;
    private final AdvancedModelBox leftArm;
    private final AdvancedModelBox rightArm;
    private final ModelAnimator animator;

    public ModelRhinoceros() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -19.0F, 4.0F);
        root.addChild(body);
        body.setTextureOffset(0, 44)
            .addBox(-9.0F, -10.0F, -6.0F, 18.0F, 20.0F, 21.0F, 0.0F, false);
        leftLeg = new AdvancedModelBox(this, "leftLeg");
        leftLeg.setRotationPoint(6.0F, 9.0F, 12.0F);
        body.addChild(leftLeg);
        leftLeg.setTextureOffset(70, 77)
            .addBox(-4.0F, -1.0F, -4.0F, 8.0F, 11.0F, 9.0F, 0.0F, false);
        rightLeg = new AdvancedModelBox(this, "rightLeg");
        rightLeg.setRotationPoint(-6.0F, 9.0F, 12.0F);
        body.addChild(rightLeg);
        rightLeg.setTextureOffset(70, 77)
            .addBox(-4.0F, -1.0F, -4.0F, 8.0F, 11.0F, 9.0F, 0.0F, true);
        chest = new AdvancedModelBox(this, "chest");
        chest.setRotationPoint(0.0F, -4.0F, -10.0F);
        body.addChild(chest);
        chest.setTextureOffset(0, 0)
            .addBox(-11.0F, -10.0F, -14.0F, 22.0F, 23.0F, 20.0F, 0.0F, false);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, 3.0F, -14.0F);
        chest.addChild(head);
        setRotationAngle(head, 0.3927F, 0.0F, 0.0F);
        head.setTextureOffset(76, 35)
            .addBox(-6.0F, -6.0F, -8.0F, 12.0F, 14.0F, 9.0F, 0.0F, false);
        head.setTextureOffset(65, 0)
            .addBox(-4.0F, 0.0F, -18.0F, 8.0F, 8.0F, 10.0F, 0.0F, false);
        horns = new AdvancedModelBox(this, "horns");
        horns.setRotationPoint(0.0F, 0.0F, 0.0F);
        head.addChild(horns);
        horns.setTextureOffset(0, 0)
            .addBox(-2.0F, -12.0F, -18.0F, 4.0F, 12.0F, 5.0F, 0.0F, false);
        horns.setTextureOffset(0, 44)
            .addBox(-2.0F, -4.0F, -13.0F, 4.0F, 4.0F, 4.0F, 0.0F, false);
        leftEar = new AdvancedModelBox(this, "leftEar");
        leftEar.setRotationPoint(6.0F, -5.0F, -4.0F);
        head.addChild(leftEar);
        setRotationAngle(leftEar, -0.2443F, -0.2443F, 0.7679F);
        leftEar.setTextureOffset(0, 53)
            .addBox(-1.0F, -5.0F, 0.0F, 3.0F, 6.0F, 1.0F, 0.0F, false);
        rightEar = new AdvancedModelBox(this, "rightEar");
        rightEar.setRotationPoint(-6.0F, -5.0F, -4.0F);
        head.addChild(rightEar);
        setRotationAngle(rightEar, -0.2443F, 0.2443F, -0.7679F);
        rightEar.setTextureOffset(0, 53)
            .addBox(-2.0F, -5.0F, 0.0F, 3.0F, 6.0F, 1.0F, 0.0F, true);
        leftArm = new AdvancedModelBox(this, "leftArm");
        leftArm.setRotationPoint(7.3F, 11.0F, -8.0F);
        chest.addChild(leftArm);
        leftArm.setTextureOffset(79, 59)
            .addBox(-4.0F, 2.0F, -4.0F, 7.0F, 10.0F, 7.0F, 0.0F, false);
        rightArm = new AdvancedModelBox(this, "rightArm");
        rightArm.setRotationPoint(-7.3F, 11.0F, -8.0F);
        chest.addChild(rightArm);
        rightArm.setTextureOffset(79, 59)
            .addBox(-3.0F, 2.0F, -4.0F, 7.0F, 10.0F, 7.0F, 0.0F, true);
        updateDefaultPose();
        animator = ModelAnimator.create();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList
            .of(root, body, head, chest, leftArm, leftEar, leftLeg, rightArm, rightEar, rightLeg, horns);
    }

    @Override
    public void setupAnim(EntityRhinoceros entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        animate(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float walkSpeed = 0.7F;
        float walkDegree = 0.6F;
        float idleSpeed = 0.1F;
        float idleDegree = 0.1F;
        walk(leftArm, walkSpeed, walkDegree * 1.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(rightArm, walkSpeed, walkDegree * 1.2F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(leftLeg, walkSpeed, walkDegree * 1.2F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(rightLeg, walkSpeed, walkDegree * 1.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        bob(body, walkSpeed, walkDegree * 2.0F, true, limbSwing, limbSwingAmount);
        bob(head, walkSpeed, walkDegree * 2.0F, true, limbSwing, limbSwingAmount);
        walk(head, idleSpeed, idleDegree * 0.5F, false, 0.0F, 0.05F, ageInTicks, 1.0F);
        flap(leftEar, idleSpeed, idleDegree, false, -1.0F, 0.0F, ageInTicks, 1.0F);
        walk(rightEar, idleSpeed, idleDegree, false, -1.0F, 0.0F, ageInTicks, 1.0F);
        head.rotateAngleY += ModelLookAngles.yaw(netHeadYaw) * 0.8F * ((float) Math.PI / 180F);
        head.rotateAngleX += headPitch * ((float) Math.PI / 180F);
    }

    private void animate(IAnimatedEntity entity, float f, float f1, float f2, float f3, float f4) {
        resetToDefaultPose();
        animator.update(entity);
        animator.setAnimation(EntityRhinoceros.ANIMATION_FLICK_EARS);
        animator.startKeyframe(2);
        animator.rotate(head, 0.0F, 0.0F, rad(10.0));
        animator.rotate(rightEar, 0.0F, rad(25.0), rad(40.0));
        animator.rotate(leftEar, 0.0F, rad(-25.0), rad(-40.0));
        animator.endKeyframe();
        animator.startKeyframe(2);
        animator.rotate(head, 0.0F, 0.0F, rad(-10.0));
        animator.rotate(rightEar, 0.0F, 0.0F, 0.0F);
        animator.rotate(leftEar, 0.0F, 0.0F, 0.0F);
        animator.endKeyframe();
        animator.startKeyframe(2);
        animator.rotate(head, 0.0F, 0.0F, rad(10.0));
        animator.rotate(rightEar, 0.0F, rad(5.0), rad(-40.0));
        animator.rotate(leftEar, 0.0F, rad(-5.0), rad(40.0));
        animator.endKeyframe();
        animator.startKeyframe(2);
        animator.rotate(head, 0.0F, 0.0F, rad(-10.0));
        animator.rotate(rightEar, 0.0F, rad(25.0), rad(40.0));
        animator.rotate(leftEar, 0.0F, rad(-25.0), rad(-40.0));
        animator.endKeyframe();
        animator.startKeyframe(2);
        animator.rotate(head, 0.0F, 0.0F, rad(10.0));
        animator.rotate(rightEar, 0.0F, 0.0F, 0.0F);
        animator.rotate(leftEar, 0.0F, 0.0F, 0.0F);
        animator.endKeyframe();
        animator.startKeyframe(2);
        animator.rotate(head, 0.0F, 0.0F, 0.0F);
        animator.rotate(rightEar, 0.0F, rad(5.0), rad(-40.0));
        animator.rotate(leftEar, 0.0F, rad(-5.0), rad(40.0));
        animator.endKeyframe();
        animator.resetKeyframe(7);
        animator.setAnimation(EntityRhinoceros.ANIMATION_EAT_GRASS);
        animator.startKeyframe(5);
        eatPose();
        animator.endKeyframe();
        animator.startKeyframe(5);
        eatPose();
        animator.move(head, 0.0F, 1.0F, 1.0F);
        animator.rotate(head, rad(10.0), 0.0F, 0.0F);
        animator.endKeyframe();
        animator.startKeyframe(5);
        eatPose();
        animator.endKeyframe();
        animator.startKeyframe(5);
        eatPose();
        animator.move(head, 0.0F, 1.0F, 1.0F);
        animator.rotate(head, rad(10.0), 0.0F, 0.0F);
        animator.endKeyframe();
        animator.startKeyframe(5);
        eatPose();
        animator.endKeyframe();
        animator.startKeyframe(5);
        eatPose();
        animator.move(head, 0.0F, 1.0F, 1.0F);
        animator.rotate(head, rad(10.0), 0.0F, 0.0F);
        animator.endKeyframe();
        animator.resetKeyframe(5);
        animator.setAnimation(EntityRhinoceros.ANIMATION_FLING);
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 1.0F, -2.0F);
        animator.move(leftArm, 0.0F, -1.0F, 0.0F);
        animator.move(rightArm, 0.0F, -1.0F, 0.0F);
        animator.move(rightLeg, 0.0F, 1.0F, 0.0F);
        animator.move(leftLeg, 0.0F, 1.0F, 0.0F);
        animator.rotate(body, rad(10.0), 0.0F, 0.0F);
        animator.rotate(leftLeg, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(rightLeg, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(head, rad(20.0), 0.0F, 0.0F);
        animator.rotate(rightArm, rad(-50.0), 0.0F, rad(5.0));
        animator.rotate(leftArm, rad(-50.0), 0.0F, rad(-5.0));
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(head, rad(-60.0), 0.0F, 0.0F);
        animator.endKeyframe();
        animator.setStaticKeyframe(2);
        animator.resetKeyframe(5);
        animator.setAnimation(EntityRhinoceros.ANIMATION_SLASH);
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, 5.0F);
        animator.rotate(rightLeg, rad(-30.0), 0.0F, 0.0F);
        animator.rotate(leftLeg, rad(-30.0), 0.0F, 0.0F);
        animator.rotate(rightArm, rad(-30.0), 0.0F, 0.0F);
        animator.rotate(leftArm, rad(-30.0), 0.0F, 0.0F);
        animator.move(head, 0.0F, 0.0F, -4.0F);
        animator.rotate(head, rad(40.0), rad(45.0), rad(70.0));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, -2.0F);
        animator.move(head, 0.0F, 0.0F, -2.0F);
        animator.rotate(head, rad(-20.0), rad(-45.0), rad(-50.0));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(head, 0.0F, 0.0F, -4.0F);
        animator.rotate(head, rad(40.0), rad(-45.0), rad(-70.0));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, -2.0F);
        animator.move(head, 0.0F, 0.0F, -2.0F);
        animator.rotate(head, rad(-20.0), rad(45.0), rad(50.0));
        animator.endKeyframe();
        animator.setStaticKeyframe(5);
        animator.resetKeyframe(5);
    }

    private void eatPose() {
        animator.rotate(body, rad(10.0), 0.0F, 0.0F);
        animator.rotate(rightLeg, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(leftLeg, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(rightArm, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(leftArm, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(head, rad(30.0), 0.0F, 0.0F);
        animator.move(head, 0.0F, -4.0F, -2.0F);
        animator.move(rightLeg, 0.0F, 1.8F, -2.0F);
        animator.move(leftLeg, 0.0F, 1.8F, -2.0F);
        animator.move(rightArm, 0.0F, -3.0F, 0.0F);
        animator.move(leftArm, 0.0F, -3.0F, 0.0F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityRhinoceros) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                float f = 1.35F;
                float feet = 1.3F;
                head.setScale(f, f, f);
                head.setShouldScaleChildren(true);
                horns.showModel = false;
                leftArm.setScale(1.0F, feet, 1.0F);
                rightArm.setScale(1.0F, feet, 1.0F);
                leftLeg.setScale(1.0F, feet, 1.0F);
                rightLeg.setScale(1.0F, feet, 1.0F);
                GL11.glScalef(0.5F, 0.5F, 0.5F);
                GL11.glTranslatef(0.0F, 1.3F, 0.0F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
            if (isChild) {
                head.setScale(1.0F, 1.0F, 1.0F);
                leftArm.setScale(1.0F, 1.0F, 1.0F);
                rightArm.setScale(1.0F, 1.0F, 1.0F);
                leftLeg.setScale(1.0F, 1.0F, 1.0F);
                rightLeg.setScale(1.0F, 1.0F, 1.0F);
                horns.showModel = true;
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
