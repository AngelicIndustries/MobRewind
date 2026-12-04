/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityBison;

/** Alex's Mobs' bison calf model. */
public class ModelBisonBaby extends AdvancedEntityModel<EntityBison> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox torso;
    private final AdvancedModelBox left_arm;
    private final AdvancedModelBox right_arm;
    private final AdvancedModelBox head;
    private final AdvancedModelBox left_ear;
    private final AdvancedModelBox right_ear;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox left_leg;
    private final AdvancedModelBox right_leg;
    private final ModelAnimator animator;

    public ModelBisonBaby() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -13.5F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 19)
            .addBox(-3.0F, -3.5F, -1.0F, 6.0F, 8.0F, 10.0F, 0.0F, false);
        torso = new AdvancedModelBox(this, "torso");
        torso.setRotationPoint(0.0F, -0.4F, 0.0F);
        body.addChild(torso);
        torso.setTextureOffset(0, 0)
            .addBox(-3.5F, -4.0F, -9.0F, 7.0F, 9.0F, 9.0F, 0.0F, false);
        left_arm = new AdvancedModelBox(this, "left_arm");
        left_arm.setRotationPoint(2.4F, 3.9F, -6.5F);
        torso.addChild(left_arm);
        left_arm.setTextureOffset(0, 38)
            .addBox(-1.0F, 1.0F, -1.5F, 2.0F, 9.0F, 3.0F, 0.0F, false);
        right_arm = new AdvancedModelBox(this, "right_arm");
        right_arm.setRotationPoint(-2.4F, 3.9F, -6.5F);
        torso.addChild(right_arm);
        right_arm.setTextureOffset(0, 38)
            .addBox(-1.0F, 1.0F, -1.5F, 2.0F, 9.0F, 3.0F, 0.0F, true);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -2.1F, -9.0F);
        torso.addChild(head);
        setRotationAngle(head, 0.6981F, 0.0F, 0.0F);
        head.setTextureOffset(24, 10)
            .addBox(-2.5F, -3.0F, -8.0F, 5.0F, 6.0F, 9.0F, 0.0F, false);
        left_ear = new AdvancedModelBox(this, "left_ear");
        left_ear.setRotationPoint(2.5F, -2.6F, -0.3F);
        head.addChild(left_ear);
        setRotationAngle(left_ear, -0.8378F, -1.3875F, 0.8727F);
        left_ear.setTextureOffset(24, 0)
            .addBox(0.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, 0.0F, false);
        right_ear = new AdvancedModelBox(this, "right_ear");
        right_ear.setRotationPoint(-2.5F, -2.6F, -0.3F);
        head.addChild(right_ear);
        setRotationAngle(right_ear, -0.8378F, 1.3875F, -0.8727F);
        right_ear.setTextureOffset(24, 0)
            .addBox(-4.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F, 0.0F, true);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, -1.5F, 9.0F);
        body.addChild(tail);
        setRotationAngle(tail, 0.2618F, 0.0F, 0.0F);
        tail.setTextureOffset(0, 0)
            .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 6.0F, 1.0F, 0.0F, false);
        left_leg = new AdvancedModelBox(this, "left_leg");
        left_leg.setRotationPoint(1.8F, 3.5F, 7.5F);
        body.addChild(left_leg);
        left_leg.setTextureOffset(33, 26)
            .addBox(-1.0F, 1.0F, -1.5F, 2.0F, 9.0F, 3.0F, 0.0F, false);
        right_leg = new AdvancedModelBox(this, "right_leg");
        right_leg.setRotationPoint(-1.8F, 3.5F, 7.5F);
        body.addChild(right_leg);
        right_leg.setTextureOffset(33, 26)
            .addBox(-1.0F, 1.0F, -1.5F, 2.0F, 9.0F, 3.0F, 0.0F, true);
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
            .of(root, body, torso, head, left_ear, right_ear, left_leg, right_leg, tail, right_arm, left_arm);
    }

    @Override
    public void setupAnim(EntityBison entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        animate(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float walkSpeed = 0.4F;
        float walkDegree = 0.7F;
        float idleSpeed = 0.1F;
        float idleDegree = 0.1F;
        walk(right_arm, walkSpeed, walkDegree, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_arm, walkSpeed, walkDegree, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(right_leg, walkSpeed, walkDegree, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_leg, walkSpeed, walkDegree, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(tail, walkSpeed, walkDegree * 0.1F, true, 1.0F, -0.6F, limbSwing, limbSwingAmount);
        bob(body, walkSpeed, walkDegree, true, limbSwing, limbSwingAmount);
        bob(head, walkSpeed, -walkDegree, false, limbSwing, limbSwingAmount);
        swing(left_ear, idleSpeed, idleDegree * 0.5F, true, 3.0F, -0.2F, ageInTicks, 1.0F);
        swing(right_ear, idleSpeed, idleDegree * 0.5F, true, 3.0F, 0.2F, ageInTicks, 1.0F);
        walk(tail, idleSpeed, idleDegree, false, 1.0F, 0.1F, ageInTicks, 1.0F);
        bob(head, idleSpeed, idleDegree, false, ageInTicks, 1.0F);
        head.rotateAngleY += ModelLookAngles.yaw(netHeadYaw) * 0.75F * ((float) Math.PI / 180F);
        head.rotateAngleX += headPitch * ((float) Math.PI / 180F);
    }

    private void animate(IAnimatedEntity entity, float f, float f1, float f2, float f3, float f4) {
        resetToDefaultPose();
        animator.update(entity);
        animator.setAnimation(EntityBison.ANIMATION_EAT);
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
    }

    private void eatPose() {
        animator.rotate(head, rad(-10.0), 0.0F, 0.0F);
        animator.rotate(torso, rad(15.0), 0.0F, 0.0F);
        animator.move(torso, 0.0F, 0.0F, 2.0F);
        animator.rotate(left_arm, rad(-15.0), 0.0F, 0.0F);
        animator.rotate(right_arm, rad(-15.0), 0.0F, 0.0F);
        animator.move(left_arm, 0.0F, -2.5F, 0.0F);
        animator.move(right_arm, 0.0F, -2.5F, 0.0F);
        animator.move(head, 0.0F, 4.0F, 0.0F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityBison) entity, limbSwing, limbAmount, age, yaw, pitch);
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
