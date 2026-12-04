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

import industries.angelic.mobrewind.common.entity.EntityTusklin;

/** Alex's Mobs' tusklin model: it ruts, gores, flings and bucks. */
public class ModelTusklin extends AdvancedEntityModel<EntityTusklin> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox leg_left;
    private final AdvancedModelBox leg_right;
    private final AdvancedModelBox torso;
    private final AdvancedModelBox arm_left;
    private final AdvancedModelBox arm_right;
    private final AdvancedModelBox head;
    private final AdvancedModelBox tusk_left;
    private final AdvancedModelBox tusk_right;
    private final AdvancedModelBox ear_left;
    private final AdvancedModelBox earLeft_r1;
    private final AdvancedModelBox ear_right;
    private final AdvancedModelBox earLeft_r2;
    private final ModelAnimator animator;

    public ModelTusklin() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -18.0F, 1.0F);
        root.addChild(body);
        body.setTextureOffset(52, 56)
            .addBox(-8.0F, -7.0F, 0.0F, 16.0F, 15.0F, 15.0F, 0.0F, false);
        leg_left = new AdvancedModelBox(this, "leg_left");
        leg_left.setRotationPoint(6.0F, 8.0F, 13.0F);
        body.addChild(leg_left);
        leg_left.setTextureOffset(58, 0)
            .addBox(-3.0F, -1.0F, -3.0F, 6.0F, 11.0F, 7.0F, 0.0F, false);
        leg_right = new AdvancedModelBox(this, "leg_right");
        leg_right.setRotationPoint(-6.0F, 8.0F, 13.0F);
        body.addChild(leg_right);
        leg_right.setTextureOffset(58, 0)
            .addBox(-3.0F, -1.0F, -3.0F, 6.0F, 11.0F, 7.0F, 0.0F, true);
        torso = new AdvancedModelBox(this, "torso");
        torso.setRotationPoint(0.0F, 0.0F, -1.0F);
        body.addChild(torso);
        torso.setTextureOffset(0, 0)
            .addBox(-9.0F, -11.0F, -20.0F, 18.0F, 20.0F, 21.0F, 0.0F, false);
        torso.setTextureOffset(0, 0)
            .addBox(0.0F, -16.0F, -20.0F, 0.0F, 5.0F, 10.0F, 0.0F, false);
        arm_left = new AdvancedModelBox(this, "arm_left");
        arm_left.setRotationPoint(5.5F, 10.0F, -14.0F);
        torso.addChild(arm_left);
        arm_left.setTextureOffset(0, 71)
            .addBox(-3.0F, -1.0F, -3.0F, 6.0F, 9.0F, 6.0F, 0.0F, false);
        arm_right = new AdvancedModelBox(this, "arm_right");
        arm_right.setRotationPoint(-5.5F, 10.0F, -14.0F);
        torso.addChild(arm_right);
        arm_right.setTextureOffset(0, 71)
            .addBox(-3.0F, -1.0F, -3.0F, 6.0F, 9.0F, 6.0F, 0.0F, true);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -5.0F, -22.0F);
        torso.addChild(head);
        setRotationAngle(head, 0.5236F, 0.0F, 0.0F);
        head.setTextureOffset(0, 42)
            .addBox(-7.0F, -3.0F, -17.0F, 14.0F, 9.0F, 19.0F, 0.0F, false);
        head.setTextureOffset(52, 50)
            .addBox(0.0F, 6.0F, -16.0F, 0.0F, 3.0F, 7.0F, 0.0F, false);
        head.setTextureOffset(0, 42)
            .addBox(0.0F, -10.0F, -5.0F, 0.0F, 7.0F, 7.0F, 0.0F, false);
        tusk_left = new AdvancedModelBox(this, "tusk_left");
        tusk_left.setRotationPoint(8.0F, 2.0F, -13.5F);
        head.addChild(tusk_left);
        tusk_left.setTextureOffset(48, 42)
            .addBox(-1.0F, -11.0F, -1.5F, 2.0F, 11.0F, 3.0F, 0.0F, false);
        tusk_left.setTextureOffset(59, 42)
            .addBox(-1.0F, -11.0F, 1.5F, 2.0F, 3.0F, 4.0F, 0.0F, false);
        tusk_right = new AdvancedModelBox(this, "tusk_right");
        tusk_right.setRotationPoint(-8.0F, 2.0F, -13.5F);
        head.addChild(tusk_right);
        tusk_right.setTextureOffset(48, 42)
            .addBox(-1.0F, -11.0F, -1.5F, 2.0F, 11.0F, 3.0F, 0.0F, true);
        tusk_right.setTextureOffset(59, 42)
            .addBox(-1.0F, -11.0F, 1.5F, 2.0F, 3.0F, 4.0F, 0.0F, true);
        ear_left = new AdvancedModelBox(this, "ear_left");
        ear_left.setRotationPoint(7.0F, 0.0F, -1.0F);
        head.addChild(ear_left);
        setRotationAngle(ear_left, 0.0F, 0.0F, -0.48F);
        earLeft_r1 = new AdvancedModelBox(this, "earLeft_r1");
        earLeft_r1.setRotationPoint(1.0F, 0.0F, 2.0F);
        ear_left.addChild(earLeft_r1);
        setRotationAngle(earLeft_r1, -0.3927F, 0.0F, 0.0F);
        earLeft_r1.setTextureOffset(68, 46)
            .addBox(-1.0F, -1.0F, -3.0F, 1.0F, 5.0F, 4.0F, 0.0F, false);
        ear_right = new AdvancedModelBox(this, "ear_right");
        ear_right.setRotationPoint(-7.0F, 0.0F, -1.0F);
        head.addChild(ear_right);
        setRotationAngle(ear_right, 0.0F, 0.0F, 0.48F);
        earLeft_r2 = new AdvancedModelBox(this, "earLeft_r2");
        earLeft_r2.setRotationPoint(-1.0F, 0.0F, 2.0F);
        ear_right.addChild(earLeft_r2);
        setRotationAngle(earLeft_r2, -0.3927F, 0.0F, 0.0F);
        earLeft_r2.setTextureOffset(68, 46)
            .addBox(0.0F, -1.0F, -3.0F, 1.0F, 5.0F, 4.0F, 0.0F, true);
        updateDefaultPose();
        animator = ModelAnimator.create();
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
            leg_left,
            leg_right,
            torso,
            arm_left,
            arm_right,
            head,
            tusk_left,
            tusk_right,
            earLeft_r1,
            ear_left,
            ear_right,
            earLeft_r2);
    }

    @Override
    public void setupAnim(EntityTusklin entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        animate(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float walkSpeed = 1.0F;
        float walkDegree = 0.8F;
        float idleSpeed = 0.125F;
        float idleDegree = 0.5F;
        if (isChild) {
            head.rotationPointY -= 4.0F;
            head.rotationPointZ += 2.0F;
        }

        walk(head, idleSpeed * 0.4F, idleDegree * 0.2F, true, 1.0F, -0.01F, ageInTicks, 1.0F);
        flap(ear_right, idleSpeed * 0.7F, idleDegree * 0.2F, false, 0.0F, -0.01F, ageInTicks, 1.0F);
        flap(ear_left, idleSpeed * 0.7F, idleDegree * 0.2F, true, 0.0F, -0.01F, ageInTicks, 1.0F);
        walk(leg_left, walkSpeed, walkDegree * 1.85F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(leg_right, walkSpeed, walkDegree * 1.85F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(arm_left, walkSpeed, walkDegree * 1.85F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(arm_right, walkSpeed, walkDegree * 1.85F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        bob(body, walkSpeed, walkDegree * 4.0F, true, limbSwing, limbSwingAmount);
        bob(head, walkSpeed * 0.6F, walkDegree * 2.0F, true, limbSwing, limbSwingAmount);
        bob(ear_right, walkSpeed, walkDegree * -0.75F, true, limbSwing, limbSwingAmount);
        bob(ear_left, walkSpeed, walkDegree * -0.75F, true, limbSwing, limbSwingAmount);
        if (entity.getAnimation() == IAnimatedEntity.NO_ANIMATION) {
            ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1.0F, head);
        }

    }

    private void animate(IAnimatedEntity entity, float f, float f1, float f2, float f3, float f4) {
        animator.update(entity);
        animator.setAnimation(EntityTusklin.ANIMATION_RUT);
        animator.startKeyframe(4);
        animator.move(head, 0.0F, 4.0F, 0.0F);
        animator.rotate(head, rad(30.0), 0.0F, 0.0F);
        animator.rotate(ear_left, 0.0F, 0.0F, rad(-30.0));
        animator.rotate(ear_right, 0.0F, 0.0F, rad(30.0));
        animator.endKeyframe();
        animator.startKeyframe(2);
        animator.move(head, -1.0F, 3.0F, 0.0F);
        animator.rotate(head, rad(40.0), rad(30.0), 0.0F);
        animator.rotate(ear_left, 0.0F, 0.0F, rad(-30.0));
        animator.rotate(ear_right, 0.0F, 0.0F, rad(30.0));
        animator.endKeyframe();
        animator.startKeyframe(4);
        animator.move(head, 1.0F, 3.0F, 0.0F);
        animator.rotate(head, rad(40.0), rad(-30.0), 0.0F);
        animator.rotate(ear_left, 0.0F, 0.0F, rad(-30.0));
        animator.rotate(ear_right, 0.0F, 0.0F, rad(30.0));
        animator.endKeyframe();
        animator.startKeyframe(4);
        animator.move(head, -1.0F, 3.0F, 0.0F);
        animator.rotate(head, rad(40.0), rad(30.0), 0.0F);
        animator.rotate(ear_left, 0.0F, 0.0F, rad(-30.0));
        animator.rotate(ear_right, 0.0F, 0.0F, rad(30.0));
        animator.endKeyframe();
        animator.startKeyframe(4);
        animator.move(head, 1.0F, 3.0F, 0.0F);
        animator.rotate(head, rad(40.0), rad(-30.0), 0.0F);
        animator.rotate(ear_left, 0.0F, 0.0F, rad(-30.0));
        animator.rotate(ear_right, 0.0F, 0.0F, rad(30.0));
        animator.endKeyframe();
        animator.startKeyframe(4);
        animator.move(head, -1.0F, 3.0F, 0.0F);
        animator.rotate(head, rad(40.0), rad(30.0), 0.0F);
        animator.rotate(ear_left, 0.0F, 0.0F, rad(-30.0));
        animator.rotate(ear_right, 0.0F, 0.0F, rad(30.0));
        animator.endKeyframe();
        animator.resetKeyframe(4);
        animator.setAnimation(EntityTusklin.ANIMATION_GORE_L);
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, 5.0F);
        animator.rotate(leg_right, rad(-30.0), 0.0F, 0.0F);
        animator.rotate(leg_left, rad(-30.0), 0.0F, 0.0F);
        animator.rotate(arm_right, rad(-30.0), 0.0F, 0.0F);
        animator.rotate(arm_left, rad(-30.0), 0.0F, 0.0F);
        animator.move(head, 0.0F, 2.0F, -2.0F);
        animator.rotate(head, rad(40.0), rad(-45.0), rad(-90.0));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, -2.0F);
        animator.rotate(head, rad(-20.0), rad(45.0), rad(60.0));
        animator.endKeyframe();
        animator.setStaticKeyframe(5);
        animator.resetKeyframe(5);
        animator.setAnimation(EntityTusklin.ANIMATION_GORE_R);
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, 5.0F);
        animator.rotate(leg_right, rad(-30.0), 0.0F, 0.0F);
        animator.rotate(leg_left, rad(-30.0), 0.0F, 0.0F);
        animator.rotate(arm_right, rad(-30.0), 0.0F, 0.0F);
        animator.rotate(arm_left, rad(-30.0), 0.0F, 0.0F);
        animator.move(head, 0.0F, 2.0F, -2.0F);
        animator.rotate(head, rad(40.0), rad(45.0), rad(90.0));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, -2.0F);
        animator.rotate(head, rad(-20.0), rad(-45.0), rad(-60.0));
        animator.endKeyframe();
        animator.setStaticKeyframe(5);
        animator.resetKeyframe(5);
        animator.setAnimation(EntityTusklin.ANIMATION_FLING);
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 1.0F, -2.0F);
        animator.move(arm_left, 0.0F, -1.0F, 0.0F);
        animator.move(arm_right, 0.0F, -1.0F, 0.0F);
        animator.move(leg_right, 0.0F, 1.0F, 0.0F);
        animator.move(leg_left, 0.0F, 1.0F, 0.0F);
        animator.rotate(body, rad(10.0), 0.0F, 0.0F);
        animator.rotate(leg_left, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(leg_right, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(head, rad(20.0), 0.0F, 0.0F);
        animator.rotate(arm_right, rad(-50.0), 0.0F, rad(20.0));
        animator.rotate(arm_left, rad(-50.0), 0.0F, rad(-20.0));
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(head, rad(-60.0), 0.0F, 0.0F);
        animator.endKeyframe();
        animator.setStaticKeyframe(2);
        animator.resetKeyframe(5);
        animator.setAnimation(EntityTusklin.ANIMATION_BUCK);
        animator.startKeyframe(5);
        animator.move(body, 0.0F, -5.0F, 3.0F);
        animator.move(arm_left, 0.0F, -1.0F, 0.0F);
        animator.move(arm_right, 0.0F, -1.0F, 0.0F);
        animator.rotate(body, rad(-30.0), 0.0F, 0.0F);
        animator.rotate(leg_left, rad(30.0), 0.0F, 0.0F);
        animator.rotate(leg_right, rad(30.0), 0.0F, 0.0F);
        animator.rotate(head, rad(-40.0), 0.0F, 0.0F);
        animator.rotate(arm_right, rad(30.0), 0.0F, rad(-10.0));
        animator.rotate(arm_left, rad(30.0), 0.0F, rad(10.0));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(body, 0.0F, -5.0F, -2.0F);
        animator.move(arm_left, 0.0F, -1.0F, 0.0F);
        animator.move(arm_right, 0.0F, -1.0F, 0.0F);
        animator.rotate(body, rad(20.0), 0.0F, 0.0F);
        animator.rotate(leg_left, rad(-20.0), 0.0F, 0.0F);
        animator.rotate(leg_right, rad(-20.0), 0.0F, 0.0F);
        animator.rotate(head, rad(-60.0), 0.0F, 0.0F);
        animator.rotate(arm_right, rad(-20.0), 0.0F, rad(-10.0));
        animator.rotate(arm_left, rad(-20.0), 0.0F, rad(10.0));
        animator.endKeyframe();
        animator.resetKeyframe(5);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityTusklin) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                float f = 1.6F;
                float f1 = 2.2F;
                float f2 = 1.4F;
                ear_left.setScale(f1, f1, f1);
                ear_right.setScale(f1, f1, f1);
                head.setScale(f, f, f);
                arm_left.setScale(1.0F, f2, 1.0F);
                arm_right.setScale(1.0F, f2, 1.0F);
                leg_left.setScale(1.0F, f2, 1.0F);
                leg_right.setScale(1.0F, f2, 1.0F);
                head.setShouldScaleChildren(true);
                tusk_left.showModel = false;
                tusk_right.showModel = false;
                GL11.glScalef(0.45F, 0.45F, 0.45F);
                GL11.glTranslatef(0.0F, 1.6F, 0.125F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
            if (isChild) {
                head.setScale(1.0F, 1.0F, 1.0F);
                ear_left.setScale(1.0F, 1.0F, 1.0F);
                ear_right.setScale(1.0F, 1.0F, 1.0F);
                arm_left.setScale(1.0F, 1.0F, 1.0F);
                arm_right.setScale(1.0F, 1.0F, 1.0F);
                leg_left.setScale(1.0F, 1.0F, 1.0F);
                leg_right.setScale(1.0F, 1.0F, 1.0F);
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
