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

import industries.angelic.mobrewind.common.entity.EntityFroststalker;

/**
 * Alex's Mobs' froststalker model: it runs on all fours or upright, leans into turns, shakes its spikes and bites,
 * slashes and shoves.
 */
public class ModelFroststalker extends AdvancedEntityModel<EntityFroststalker> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox tail1;
    private final AdvancedModelBox tail2;
    private final AdvancedModelBox icespikesleft;
    private final AdvancedModelBox icespikesright;
    private final AdvancedModelBox neck;
    private final AdvancedModelBox head;
    private final AdvancedModelBox horn;
    private final AdvancedModelBox jaw;
    private final AdvancedModelBox armleft;
    private final AdvancedModelBox armright;
    private final AdvancedModelBox legleft;
    private final AdvancedModelBox legright;
    private final ModelAnimator animator;

    public ModelFroststalker() {
        texWidth = 128;
        texHeight = 128;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -11.0F, 2.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-3.0F, -4.0F, -10.0F, 6.0F, 7.0F, 16.0F, 0.0F, false);
        tail1 = new AdvancedModelBox(this, "tail1");
        tail1.setRotationPoint(0.0F, -1.0F, 5.0F);
        body.addChild(tail1);
        tail1.setTextureOffset(34, 24)
            .addBox(-2.0F, -3.0F, 1.0F, 4.0F, 5.0F, 9.0F, 0.0F, false);
        tail1.setTextureOffset(0, 41)
            .addBox(-1.0F, -5.0F, 1.0F, 2.0F, 2.0F, 9.0F, 0.0F, false);
        tail2 = new AdvancedModelBox(this, "tail2");
        tail2.setRotationPoint(0.0F, -2.0F, 9.0F);
        tail1.addChild(tail2);
        tail2.setTextureOffset(29, 0)
            .addBox(-1.0F, -1.0F, 1.0F, 2.0F, 3.0F, 11.0F, 0.0F, false);
        tail2.setTextureOffset(21, 29)
            .addBox(0.0F, -7.0F, 1.0F, 0.0F, 8.0F, 12.0F, 0.0F, false);
        icespikesleft = new AdvancedModelBox(this, "icespikesleft");
        icespikesleft.setRotationPoint(0.0F, -4.0F, 0.5F);
        body.addChild(icespikesleft);
        setRotationAngle(icespikesleft, 0.0F, -0.3927F, 0.0F);
        icespikesleft.setTextureOffset(35, 39)
            .addBox(0.0F, -6.0F, -5.5F, 0.0F, 6.0F, 11.0F, 0.0F, false);
        icespikesright = new AdvancedModelBox(this, "icespikesright");
        icespikesright.setRotationPoint(0.0F, -4.0F, 0.5F);
        body.addChild(icespikesright);
        setRotationAngle(icespikesright, 0.0F, 0.3927F, 0.0F);
        icespikesright.setTextureOffset(35, 39)
            .addBox(0.0F, -6.0F, -5.5F, 0.0F, 6.0F, 11.0F, 0.0F, true);
        neck = new AdvancedModelBox(this, "neck");
        neck.setRotationPoint(0.0F, -2.0F, -8.0F);
        body.addChild(neck);
        neck.setTextureOffset(52, 18)
            .addBox(-1.5F, -4.0F, -3.0F, 3.0F, 6.0F, 5.0F, 0.0F, false);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -4.0F, -1.0F);
        neck.addChild(head);
        head.setTextureOffset(44, 62)
            .addBox(-2.0F, -4.0F, -2.0F, 4.0F, 4.0F, 5.0F, 0.0F, false);
        head.setTextureOffset(5, 29)
            .addBox(-2.0F, -4.0F, -9.0F, 4.0F, 3.0F, 7.0F, 0.0F, false);
        head.setTextureOffset(17, 50)
            .addBox(-1.0F, -6.0F, 0.0F, 2.0F, 6.0F, 6.0F, 0.0F, false);
        head.setTextureOffset(47, 39)
            .addBox(-2.0F, -1.0F, -9.0F, 4.0F, 2.0F, 7.0F, 0.0F, false);
        horn = new AdvancedModelBox(this, "horn");
        horn.setRotationPoint(0.0F, -3.0F, -3.0F);
        head.addChild(horn);
        setRotationAngle(horn, -0.3927F, 0.0F, 0.0F);
        horn.setTextureOffset(47, 6)
            .addBox(-1.0F, -2.0F, -8.0F, 2.0F, 2.0F, 9.0F, 0.0F, false);
        jaw = new AdvancedModelBox(this, "jaw");
        jaw.setRotationPoint(0.0F, -1.0F, -2.0F);
        head.addChild(jaw);
        jaw.setTextureOffset(40, 79)
            .addBox(-1.5F, 0.0F, -7.0F, 3.0F, 1.0F, 7.0F, 0.0F, false);
        armleft = new AdvancedModelBox(this, "armleft");
        armleft.setRotationPoint(3.0F, 2.0F, -7.5F);
        body.addChild(armleft);
        armleft.setTextureOffset(0, 53)
            .addBox(-1.0F, -1.0F, -1.5F, 2.0F, 10.0F, 3.0F, 0.0F, false);
        armleft.setTextureOffset(0, 24)
            .addBox(-3.0F, 7.0F, -1.5F, 2.0F, 2.0F, 2.0F, 0.0F, false);
        armright = new AdvancedModelBox(this, "armright");
        armright.setRotationPoint(-3.0F, 2.0F, -7.5F);
        body.addChild(armright);
        armright.setTextureOffset(0, 53)
            .addBox(-1.0F, -1.0F, -1.5F, 2.0F, 10.0F, 3.0F, 0.0F, true);
        armright.setTextureOffset(0, 24)
            .addBox(1.0F, 7.0F, -1.5F, 2.0F, 2.0F, 2.0F, 0.0F, true);
        legleft = new AdvancedModelBox(this, "legleft");
        legleft.setRotationPoint(1.5F, 2.0F, 3.9F);
        body.addChild(legleft);
        legleft.setTextureOffset(0, 0)
            .addBox(-1.0F, -2.0F, -2.0F, 3.0F, 11.0F, 4.0F, 0.0F, false);
        legright = new AdvancedModelBox(this, "legright");
        legright.setRotationPoint(-1.5F, 2.0F, 3.9F);
        body.addChild(legright);
        legright.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, -2.0F, 3.0F, 11.0F, 4.0F, 0.0F, true);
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
            tail1,
            tail2,
            icespikesleft,
            icespikesright,
            neck,
            head,
            horn,
            jaw,
            armleft,
            armright,
            new AdvancedModelBox[] { legleft, legright });
    }

    @Override
    public void setupAnim(EntityFroststalker entityIn, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        animate(entityIn, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float walkSpeed = 0.7F;
        float walkDegree = 0.4F;
        float spikeSpeed = 0.9F;
        float spikeDegree = 0.4F;
        float idleSpeed = 0.1F;
        float idleDegree = 0.4F;
        float partialTick = ageInTicks - (float) entityIn.ticksExisted;
        float turnAngle = entityIn.prevTurnAngle + (entityIn.getTurnAngle() - entityIn.prevTurnAngle) * partialTick;
        float bipedProgress = entityIn.prevBipedProgress
            + (entityIn.bipedProgress - entityIn.prevBipedProgress) * partialTick;
        float quadProgress = 5.0F - bipedProgress;
        float tackleProgress = entityIn.prevTackleProgress
            + (entityIn.tackleProgress - entityIn.prevTackleProgress) * partialTick;
        float spikeProgress = entityIn.prevSpikeShakeProgress
            + (entityIn.spikeShakeProgress - entityIn.prevSpikeShakeProgress) * partialTick;
        AdvancedModelBox[] tailBoxes = new AdvancedModelBox[] { tail1, tail2 };
        chainSwing(tailBoxes, idleSpeed, idleDegree * 0.3F, -2.0, ageInTicks, 1.0F);
        walk(neck, idleSpeed * 0.4F, idleDegree * 0.2F, false, 1.0F, -0.01F, ageInTicks, 1.0F);
        walk(head, idleSpeed * 0.4F, idleDegree * 0.2F, true, 1.0F, -0.01F, ageInTicks, 1.0F);
        chainSwing(tailBoxes, walkSpeed, walkDegree, -3.0, limbSwing, limbSwingAmount);
        walk(body, walkSpeed, walkDegree * 0.1F, false, -1.0F, 0.0F, limbSwing, limbSwingAmount * bipedProgress * 0.2F);
        walk(legleft, walkSpeed, walkDegree * 1.85F, false, 3.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(legright, walkSpeed, walkDegree * 1.85F, true, 3.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(
            armleft,
            walkSpeed,
            walkDegree * 1.85F,
            true,
            2.0F,
            0.0F,
            limbSwing,
            limbSwingAmount * quadProgress * 0.2F);
        walk(
            armright,
            walkSpeed,
            walkDegree * 1.85F,
            false,
            2.0F,
            0.0F,
            limbSwing,
            limbSwingAmount * quadProgress * 0.2F);
        bob(body, walkSpeed * 0.5F, walkDegree * 4.0F, true, limbSwing, limbSwingAmount * bipedProgress * 0.2F);
        progressRotationPrev(armright, bipedProgress, rad(20.0), rad(10.0), 0.0F, 5.0F);
        progressRotationPrev(armleft, bipedProgress, rad(20.0), rad(-10.0), 0.0F, 5.0F);
        progressRotationPrev(neck, bipedProgress, rad(30.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, bipedProgress, rad(-30.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(neck, bipedProgress, 0.0F, 0.0F, -1.0F, 5.0F);
        progressPositionPrev(head, bipedProgress, 0.0F, 0.0F, -1.0F, 5.0F);
        progressPositionPrev(tail1, quadProgress, 0.0F, 0.0F, -1.0F, 5.0F);
        progressRotationPrev(tail1, quadProgress, rad(-20.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail2, quadProgress, rad(10.0), 0.0F, 0.0F, 5.0F);
        flap(neck, walkSpeed, walkDegree * 0.5F, false, 4.0F, 0.0F, limbSwing, limbSwingAmount * quadProgress * 0.2F);
        flap(head, walkSpeed, walkDegree * 0.5F, true, 4.0F, 0.0F, limbSwing, limbSwingAmount * quadProgress * 0.2F);
        walk(
            armleft,
            walkSpeed,
            walkDegree * 0.5F,
            true,
            3.0F,
            0.12F,
            limbSwing,
            limbSwingAmount * bipedProgress * 0.2F);
        walk(
            armright,
            walkSpeed,
            walkDegree * 0.5F,
            true,
            3.0F,
            0.12F,
            limbSwing,
            limbSwingAmount * bipedProgress * 0.2F);
        walk(neck, walkSpeed, walkDegree * 0.5F, false, 2.0F, -0.1F, limbSwing, limbSwingAmount * bipedProgress * 0.2F);
        walk(head, walkSpeed, walkDegree * 0.5F, true, 2.0F, -0.1F, limbSwing, limbSwingAmount * bipedProgress * 0.2F);
        armleft.rotationPointY -= bipedProgress * 0.5F;
        armright.rotationPointY -= bipedProgress * 0.5F;
        float yawAmount = turnAngle / (180F / (float) Math.PI) * 0.5F * bipedProgress * 0.2F * limbSwingAmount;
        head.rotateAngleY -= yawAmount * 0.5F;
        neck.rotateAngleY -= yawAmount;
        body.rotateAngleZ += yawAmount;
        legleft.rotateAngleZ -= yawAmount;
        legright.rotationPointY += 1.5F * yawAmount;
        legleft.rotationPointY -= 1.5F * yawAmount;
        legright.rotateAngleZ -= yawAmount;
        progressRotationPrev(body, tackleProgress, rad(-45.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(neck, tackleProgress, rad(25.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, tackleProgress, rad(25.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(armright, tackleProgress, rad(-50.0), 0.0F, rad(40.0), 5.0F);
        progressRotationPrev(armleft, tackleProgress, rad(-50.0), 0.0F, rad(-40.0), 5.0F);
        progressRotationPrev(legright, tackleProgress, rad(-10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(legleft, tackleProgress, rad(-10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail1, tackleProgress, rad(30.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(jaw, tackleProgress, rad(20.0), 0.0F, 0.0F, 5.0F);
        chainSwing(tailBoxes, spikeSpeed, spikeDegree, 0.0, ageInTicks, spikeProgress * 0.2F);
        flap(body, spikeSpeed, spikeDegree, false, 0.0F, 0.0F, ageInTicks, spikeProgress * 0.2F);
        flap(neck, spikeSpeed, spikeDegree, false, 1.0F, 0.0F, ageInTicks, spikeProgress * 0.2F);
        flap(head, spikeSpeed, spikeDegree, true, 2.0F, 0.0F, ageInTicks, spikeProgress * 0.2F);
        swing(body, spikeSpeed, spikeDegree * 0.5F, false, 1.0F, 0.0F, ageInTicks, spikeProgress * 0.2F);
        flap(legleft, spikeSpeed, spikeDegree, true, 0.0F, 0.0F, ageInTicks, spikeProgress * 0.2F);
        flap(legright, spikeSpeed, spikeDegree, true, 0.0F, 0.0F, ageInTicks, spikeProgress * 0.2F);
        ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1.0F, head, neck);
    }

    private void animate(IAnimatedEntity entity, float f, float f1, float f2, float f3, float f4) {
        animator.update(entity);
        animator.setAnimation(EntityFroststalker.ANIMATION_BITE);
        animator.startKeyframe(4);
        animator.rotate(neck, rad(-30.0), 0.0F, 0.0F);
        animator.rotate(head, rad(40.0), 0.0F, 0.0F);
        animator.rotate(jaw, rad(40.0), 0.0F, 0.0F);
        animator.endKeyframe();
        animator.startKeyframe(4);
        animator.rotate(neck, rad(50.0), 0.0F, 0.0F);
        animator.rotate(head, rad(-50.0), 0.0F, 0.0F);
        animator.endKeyframe();
        animator.resetKeyframe(5);
        animator.setAnimation(EntityFroststalker.ANIMATION_SPEAK);
        animator.startKeyframe(3);
        animator.rotate(head, rad(5.0), 0.0F, 0.0F);
        animator.rotate(jaw, rad(25.0), 0.0F, 0.0F);
        animator.endKeyframe();
        animator.setStaticKeyframe(5);
        animator.resetKeyframe(3);
        animator.setAnimation(EntityFroststalker.ANIMATION_SLASH_L);
        animator.startKeyframe(5);
        animator.rotate(body, rad(-15.0), rad(-15.0), 0.0F);
        animator.rotate(neck, rad(15.0), rad(15.0), 0.0F);
        animator.rotate(legright, rad(15.0), rad(15.0), 0.0F);
        animator.rotate(legleft, rad(15.0), rad(15.0), 0.0F);
        animator.rotate(armleft, rad(-50.0), 0.0F, rad(-105.0));
        animator.endKeyframe();
        animator.startKeyframe(2);
        animator.rotate(neck, rad(-20.0), 0.0F, 0.0F);
        animator.rotate(head, rad(5.0), 0.0F, 0.0F);
        animator.move(armleft, 0.0F, 0.0F, -2.0F);
        animator.rotate(armleft, rad(-90.0), 0.0F, rad(15.0));
        animator.endKeyframe();
        animator.resetKeyframe(5);
        animator.setAnimation(EntityFroststalker.ANIMATION_SLASH_R);
        animator.startKeyframe(5);
        animator.rotate(body, rad(-15.0), rad(15.0), 0.0F);
        animator.rotate(neck, rad(15.0), rad(-15.0), 0.0F);
        animator.rotate(legright, rad(15.0), rad(-15.0), 0.0F);
        animator.rotate(legleft, rad(15.0), rad(-15.0), 0.0F);
        animator.rotate(armright, rad(-50.0), 0.0F, rad(105.0));
        animator.endKeyframe();
        animator.startKeyframe(2);
        animator.rotate(neck, rad(-20.0), 0.0F, 0.0F);
        animator.rotate(head, rad(5.0), 0.0F, 0.0F);
        animator.move(armright, 0.0F, 0.0F, -2.0F);
        animator.rotate(armright, rad(-90.0), 0.0F, rad(-15.0));
        animator.endKeyframe();
        animator.resetKeyframe(5);
        animator.setAnimation(EntityFroststalker.ANIMATION_SHOVE);
        animator.startKeyframe(5);
        animator.move(body, 0.0F, 0.0F, 4.0F);
        animator.move(legright, 0.0F, 0.0F, -1.0F);
        animator.move(legleft, 0.0F, 0.0F, -1.0F);
        animator.rotate(legright, rad(-25.0), 0.0F, 0.0F);
        animator.rotate(legleft, rad(-25.0), 0.0F, 0.0F);
        animator.rotate(neck, rad(35.0), 0.0F, 0.0F);
        animator.endKeyframe();
        animator.startKeyframe(2);
        animator.move(body, 0.0F, 0.0F, -7.0F);
        animator.rotate(legright, rad(25.0), 0.0F, 0.0F);
        animator.rotate(legleft, rad(25.0), 0.0F, 0.0F);
        animator.rotate(neck, rad(25.0), 0.0F, 0.0F);
        animator.rotate(head, rad(15.0), 0.0F, 0.0F);
        animator.endKeyframe();
        animator.resetKeyframe(5);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityFroststalker) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        horn.showModel = !isChild;
        try {
            if (isChild) {
                float f = 1.5F;
                head.setScale(f, f, f);
                head.setShouldScaleChildren(true);
                GL11.glScalef(0.5F, 0.5F, 0.5F);
                GL11.glTranslatef(0.0F, 1.5F, 0.0F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
            if (isChild) {
                head.setScale(1.0F, 1.0F, 1.0F);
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
