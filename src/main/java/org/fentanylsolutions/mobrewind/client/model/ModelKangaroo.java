/* Derived from Alex\'s Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.mobrewind.common.entity.EntityKangaroo;
import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

public class ModelKangaroo extends AdvancedEntityModel<EntityKangaroo> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox pouch;
    public final AdvancedModelBox tail1;
    public final AdvancedModelBox tail2;
    public final AdvancedModelBox leg_left;
    public final AdvancedModelBox knee_left;
    public final AdvancedModelBox foot_left;
    public final AdvancedModelBox leg_right;
    public final AdvancedModelBox knee_right;
    public final AdvancedModelBox foot_right;
    public final AdvancedModelBox chest;
    public final AdvancedModelBox arm_left;
    public final AdvancedModelBox arm_right;
    public final AdvancedModelBox neck;
    public final AdvancedModelBox head;
    public final AdvancedModelBox ear_left;
    public final AdvancedModelBox ear_right;
    public final AdvancedModelBox snout;
    public boolean renderOnlyHead;
    private ModelAnimator animator;

    public ModelKangaroo() {
        texWidth = 128;
        texHeight = 128;

        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);

        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -15.0F, 4.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-5.0F, -6.0F, -6.0F, 10.0F, 11.0F, 13.0F, 0.0F, false);

        pouch = new AdvancedModelBox(this, "pouch");
        pouch.setRotationPoint(0.0F, 2.7F, -2.2F);
        body.addChild(pouch);
        pouch.setTextureOffset(64, 6)
            .addBox(-3.5F, -2.5F, -4.0F, 7.0F, 5.0F, 8.0F, -0.1F, false);

        tail1 = new AdvancedModelBox(this, "tail1");
        tail1.setRotationPoint(0.0F, -5.0F, 7.0F);
        body.addChild(tail1);
        tail1.setTextureOffset(0, 25)
            .addBox(-2.5F, 0.0F, 0.0F, 5.0F, 6.0F, 15.0F, 0.0F, false);

        tail2 = new AdvancedModelBox(this, "tail2");
        tail2.setRotationPoint(0.0F, 4.0F, 15.0F);
        tail1.addChild(tail2);
        tail2.setTextureOffset(26, 32)
            .addBox(-1.5F, -3.0F, 0.0F, 3.0F, 4.0F, 15.0F, 0.0F, false);

        leg_left = new AdvancedModelBox(this, "leg_left");
        leg_left.setRotationPoint(4.25F, 0.75F, -0.5F);
        body.addChild(leg_left);
        leg_left.setTextureOffset(48, 28)
            .addBox(-1.25F, -3.75F, -3.5F, 3.0F, 7.0F, 8.0F, 0.0F, false);

        knee_left = new AdvancedModelBox(this, "knee_left");
        knee_left.setRotationPoint(0.25F, 3.25F, -3.5F);
        leg_left.addChild(knee_left);
        knee_left.setTextureOffset(0, 0)
            .addBox(-1.0F, 0.0F, 0.0F, 2.0F, 9.0F, 3.0F, 0.0F, false);

        foot_left = new AdvancedModelBox(this, "foot_left");
        foot_left.setRotationPoint(0.0F, 9.0F, 1.0F);
        knee_left.addChild(foot_left);
        foot_left.setTextureOffset(35, 13)
            .addBox(-1.5F, 0.0F, -10.0F, 3.0F, 2.0F, 12.0F, 0.0F, false);

        leg_right = new AdvancedModelBox(this, "leg_right");
        leg_right.setRotationPoint(-4.25F, 0.75F, -0.5F);
        body.addChild(leg_right);
        leg_right.setTextureOffset(48, 28)
            .addBox(-1.75F, -3.75F, -3.5F, 3.0F, 7.0F, 8.0F, 0.0F, true);

        knee_right = new AdvancedModelBox(this, "knee_right");
        knee_right.setRotationPoint(-0.25F, 3.25F, -3.5F);
        leg_right.addChild(knee_right);
        knee_right.setTextureOffset(0, 0)
            .addBox(-1.0F, 0.0F, 0.0F, 2.0F, 9.0F, 3.0F, 0.0F, true);

        foot_right = new AdvancedModelBox(this, "foot_right");
        foot_right.setRotationPoint(0.0F, 9.0F, 1.0F);
        knee_right.addChild(foot_right);
        foot_right.setTextureOffset(35, 13)
            .addBox(-1.5F, 0.0F, -10.0F, 3.0F, 2.0F, 12.0F, 0.0F, true);

        chest = new AdvancedModelBox(this, "chest");
        chest.setRotationPoint(0.0F, -6.0F, -6.0F);
        body.addChild(chest);
        chest.setTextureOffset(0, 47)
            .addBox(-4.0F, 0.0F, -9.0F, 8.0F, 9.0F, 9.0F, 0.0F, false);

        arm_left = new AdvancedModelBox(this, "arm_left");
        arm_left.setRotationPoint(4.0F, 6.0F, -6.0F);
        chest.addChild(arm_left);
        arm_left.setTextureOffset(71, 49)
            .addBox(-1.0F, -1.0F, -2.0F, 2.0F, 12.0F, 3.0F, 0.0F, false);

        arm_right = new AdvancedModelBox(this, "arm_right");
        arm_right.setRotationPoint(-4.0F, 6.0F, -6.0F);
        chest.addChild(arm_right);
        arm_right.setTextureOffset(71, 49)
            .addBox(-1.0F, -1.0F, -2.0F, 2.0F, 12.0F, 3.0F, 0.0F, true);

        neck = new AdvancedModelBox(this, "neck");
        neck.setRotationPoint(0.0F, 2.0F, -8.0F);
        chest.addChild(neck);
        neck.setTextureOffset(35, 52)
            .addBox(-2.0F, -6.0F, -3.0F, 4.0F, 11.0F, 5.0F, 0.0F, false);

        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -6.0F, -0.5F);
        neck.addChild(head);
        head.setTextureOffset(34, 0)
            .addBox(-2.5F, -4.0F, -3.5F, 5.0F, 4.0F, 6.0F, 0.0F, false);

        ear_left = new AdvancedModelBox(this, "ear_left");
        ear_left.setRotationPoint(0.4F, -4.0F, 1.5F);
        head.addChild(ear_left);
        setRotationAngle(ear_left, -0.1745F, -0.3491F, 0.4363F);
        ear_left.setTextureOffset(0, 47)
            .addBox(0.0F, -6.0F, -1.0F, 3.0F, 6.0F, 1.0F, 0.0F, false);

        ear_right = new AdvancedModelBox(this, "ear_right");
        ear_right.setRotationPoint(-0.4F, -4.0F, 1.5F);
        head.addChild(ear_right);
        setRotationAngle(ear_right, -0.1745F, 0.3491F, -0.4363F);
        ear_right.setTextureOffset(0, 47)
            .addBox(-3.0F, -6.0F, -1.0F, 3.0F, 6.0F, 1.0F, 0.0F, true);
        setRotationAngle(chest, 0.1745F, 0F, 0F);
        setRotationAngle(tail1, -0.1745F, 0F, 0F);
        snout = new AdvancedModelBox(this, "snout");
        snout.setRotationPoint(0.0F, -1.5F, -3.5F);
        head.addChild(snout);
        snout.setTextureOffset(0, 25)
            .addBox(-1.5F, -1.5F, -4.0F, 3.0F, 3.0F, 4.0F, 0.0F, false);
        this.updateDefaultPose();
        animator = ModelAnimator.create();
    }

    public void animate(IAnimatedEntity entity, float f, float f1, float f2, float f3, float f4) {
        this.resetToDefaultPose();
        animator.update(entity);
        animator.setAnimation(EntityKangaroo.ANIMATION_EAT_GRASS);
        animator.startKeyframe(5);
        animator.move(neck, 0, 3, -2);
        animator.rotate(neck, rad(100), 0, 0);
        animator.rotate(chest, rad(10), 0, 0);
        animator.rotate(head, rad(-20), 0, 0);
        animator.rotate(arm_left, rad(-20), 0, 0);
        animator.rotate(arm_right, rad(-20), 0, 0);
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(neck, 0, 3, -2);
        animator.rotate(neck, rad(70), 0, 0);
        animator.rotate(chest, rad(10), 0, 0);
        animator.rotate(head, rad(-30), 0, 0);
        animator.rotate(arm_left, rad(-20), 0, 0);
        animator.rotate(arm_right, rad(-20), 0, 0);
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(neck, 0, 3, -2);
        animator.rotate(neck, rad(100), 0, 0);
        animator.rotate(chest, rad(10), 0, 0);
        animator.rotate(head, rad(-20), 0, 0);
        animator.rotate(arm_left, rad(-20), 0, 0);
        animator.rotate(arm_right, rad(-20), 0, 0);
        animator.endKeyframe();
        animator.resetKeyframe(5);
        animator.setAnimation(EntityKangaroo.ANIMATION_KICK);
        animator.startKeyframe(5);
        animator.move(head, 0, 1, -1);
        animator.rotate(body, rad(30), 0, 0);
        animator.rotate(leg_left, rad(-30), 0, 0);
        animator.rotate(leg_right, rad(-30), 0, 0);
        animator.rotate(chest, rad(10), 0, 0);
        animator.rotate(head, rad(-20), 0, 0);
        animator.rotate(neck, rad(-10), 0, 0);
        animator.rotate(arm_left, rad(-20), 0, 0);
        animator.rotate(arm_right, rad(-20), 0, 0);
        animator.endKeyframe();
        animator.setStaticKeyframe(2);
        animator.startKeyframe(5);
        animator.move(body, 0, -4, -20);
        animator.move(chest, 0, 2, 2);
        animator.move(knee_right, 0, -1, 0);
        animator.move(knee_left, 0, -1, 0);
        animator.rotate(body, rad(-40), 0, 0);
        animator.rotate(neck, rad(50), 0, 0);
        animator.rotate(tail1, rad(20), 0, 0);
        animator.rotate(tail2, rad(20), 0, 0);
        animator.rotate(leg_right, rad(-10), 0, 0);
        animator.rotate(leg_left, rad(-10), 0, 0);
        animator.rotate(knee_left, rad(-40), 0, 0);
        animator.rotate(knee_right, rad(-40), 0, 0);
        animator.rotate(foot_left, rad(50), 0, 0);
        animator.rotate(foot_right, rad(50), 0, 0);
        animator.rotate(arm_right, 0, 0, rad(-15));
        animator.rotate(arm_left, 0, 0, rad(15));
        animator.endKeyframe();
        animator.resetKeyframe(3);
        animator.setAnimation(EntityKangaroo.ANIMATION_PUNCH_R);
        animator.startKeyframe(3);
        animator.rotate(chest, rad(-10), rad(-30), 0);
        animator.rotate(neck, 0, rad(30), 0);
        animator.rotate(arm_right, rad(15), 0, 0);
        animator.rotate(arm_left, rad(15), 0, 0);
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(chest, rad(10), rad(-10), 0);
        animator.rotate(neck, 0, rad(-40), 0);
        animator.rotate(head, 0, rad(30), 0);
        animator.rotate(arm_right, rad(-125), 0, 0);
        animator.rotate(arm_left, rad(15), 0, 0);
        animator.endKeyframe();
        animator.resetKeyframe(5);
        animator.setAnimation(EntityKangaroo.ANIMATION_PUNCH_L);
        animator.startKeyframe(3);
        animator.rotate(chest, rad(-10), rad(30), 0);
        animator.rotate(neck, 0, rad(30), 0);
        animator.rotate(arm_right, rad(15), 0, 0);
        animator.rotate(arm_left, rad(15), 0, 0);
        animator.endKeyframe();
        animator.startKeyframe(3);
        animator.rotate(chest, rad(10), rad(10), 0);
        animator.rotate(neck, 0, rad(-40), 0);
        animator.rotate(head, 0, rad(30), 0);
        animator.rotate(arm_left, rad(-125), 0, 0);
        animator.rotate(arm_right, rad(15), 0, 0);
        animator.endKeyframe();
        animator.resetKeyframe(5);
    }

    @Override
    public void setupAnim(EntityKangaroo entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        animate(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float partialTick = ageInTicks - entity.ticksExisted;
        float jumpRotation = MathHelper.sin(entity.getJumpCompletion(partialTick) * 3.1415927F);
        float walkSpeed = 1F;
        float walkDegree = 0.5F;
        float idleSpeed = 0.05F;
        float idleDegree = 0.1F;
        float sitProgress = entity.prevSitProgress + (entity.sitProgress - entity.prevSitProgress) * partialTick;
        float pouchOpenProgress = entity.prevPouchProgress
            + (entity.pouchProgress - entity.prevPouchProgress) * partialTick;
        float moveProgress = entity.prevTotalMovingProgress
            + (entity.totalMovingProgress - entity.prevTotalMovingProgress) * partialTick;
        float stillProgress = Math.max(
            0,
            (entity.prevStandProgress + (entity.standProgress - entity.prevStandProgress) * partialTick)
                - moveProgress);
        if (entity.getVisualFlag() == 1) {
            progressRotationPrev(arm_left, 1, rad(-65), 0, rad(-45), 1F);
            progressRotationPrev(arm_right, 1, rad(-65), 0, rad(45), 1F);
        }
        progressRotationPrev(knee_left, sitProgress, rad(65), 0, 0, 5F);
        progressRotationPrev(knee_right, sitProgress, rad(65), 0, 0, 5F);
        progressRotationPrev(foot_left, sitProgress, rad(-65), 0, 0, 5F);
        progressRotationPrev(foot_right, sitProgress, rad(-65), 0, 0, 5F);
        progressRotationPrev(arm_left, sitProgress, rad(-15), 0, 0, 5F);
        progressRotationPrev(arm_right, sitProgress, rad(-15), 0, 0, 5F);
        progressPositionPrev(foot_left, sitProgress, 0, -1F, 0.7F, 5F);
        progressPositionPrev(foot_right, sitProgress, 0, -1F, 0.7F, 5F);
        progressPositionPrev(body, sitProgress, 0, 7F, 0F, 5F);
        progressPositionPrev(arm_right, sitProgress, 0, -4.5F, 2F, 5F);
        progressPositionPrev(arm_left, sitProgress, 0, -4.5F, 2F, 5F);
        progressRotationPrev(body, stillProgress, rad(-35), 0, 0, 5F);
        progressRotationPrev(leg_left, stillProgress, rad(35), 0, 0, 5F);
        progressRotationPrev(leg_right, stillProgress, rad(35), 0, 0, 5F);
        progressRotationPrev(chest, stillProgress, rad(-10), 0, 0, 5F);
        progressRotationPrev(arm_left, stillProgress, rad(20), 0, 0, 5F);
        progressRotationPrev(arm_right, stillProgress, rad(20), 0, 0, 5F);
        progressRotationPrev(neck, stillProgress, rad(35), 0, 0, 5F);
        progressRotationPrev(tail1, stillProgress, rad(25), 0, 0, 5F);
        progressRotationPrev(tail2, stillProgress, rad(25), 0, 0, 5F);
        progressPositionPrev(tail1, stillProgress, 0, 0F, -2F, 5F);
        progressPositionPrev(pouch, pouchOpenProgress, 0, 3F, 0F, 5F);

        this.walk(arm_left, idleSpeed, idleDegree * 1.1F, true, 2F, 0F, ageInTicks, 1);
        this.walk(arm_right, idleSpeed, idleDegree * 1.1F, true, 2F, 0F, ageInTicks, 1);
        this.walk(chest, idleSpeed, idleDegree * 0.4F, true, 0F, -0.1F, ageInTicks, 1);
        this.walk(neck, idleSpeed, idleDegree * 0.4F, true, 1F, 0.1F, ageInTicks, 1);
        this.walk(tail1, idleSpeed, idleDegree * 1.1F, false, 2F, 0F, ageInTicks, 1);
        this.walk(tail2, idleSpeed, idleDegree * 1.1F, false, 1F, 0F, ageInTicks, 1);
        this.flap(ear_right, idleSpeed, idleDegree * -1.5F, false, 1F, -0.1F, ageInTicks, 1);
        this.flap(ear_left, idleSpeed, idleDegree * 1.5F, false, 1F, 0.1F, ageInTicks, 1);

        this.body.rotationPointY -= (jumpRotation * 4.0F);
        this.knee_left.rotationPointY -= (jumpRotation * 2F);
        this.knee_right.rotationPointY -= (jumpRotation * 2F);
        this.leg_right.rotationPointY -= (jumpRotation * 2F);
        this.leg_left.rotationPointY -= (jumpRotation * 2F);
        this.leg_right.rotationPointZ += (jumpRotation * 2F);
        this.leg_left.rotationPointZ += (jumpRotation * 2F);
        this.head.rotationPointY += (jumpRotation * 1F);
        this.leg_left.rotateAngleX += (jumpRotation * 50.0F) * 0.017453292F;
        this.leg_right.rotateAngleX += (jumpRotation * 50.0F) * 0.017453292F;
        this.foot_left.rotateAngleX += (jumpRotation * 25.0F) * 0.017453292F;
        this.foot_right.rotateAngleX += (jumpRotation * 25.0F) * 0.017453292F;
        this.knee_left.rotateAngleX += (jumpRotation * -25.0F) * 0.017453292F;
        this.knee_right.rotateAngleX += (jumpRotation * -25.0F) * 0.017453292F;
        this.neck.rotateAngleX += (jumpRotation * 15.0F) * 0.017453292F;
        this.head.rotateAngleX += (jumpRotation * -10.0F) * 0.017453292F;
        this.body.rotateAngleX += (jumpRotation * 10.0F) * 0.017453292F;
        this.arm_left.rotateAngleX += (jumpRotation * 20.0F) * 0.017453292F;
        this.arm_right.rotateAngleX += (jumpRotation * 20.0F) * 0.017453292F;
        this.chest.rotateAngleX += (jumpRotation * -5.0F) * 0.017453292F;

        this.foot_left.rotateAngleX += (Math.max(0, jumpRotation - 0.5F) * 25.0F) * 0.017453292F;
        this.foot_right.rotateAngleX += (Math.max(0, jumpRotation - 0.5F) * 25.0F) * 0.017453292F;
        ItemStack helmet = entity.getEquipmentInSlot(4);
        ItemStack hand = entity.getHeldItem();
        if (helmet != null) {
            this.ear_left.rotateAngleZ += 75 * 0.017453292F;
            this.ear_right.rotateAngleZ += -75 * 0.017453292F;
        }
        if (hand != null) {
            if (entity.isLeftHanded()) {
                this.arm_left.rotateAngleX -= 25 * 0.017453292F;
            } else {
                this.arm_right.rotateAngleX -= 25 * 0.017453292F;
            }
        }
        applyLookRotation(netHeadYaw, headPitch);
        if (entity.isChild() && entity.ridingEntity != null && entity.ridingEntity instanceof EntityKangaroo) {
            this.head.rotateAngleX -= 50 * 0.017453292F;
            this.neck.rotateAngleX += 120 * 0.017453292F;
            progressPositionPrev(head, 1F, 0, 0F, -2F, 1F);
        }
    }

    public void applyLookRotation(float yaw, float pitch) {
        // 1.7's renderer subtracts independently interpolated headings without wrapping the difference.
        // Wrap before distributing it across the neck/head: 360 degrees * .5 is an erroneous half-turn.
        yaw = MathHelper.wrapAngleTo180_float(yaw);
        head.rotateAngleY += yaw * .35F * 0.017453292F;
        head.rotateAngleX += pitch * .65F * 0.017453292F;
        neck.rotateAngleY += yaw * .15F * 0.017453292F;
    }

    @Override
    public void render(Entity entity, float limb, float amount, float age, float yaw, float pitch, float scale) {
        EntityKangaroo roo = (EntityKangaroo) entity;
        setupAnim(roo, limb, amount, age, yaw, pitch);
        float nx = neck.rotationPointX, ny = neck.rotationPointY, nz = neck.rotationPointZ;
        GL11.glPushMatrix();
        try {
            if (roo.isChild()) {
                head.setScale(1.65F, 1.65F, 1.65F);
                head.setShouldScaleChildren(true);
                GL11.glScalef(.5F, .5F, .5F);
                GL11.glTranslated(0, 1.5, 0);
                if (renderOnlyHead) {
                    neck.setRotationPoint(0, 0, 0);
                    neck.render(scale);
                } else root.render(scale);
            } else root.render(scale);
        } finally {
            neck.setRotationPoint(nx, ny, nz);
            head.setScale(1, 1, 1);
            head.setShouldScaleChildren(false);
            GL11.glPopMatrix();
        }
    }

    private static float rad(float degrees) {
        return (float) Math.toRadians(degrees);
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
            arm_left,
            arm_right,
            neck,
            head,
            ear_left,
            ear_right,
            snout,
            leg_left,
            leg_right,
            knee_left,
            knee_right,
            foot_left,
            foot_right,
            pouch,
            tail1,
            tail2,
            chest);
    }

    public void setRotationAngle(AdvancedModelBox AdvancedModelBox, float x, float y, float z) {
        AdvancedModelBox.rotateAngleX = x;
        AdvancedModelBox.rotateAngleY = y;
        AdvancedModelBox.rotateAngleZ = z;
    }
}
