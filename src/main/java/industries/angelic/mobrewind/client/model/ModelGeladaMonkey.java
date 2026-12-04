/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityGeladaMonkey;

/** Alex's Mobs' gelada monkey model: it sits, grooms, swipes and beats its chest. */
public class ModelGeladaMonkey extends AdvancedEntityModel<EntityGeladaMonkey> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox torso;
    private final AdvancedModelBox neck;
    private final AdvancedModelBox head;
    private final AdvancedModelBox mouth;
    private final AdvancedModelBox left_arm;
    private final AdvancedModelBox right_arm;
    private final AdvancedModelBox left_leg;
    private final AdvancedModelBox right_leg;
    private final ModelAnimator animator;

    public ModelGeladaMonkey() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -11.0F, 4.0F);
        root.addChild(body);
        body.setTextureOffset(30, 36)
            .addBox(-3.5F, -3.0F, -5.0F, 7.0F, 7.0F, 9.0F, 0.0F, false);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, -1.5F, 3.0F);
        body.addChild(tail);
        setRotationAngle(tail, 0.5672F, 0.0F, 0.0F);
        tail.setTextureOffset(0, 0)
            .addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 20.0F, 0.0F, false);
        torso = new AdvancedModelBox(this, "torso");
        torso.setRotationPoint(0.0F, 0.0F, -4.0F);
        body.addChild(torso);
        torso.setTextureOffset(0, 24)
            .addBox(-4.5F, -5.0F, -9.0F, 9.0F, 10.0F, 10.0F, 0.0F, false);
        torso.setTextureOffset(27, 0)
            .addBox(-4.5F, 5.0F, -9.0F, 9.0F, 3.0F, 10.0F, 0.0F, false);
        neck = new AdvancedModelBox(this, "neck");
        neck.setRotationPoint(0.0F, -0.9F, -8.6F);
        torso.addChild(neck);
        neck.setTextureOffset(39, 24)
            .addBox(-5.0F, -5.0F, -3.0F, 10.0F, 7.0F, 4.0F, 0.0F, false);
        neck.setTextureOffset(50, 67)
            .addBox(-8.0F, -5.0F, -2.0F, 16.0F, 11.0F, 0.0F, 0.0F, false);
        neck.setTextureOffset(25, 60)
            .addBox(-4.0F, -5.0F, -2.4F, 8.0F, 7.0F, 3.0F, 0.0F, false);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -1.0F, -2.0F);
        neck.addChild(head);
        head.setTextureOffset(0, 0)
            .addBox(-2.5F, -2.0F, -2.0F, 5.0F, 4.0F, 3.0F, 0.0F, false);
        mouth = new AdvancedModelBox(this, "mouth");
        mouth.setRotationPoint(0.0F, 1.0F, -1.0F);
        head.addChild(mouth);
        setRotationAngle(mouth, -1.0908F, 0.0F, 0.0F);
        mouth.setTextureOffset(0, 8)
            .addBox(-1.5F, -1.5F, -1.2F, 3.0F, 6.0F, 4.0F, 0.0F, false);
        left_arm = new AdvancedModelBox(this, "left_arm");
        left_arm.setRotationPoint(2.0F, 3.0F, -7.0F);
        torso.addChild(left_arm);
        left_arm.setTextureOffset(11, 45)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F, 0.0F, false);
        right_arm = new AdvancedModelBox(this, "right_arm");
        right_arm.setRotationPoint(-2.0F, 3.0F, -7.0F);
        torso.addChild(right_arm);
        right_arm.setTextureOffset(11, 45)
            .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 8.0F, 2.0F, 0.0F, true);
        left_leg = new AdvancedModelBox(this, "left_leg");
        left_leg.setRotationPoint(2.3F, 5.0F, 2.0F);
        body.addChild(left_leg);
        left_leg.setTextureOffset(0, 45)
            .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 7.0F, 3.0F, 0.0F, false);
        right_leg = new AdvancedModelBox(this, "right_leg");
        right_leg.setRotationPoint(-2.3F, 5.0F, 2.0F);
        body.addChild(right_leg);
        right_leg.setTextureOffset(0, 45)
            .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 7.0F, 3.0F, 0.0F, true);
        updateDefaultPose();
        animator = ModelAnimator.create();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, tail, torso, neck, head, left_arm, left_leg, right_arm, right_leg, mouth);
    }

    @Override
    public void setupAnim(EntityGeladaMonkey entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        animate(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        boolean running = entity.isAggro();
        float runSpeed = 0.7F;
        float runDegree = 0.7F;
        float walkSpeed = 0.9F;
        float walkDegree = 0.6F;
        float idleSpeed = 0.15F;
        float idleDegree = 0.5F;
        float stillProgress = (1.0F - limbSwingAmount) * 5.0F;
        float sitProgress = entity.prevSitProgress
            + (entity.sitProgress - entity.prevSitProgress) * (ageInTicks - (float) entity.ticksExisted);
        progressRotationPrev(tail, stillProgress, rad(-40.0), 0.0F, 0.0F, 5.0F);
        swing(tail, idleSpeed, idleDegree, true, 0.0F, 0.0F, ageInTicks, 1.0F);
        bob(neck, idleSpeed * 0.5F, idleDegree * 0.25F, false, ageInTicks, 1.0F);
        if (running) {
            walk(body, runSpeed, runDegree * 0.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
            walk(tail, runSpeed, runDegree * 0.5F, true, 0.0F, 0.3F, limbSwing, limbSwingAmount);
            walk(neck, runSpeed, runDegree * 0.2F, true, 1.0F, 0.0F, limbSwing, limbSwingAmount);
            walk(right_arm, runSpeed, runDegree * 1.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
            walk(left_arm, runSpeed, runDegree * 1.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
            walk(right_leg, runSpeed, runDegree * 1.2F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
            walk(left_leg, runSpeed, runDegree * 1.2F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
            flap(right_leg, runSpeed, runDegree * 0.2F, true, 0.0F, -0.2F, limbSwing, limbSwingAmount);
            flap(left_leg, runSpeed, runDegree * 0.2F, false, 0.0F, -0.2F, limbSwing, limbSwingAmount);
            bob(body, runSpeed, runDegree * 3.0F, false, limbSwing, limbSwingAmount);
        } else {
            walk(tail, walkSpeed, -walkDegree * 0.2F, true, 1.0F, 0.1F, limbSwing, limbSwingAmount);
            walk(body, walkSpeed, walkDegree * 0.1F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
            walk(neck, walkSpeed, -walkDegree * 0.1F, true, 1.0F, 0.0F, limbSwing, limbSwingAmount);
            walk(right_arm, walkSpeed, walkDegree * 1.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
            walk(left_arm, walkSpeed, walkDegree * 1.2F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
            walk(right_leg, walkSpeed, walkDegree * 1.2F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
            walk(left_leg, walkSpeed, walkDegree * 1.2F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
            bob(right_leg, walkSpeed, walkDegree * -1.2F, true, limbSwing, limbSwingAmount);
            bob(left_leg, walkSpeed, walkDegree * -1.2F, true, limbSwing, limbSwingAmount);
        }

        progressRotationPrev(body, sitProgress, rad(-40.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_leg, sitProgress, rad(-45.0), rad(-20.0), 0.0F, 5.0F);
        progressRotationPrev(right_leg, sitProgress, rad(-45.0), rad(20.0), 0.0F, 5.0F);
        progressRotationPrev(left_arm, sitProgress, rad(40.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_arm, sitProgress, rad(40.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, sitProgress, rad(50.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(neck, sitProgress, rad(40.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(body, sitProgress, 0.0F, 5.0F, 0.0F, 5.0F);
        progressPositionPrev(left_leg, sitProgress, 0.0F, -2.5F, 0.0F, 5.0F);
        progressPositionPrev(right_leg, sitProgress, 0.0F, -2.5F, 0.0F, 5.0F);
        progressPositionPrev(left_arm, sitProgress, 0.0F, 2.0F, 2.0F, 5.0F);
        progressPositionPrev(right_arm, sitProgress, 0.0F, 2.0F, 2.0F, 5.0F);
        neck.rotateAngleY += netHeadYaw / (180F / (float) Math.PI) * 0.5F;
        neck.rotateAngleX += headPitch / (180F / (float) Math.PI);
        if (entity.isChild()) {
            head.setScale(1.3F, 1.3F, 1.3F);
            neck.setScale(1.25F, 1.25F, 1.25F);
        } else {
            neck.setScale(1.0F, 1.0F, 1.0F);
            head.setScale(1.0F, 1.0F, 1.0F);
        }

    }

    private void animate(IAnimatedEntity entity, float f, float f1, float f2, float f3, float f4) {
        resetToDefaultPose();
        animator.update(entity);
        animator.setAnimation(EntityGeladaMonkey.ANIMATION_SWIPE_L);
        animator.startKeyframe(5);
        animator.rotate(body, 0.0F, rad(5.0), 0.0F);
        animator.rotate(head, 0.0F, rad(-5.0), 0.0F);
        animator.rotate(left_arm, rad(25.0), rad(10.0), 0.0F);
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(body, rad(-15.0), 0.0F, 0.0F);
        animator.rotate(head, rad(5.0), 0.0F, 0.0F);
        animator.rotate(right_arm, rad(15.0), 0.0F, 0.0F);
        animator.rotate(right_leg, rad(15.0), 0.0F, 0.0F);
        animator.rotate(left_leg, rad(15.0), 0.0F, 0.0F);
        animator.rotate(left_arm, rad(-80.0), rad(-20.0), 0.0F);
        animator.endKeyframe();
        animator.resetKeyframe(5);
        animator.setAnimation(EntityGeladaMonkey.ANIMATION_SWIPE_R);
        animator.startKeyframe(5);
        animator.rotate(body, 0.0F, rad(-5.0), 0.0F);
        animator.rotate(head, 0.0F, rad(5.0), 0.0F);
        animator.rotate(right_arm, rad(25.0), rad(-10.0), 0.0F);
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(body, rad(-15.0), 0.0F, 0.0F);
        animator.rotate(head, rad(5.0), 0.0F, 0.0F);
        animator.rotate(left_arm, rad(15.0), 0.0F, 0.0F);
        animator.rotate(right_leg, rad(15.0), 0.0F, 0.0F);
        animator.rotate(left_leg, rad(15.0), 0.0F, 0.0F);
        animator.rotate(right_arm, rad(-80.0), rad(20.0), 0.0F);
        animator.endKeyframe();
        animator.resetKeyframe(5);
        animator.setAnimation(EntityGeladaMonkey.ANIMATION_CHEST);
        animator.startKeyframe(5);
        standPose();
        animator.rotate(right_arm, 0.0F, 0.0F, rad(25.0));
        animator.rotate(left_arm, 0.0F, 0.0F, rad(-25.0));
        animator.endKeyframe();
        animator.startKeyframe(5);
        standPose();
        animator.rotate(neck, 0.0F, 0.0F, rad(25.0));
        animator.rotate(right_arm, 0.0F, 0.0F, rad(25.0));
        animator.rotate(left_arm, 0.0F, 0.0F, rad(-25.0));
        animator.endKeyframe();
        animator.startKeyframe(10);
        standPose();
        animator.rotate(neck, 0.0F, 0.0F, rad(-25.0));
        animator.rotate(right_arm, 0.0F, 0.0F, rad(5.0));
        animator.rotate(left_arm, 0.0F, 0.0F, rad(-5.0));
        animator.endKeyframe();
        animator.startKeyframe(10);
        standPose();
        animator.rotate(neck, 0.0F, 0.0F, rad(25.0));
        animator.rotate(right_arm, 0.0F, 0.0F, rad(25.0));
        animator.rotate(left_arm, 0.0F, 0.0F, rad(-25.0));
        animator.endKeyframe();
        animator.resetKeyframe(5);
        animator.setAnimation(EntityGeladaMonkey.ANIMATION_GROOM);
        animator.startKeyframe(3);
        animator.rotate(left_arm, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(right_arm, rad(-90.0), rad(-10.0), 0.0F);
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.rotate(neck, rad(20.0), 0.0F, rad(20.0));
        animator.rotate(left_arm, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(right_arm, rad(-90.0), rad(-10.0), 0.0F);
        animator.move(neck, 1.0F, 0.0F, -1.0F);
        animator.move(right_arm, 0.0F, 0.0F, 3.0F);
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.rotate(neck, rad(5.0), 0.0F, rad(10.0));
        animator.rotate(left_arm, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(right_arm, rad(-130.0), rad(-10.0), 0.0F);
        animator.move(neck, 1.0F, 0.0F, -1.0F);
        animator.move(right_arm, 0.0F, 0.0F, 2.0F);
        animator.endKeyframe();
        animator.startKeyframe(4);
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(right_arm, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(left_arm, rad(-90.0), rad(10.0), 0.0F);
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.rotate(neck, rad(20.0), 0.0F, rad(-20.0));
        animator.rotate(right_arm, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(left_arm, rad(-90.0), rad(10.0), 0.0F);
        animator.move(neck, -1.0F, 0.0F, -1.0F);
        animator.move(right_arm, 0.0F, 0.0F, 3.0F);
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.rotate(neck, rad(5.0), 0.0F, rad(-10.0));
        animator.rotate(right_arm, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(left_arm, rad(-130.0), rad(10.0), 0.0F);
        animator.move(neck, -1.0F, 0.0F, -1.0F);
        animator.move(right_arm, 0.0F, 0.0F, 2.0F);
        animator.endKeyframe();
        animator.resetKeyframe(5);
    }

    private void standPose() {
        animator.rotate(body, rad(-65.0), 0.0F, 0.0F);
        animator.rotate(neck, rad(65.0), 0.0F, 0.0F);
        animator.rotate(right_leg, rad(65.0), 0.0F, 0.0F);
        animator.rotate(left_leg, rad(65.0), 0.0F, 0.0F);
        animator.rotate(right_arm, rad(65.0), 0.0F, 0.0F);
        animator.rotate(left_arm, rad(65.0), 0.0F, 0.0F);
        animator.rotate(tail, rad(50.0), 0.0F, 0.0F);
        animator.move(body, 0.0F, 0.5F, -2.0F);
        animator.move(neck, 0.0F, -1.0F, -2.0F);
        animator.move(right_leg, 0.0F, -1.0F, 1.0F);
        animator.move(left_leg, 0.0F, -1.0F, 1.0F);
        animator.move(right_arm, -1.0F, 1.0F, -1.0F);
        animator.move(left_arm, 1.0F, 1.0F, -1.0F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityGeladaMonkey) entity, limbSwing, limbAmount, age, yaw, pitch);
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
