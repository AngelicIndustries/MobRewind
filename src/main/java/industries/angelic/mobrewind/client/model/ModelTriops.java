/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityTriops;

/** Alex's Mobs' triops model. */
public class ModelTriops extends AdvancedEntityModel<EntityTriops> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox leftAntenna;
    private final AdvancedModelBox rightAntenna;
    private final AdvancedModelBox leftLegs;
    private final AdvancedModelBox rightLegs;
    private final AdvancedModelBox tail1;
    private final AdvancedModelBox tail2;
    private final AdvancedModelBox leftTailFlipper;
    private final AdvancedModelBox rightTailFlipper;

    public ModelTriops() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this);
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this);
        body.setRotationPoint(0.0F, -2.0F, -2.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-3.5F, -1.1F, -3.5F, 7.0F, 3.0F, 7.0F, 0.0F, false);
        leftAntenna = new AdvancedModelBox(this);
        leftAntenna.setRotationPoint(3.5F, 2.0F, -2.0F);
        body.addChild(leftAntenna);
        leftAntenna.setTextureOffset(15, 21)
            .addBox(-1.0F, -1.0F, 0.0F, 4.0F, 1.0F, 3.0F, 0.0F, false);
        rightAntenna = new AdvancedModelBox(this);
        rightAntenna.setRotationPoint(-3.5F, 2.0F, -2.0F);
        body.addChild(rightAntenna);
        rightAntenna.setTextureOffset(15, 21)
            .addBox(-3.0F, -1.0F, 0.0F, 4.0F, 1.0F, 3.0F, 0.0F, true);
        leftLegs = new AdvancedModelBox(this);
        leftLegs.setRotationPoint(0.0F, 1.9F, 0.0F);
        body.addChild(leftLegs);
        setRotateAngle(leftLegs, 0.0F, 0.0F, 0.0873F);
        leftLegs.setTextureOffset(22, 0)
            .addBox(0.0F, 0.0F, -2.0F, 3.0F, 0.0F, 4.0F, 0.0F, false);
        rightLegs = new AdvancedModelBox(this);
        rightLegs.setRotationPoint(0.0F, 1.9F, 0.0F);
        body.addChild(rightLegs);
        setRotateAngle(rightLegs, 0.0F, 0.0F, -0.0873F);
        rightLegs.setTextureOffset(22, 0)
            .addBox(-3.0F, 0.0F, -2.0F, 3.0F, 0.0F, 4.0F, 0.0F, true);
        tail1 = new AdvancedModelBox(this);
        tail1.setRotationPoint(0.0F, 1.0F, 2.3F);
        body.addChild(tail1);
        tail1.setTextureOffset(0, 18)
            .addBox(-1.5F, -1.0F, -0.8F, 3.0F, 2.0F, 4.0F, 0.0F, false);
        tail1.setTextureOffset(22, 11)
            .addBox(1.5F, 1.0F, -0.8F, 2.0F, 0.0F, 4.0F, 0.0F, false);
        tail1.setTextureOffset(22, 11)
            .addBox(-3.5F, 1.0F, -0.8F, 2.0F, 0.0F, 4.0F, 0.0F, true);
        tail2 = new AdvancedModelBox(this);
        tail2.setRotationPoint(0.0F, 0.2F, 3.2F);
        tail1.addChild(tail2);
        tail2.setTextureOffset(11, 14)
            .addBox(-1.5F, -1.2F, 0.0F, 3.0F, 2.0F, 4.0F, 0.0F, false);
        leftTailFlipper = new AdvancedModelBox(this);
        leftTailFlipper.setRotationPoint(0.7F, -1.0F, 4.8F);
        tail2.addChild(leftTailFlipper);
        setRotateAngle(leftTailFlipper, 0.2618F, 0.2618F, 0.0F);
        leftTailFlipper.setTextureOffset(0, 11)
            .addBox(0.0F, 0.0F, -1.0F, 1.0F, 0.0F, 6.0F, 0.0F, false);
        rightTailFlipper = new AdvancedModelBox(this);
        rightTailFlipper.setRotationPoint(-0.7F, -1.0F, 4.8F);
        tail2.addChild(rightTailFlipper);
        setRotateAngle(rightTailFlipper, 0.2618F, -0.2618F, 0.0F);
        rightTailFlipper.setTextureOffset(0, 11)
            .addBox(-1.0F, 0.0F, -1.0F, 1.0F, 0.0F, 6.0F, 0.0F, true);
        updateDefaultPose();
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
            leftAntenna,
            rightAntenna,
            leftLegs,
            rightLegs,
            tail1,
            tail2,
            leftTailFlipper,
            rightTailFlipper);
    }

    @Override
    public void setupAnim(EntityTriops entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float idleSpeed = 0.5F;
        float idleDegree = 0.2F;
        float swimSpeed = 0.65F;
        float swimDegree = 0.25F;
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float landProgress = entity.prevOnLandProgress
            + (entity.onLandProgress - entity.prevOnLandProgress) * partialTick;
        float swimAmount = 1.0F - landProgress * 0.2F;
        float swimRot = swimAmount * (entity.prevSwimRot + (entity.swimRot - entity.prevSwimRot) * partialTick);
        float yaw = entity.prevRenderYawOffset + (entity.renderYawOffset - entity.prevRenderYawOffset) * partialTick;
        float tail1Rot = MathHelper.wrapAngleTo180_float(
            entity.prevTail1Yaw + (entity.tail1Yaw - entity.prevTail1Yaw) * partialTick - yaw) * 0.35F;
        float tail2Rot = MathHelper.wrapAngleTo180_float(
            entity.prevTail2Yaw + (entity.tail2Yaw - entity.prevTail2Yaw) * partialTick - yaw) * 0.35F;
        progressRotationPrev(body, landProgress, 0.0F, 0.0F, rad(-180.0), 5.0F);
        progressPositionPrev(body, limbSwingAmount, 0.0F, -3.0F, 0.0F, 1.0F);
        progressRotationPrev(leftAntenna, 1.0F - limbSwingAmount, 0.0F, rad(20.0), 0.0F, 1.0F);
        progressRotationPrev(rightAntenna, 1.0F - limbSwingAmount, 0.0F, rad(-20.0), 0.0F, 1.0F);
        float pitch = entity.prevTriopsPitch + (entity.getTriopsPitch() - entity.prevTriopsPitch) * partialTick;
        body.rotateAngleX += pitch * ((float) Math.PI / 180F) * swimAmount;
        body.rotateAngleZ += rad(swimRot);
        swing(rightAntenna, idleSpeed, idleDegree, false, 1.0F, -0.2F, ageInTicks, 1.0F);
        swing(leftAntenna, idleSpeed, idleDegree, true, 1.0F, -0.2F, ageInTicks, 1.0F);
        walk(leftTailFlipper, idleSpeed, idleDegree, false, 3.0F, 0.1F, ageInTicks, 1.0F);
        walk(rightTailFlipper, idleSpeed, idleDegree, false, 3.0F, 0.1F, ageInTicks, 1.0F);
        flap(leftLegs, idleSpeed * 3.0F, idleDegree, true, 1.0F, -0.2F, ageInTicks, 1.0F);
        flap(rightLegs, idleSpeed * 3.0F, idleDegree, false, 1.0F, -0.2F, ageInTicks, 1.0F);
        walk(body, swimSpeed, swimDegree, false, 2.5F, 0.0F, limbSwing, limbSwingAmount);
        walk(tail1, swimSpeed, swimDegree, false, 1.5F, 0.0F, limbSwing, limbSwingAmount);
        walk(tail2, swimSpeed, swimDegree * 1.5F, false, 0.5F, 0.0F, limbSwing, limbSwingAmount);
        walk(leftTailFlipper, swimSpeed, swimDegree, false, 0.0F, -0.1F, limbSwing, limbSwingAmount);
        walk(rightTailFlipper, swimSpeed, swimDegree, false, 0.0F, -0.1F, limbSwing, limbSwingAmount);
        walk(tail1, idleSpeed, idleDegree, false, 0.0F, -0.1F, ageInTicks, landProgress * 0.2F);
        walk(tail2, idleSpeed, idleDegree * 1.5F, false, 0.0F, -0.3F, ageInTicks, landProgress * 0.2F);
        walk(leftTailFlipper, idleSpeed, idleDegree, false, 0.0F, -0.3F, ageInTicks, landProgress * 0.2F);
        walk(rightTailFlipper, idleSpeed, idleDegree, false, 0.0F, -0.3F, ageInTicks, landProgress * 0.2F);
        tail1.rotateAngleY += rad(tail1Rot);
        tail2.rotateAngleY += rad(tail2Rot);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityTriops) entity, limbSwing, limbAmount, age, yaw, pitch);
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
