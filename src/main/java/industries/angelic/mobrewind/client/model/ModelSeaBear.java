/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntitySeaBear;

/** Alex's Mobs' sea bear model. */
public class ModelSeaBear extends AdvancedEntityModel<EntitySeaBear> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox head;
    private final AdvancedModelBox snout;
    private final AdvancedModelBox right_ear;
    private final AdvancedModelBox left_ear;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox left_arm;
    private final AdvancedModelBox right_arm;
    private final AdvancedModelBox left_leg;
    private final AdvancedModelBox right_leg;
    private final ModelAnimator animator;

    public ModelSeaBear() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -15.0F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-8.0F, -13.0F, -20.0F, 16.0F, 28.0F, 41.0F, 0.0F, false);
        body.setTextureOffset(0, 70)
            .addBox(0.0F, -22.0F, -19.0F, 0.0F, 9.0F, 39.0F, 0.0F, false);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, 6.2F, -22.0F);
        body.addChild(head);
        head.setTextureOffset(0, 0)
            .addBox(-5.0F, -5.0F, -6.0F, 10.0F, 10.0F, 8.0F, 0.0F, false);
        snout = new AdvancedModelBox(this, "snout");
        snout.setRotationPoint(0.0F, 0.0F, -6.0F);
        head.addChild(snout);
        snout.setTextureOffset(21, 19)
            .addBox(-2.0F, 0.0F, -5.0F, 4.0F, 5.0F, 5.0F, 0.0F, false);
        right_ear = new AdvancedModelBox(this, "right_ear");
        right_ear.setRotationPoint(-3.5F, -5.0F, -3.0F);
        head.addChild(right_ear);
        right_ear.setTextureOffset(11, 19)
            .addBox(-1.5F, -2.0F, -1.0F, 3.0F, 2.0F, 2.0F, 0.0F, false);
        left_ear = new AdvancedModelBox(this, "left_ear");
        left_ear.setRotationPoint(3.5F, -5.0F, -3.0F);
        head.addChild(left_ear);
        left_ear.setTextureOffset(11, 19)
            .addBox(-1.5F, -2.0F, -1.0F, 3.0F, 2.0F, 2.0F, 0.0F, true);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, 1.0F, 21.0F);
        body.addChild(tail);
        tail.setTextureOffset(79, 70)
            .addBox(0.0F, -13.0F, 0.0F, 0.0F, 25.0F, 17.0F, 0.0F, false);
        left_arm = new AdvancedModelBox(this, "left_arm");
        left_arm.setRotationPoint(6.6F, 15.0F, -10.0F);
        body.addChild(left_arm);
        left_arm.setTextureOffset(0, 70)
            .addBox(-1.0F, 0.0F, -5.0F, 2.0F, 13.0F, 9.0F, 0.0F, false);
        left_arm.setTextureOffset(0, 19)
            .addBox(0.0F, 13.0F, -5.0F, 0.0F, 1.0F, 9.0F, 0.0F, false);
        right_arm = new AdvancedModelBox(this, "right_arm");
        right_arm.setRotationPoint(-6.6F, 15.0F, -10.0F);
        body.addChild(right_arm);
        right_arm.setTextureOffset(0, 70)
            .addBox(-1.0F, 0.0F, -5.0F, 2.0F, 13.0F, 9.0F, 0.0F, true);
        right_arm.setTextureOffset(0, 19)
            .addBox(0.0F, 13.0F, -5.0F, 0.0F, 1.0F, 9.0F, 0.0F, true);
        left_leg = new AdvancedModelBox(this, "left_leg");
        left_leg.setRotationPoint(7.7F, 15.0F, 16.0F);
        body.addChild(left_leg);
        left_leg.setTextureOffset(40, 70)
            .addBox(-1.0F, 0.0F, -3.0F, 1.0F, 8.0F, 6.0F, 0.0F, false);
        left_leg.setTextureOffset(15, 30)
            .addBox(0.0F, 8.0F, -3.0F, 0.0F, 1.0F, 6.0F, 0.0F, false);
        right_leg = new AdvancedModelBox(this, "right_leg");
        right_leg.setRotationPoint(-7.7F, 15.0F, 16.0F);
        body.addChild(right_leg);
        right_leg.setTextureOffset(40, 70)
            .addBox(0.0F, 0.0F, -3.0F, 1.0F, 8.0F, 6.0F, 0.0F, true);
        right_leg.setTextureOffset(15, 30)
            .addBox(0.0F, 8.0F, -3.0F, 0.0F, 1.0F, 6.0F, 0.0F, true);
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
            .of(root, body, head, snout, right_arm, right_leg, right_ear, left_arm, left_leg, left_ear, tail);
    }

    @Override
    public void setupAnim(EntitySeaBear entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        animate(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float idleSpeed = 0.14F;
        float idleDegree = 0.25F;
        float swimSpeed = 0.8F;
        float swimDegree = 0.75F;
        float landProgress = entity.prevOnLandProgress
            + (entity.onLandProgress - entity.prevOnLandProgress) * (ageInTicks - (float) entity.ticksExisted);
        progressRotationPrev(body, landProgress, 0.0F, 0.0F, rad(-90.0), 5.0F);
        progressPositionPrev(body, landProgress, 0.0F, 8.0F, 0.0F, 5.0F);
        flap(left_arm, idleSpeed, idleDegree, true, 1.0F, 0.1F, ageInTicks, 1.0F);
        flap(right_arm, idleSpeed, idleDegree, false, 1.0F, 0.1F, ageInTicks, 1.0F);
        flap(left_leg, idleSpeed, idleDegree, true, 3.0F, 0.1F, ageInTicks, 1.0F);
        flap(right_leg, idleSpeed, idleDegree, false, 3.0F, 0.1F, ageInTicks, 1.0F);
        swing(tail, idleSpeed, idleDegree, true, 5.0F, 0.0F, ageInTicks, 1.0F);
        bob(body, idleSpeed, idleDegree * 2.0F, false, ageInTicks, 1.0F);
        walk(body, swimSpeed, swimDegree * 0.1F, false, -3.0F, 0.0F, limbSwing, limbSwingAmount);
        swing(body, swimSpeed, swimDegree * 0.2F, false, 2.0F, 0.0F, limbSwing, limbSwingAmount);
        swing(head, swimSpeed, swimDegree * 0.2F, true, 2.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_arm, swimSpeed, swimDegree * 0.3F, false, -3.0F, 0.1F, limbSwing, limbSwingAmount);
        walk(right_arm, swimSpeed, swimDegree * 0.3F, false, -3.0F, 0.1F, limbSwing, limbSwingAmount);
        flap(left_arm, swimSpeed, swimDegree, true, 0.0F, 0.4F, limbSwing, limbSwingAmount);
        flap(right_arm, swimSpeed, swimDegree, false, 0.0F, 0.4F, limbSwing, limbSwingAmount);
        flap(left_leg, swimSpeed, swimDegree, true, 2.0F, 0.2F, limbSwing, limbSwingAmount);
        flap(right_leg, swimSpeed, swimDegree, false, 2.0F, 0.2F, limbSwing, limbSwingAmount);
        swing(tail, swimSpeed, swimDegree * 1.2F, true, 4.0F, 0.0F, limbSwing, limbSwingAmount);
        ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1.0F, head);
    }

    private void animate(IAnimatedEntity entity, float f, float f1, float f2, float f3, float f4) {
        animator.update(entity);
        animator.setAnimation(EntitySeaBear.ANIMATION_POINT);
        animator.startKeyframe(3);
        animator.rotate(head, rad(50.0), 0.0F, 0.0F);
        animator.endKeyframe();
        animator.setStaticKeyframe(2);
        animator.startKeyframe(5);
        animator.rotate(body, 0.0F, rad(-10.0), 0.0F);
        animator.rotate(head, 0.0F, rad(10.0), 0.0F);
        animator.rotate(tail, 0.0F, rad(10.0), 0.0F);
        animator.move(right_arm, 1.0F, 0.0F, -5.0F);
        animator.rotate(right_arm, rad(-110.0), rad(10.0), rad(-10.0));
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.rotate(body, 0.0F, rad(-10.0), 0.0F);
        animator.rotate(head, 0.0F, rad(10.0), 0.0F);
        animator.rotate(tail, 0.0F, rad(10.0), 0.0F);
        animator.move(right_arm, 1.0F, 0.0F, -7.0F);
        animator.rotate(right_arm, rad(-90.0), rad(10.0), rad(-10.0));
        animator.endKeyframe();
        animator.setStaticKeyframe(5);
        animator.resetKeyframe(5);
        animator.setAnimation(EntitySeaBear.ANIMATION_ATTACK);
        animator.startKeyframe(3);
        animator.rotate(body, 0.0F, rad(-20.0), 0.0F);
        animator.rotate(head, 0.0F, rad(20.0), 0.0F);
        animator.rotate(tail, 0.0F, rad(20.0), 0.0F);
        animator.move(right_arm, 1.0F, 0.0F, -5.0F);
        animator.rotate(right_arm, rad(-110.0), rad(10.0), rad(-10.0));
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(body, 0.0F, rad(20.0), 0.0F);
        animator.rotate(head, 0.0F, rad(-20.0), 0.0F);
        animator.rotate(tail, 0.0F, rad(-20.0), 0.0F);
        animator.move(left_arm, -1.0F, 0.0F, -5.0F);
        animator.rotate(left_arm, rad(-110.0), rad(-10.0), rad(10.0));
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(body, 0.0F, rad(-20.0), 0.0F);
        animator.rotate(head, 0.0F, rad(20.0), 0.0F);
        animator.rotate(tail, 0.0F, rad(20.0), 0.0F);
        animator.move(right_arm, 1.0F, 0.0F, -5.0F);
        animator.rotate(right_arm, rad(-110.0), rad(10.0), rad(-10.0));
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(body, 0.0F, rad(20.0), 0.0F);
        animator.rotate(head, 0.0F, rad(-20.0), 0.0F);
        animator.rotate(tail, 0.0F, rad(-20.0), 0.0F);
        animator.move(left_arm, -1.0F, 0.0F, -5.0F);
        animator.rotate(left_arm, rad(-110.0), rad(-10.0), rad(10.0));
        animator.endKeyframe();
        animator.resetKeyframe(5);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntitySeaBear) entity, limbSwing, limbAmount, age, yaw, pitch);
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
