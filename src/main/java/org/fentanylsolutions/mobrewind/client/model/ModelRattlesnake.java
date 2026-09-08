/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.model;

import net.minecraft.entity.Entity;

import org.fentanylsolutions.mobrewind.common.entity.EntityRattlesnake;
import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.animation.IAnimatedEntity;
import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

public class ModelRattlesnake extends AdvancedEntityModel<EntityRattlesnake> {

    private final AdvancedModelBox body;
    private final AdvancedModelBox tail1;
    private final AdvancedModelBox tail2;
    private final AdvancedModelBox neck1;
    private final AdvancedModelBox neck2;
    private final AdvancedModelBox head;
    private final AdvancedModelBox tongue;
    private final ModelAnimator animator;
    private float partialTick;
    private final java.util.Map<EntityRattlesnake, Integer> traceTicks = new java.util.WeakHashMap<>();

    public ModelRattlesnake() {
        texWidth = 64;
        texHeight = 64;

        body = new AdvancedModelBox(this, "body");
        body.setPos(0.0F, 24.0F, 0.0F);
        body.setTextureOffset(0, 0)
            .addBox(-2.0F, -3.0F, -4.0F, 4.0F, 3.0F, 7.0F, 0.0F, false);

        tail1 = new AdvancedModelBox(this, "tail1");
        tail1.setPos(0.0F, -1.75F, 2.95F);
        body.addChild(tail1);
        tail1.setTextureOffset(0, 11)
            .addBox(-1.5F, -1.25F, 0.05F, 3.0F, 3.0F, 7.0F, 0.0F, false);

        tail2 = new AdvancedModelBox(this, "tail2");
        tail2.setPos(0.0F, 0.45F, 7.05F);
        tail1.addChild(tail2);
        tail2.setTextureOffset(15, 16)
            .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 6.0F, 0.0F, false);

        neck1 = new AdvancedModelBox(this, "neck1");
        neck1.setPos(0.0F, -1.5F, -4.0F);
        body.addChild(neck1);
        neck1.setTextureOffset(18, 6)
            .addBox(-1.5F, -1.5F, -5.0F, 3.0F, 3.0F, 5.0F, 0.0F, false);

        neck2 = new AdvancedModelBox(this, "neck2");
        neck2.setPos(0.0F, 0.0F, -4.9F);
        neck1.addChild(neck2);
        neck2.setTextureOffset(12, 25)
            .addBox(-1.0F, -1.5F, -5.1F, 2.0F, 3.0F, 5.0F, 0.0F, false);

        head = new AdvancedModelBox(this, "head");
        head.setPos(0.0F, 0.0F, -5.0F);
        neck2.addChild(head);
        head.setTextureOffset(0, 22)
            .addBox(-2.0F, -1.0F, -3.8F, 4.0F, 2.0F, 4.0F, 0.0F, false);

        tongue = new AdvancedModelBox(this, "tongue");
        tongue.setPos(0.0F, 0.0F, -3.8F);
        head.addChild(tongue);
        tongue.setTextureOffset(0, 0)
            .addBox(-0.5F, 0.0F, -2.0F, 1.0F, 0.0F, 2.0F, 0.0F, false);
        this.updateDefaultPose();
        this.animator = ModelAnimator.create();
    }

    public void animate(IAnimatedEntity entity, float f, float f1, float f2, float f3, float f4) {
        this.resetToDefaultPose();
        animator.update(entity);
        animator.setAnimation(EntityRattlesnake.ANIMATION_BITE);
        animator.startKeyframe(7);
        animator.move(body, 0, 0, 2);
        animator.rotate(neck1, rad(-45), 0, 0);
        animator.rotate(neck2, rad(15), 0, 0);
        animator.rotate(tail1, 0, rad(15), 0);
        animator.rotate(tail2, 0, rad(-15), 0);
        animator.rotate(head, rad(20), 0, 0);
        animator.endKeyframe();
        animator.startKeyframe(5);
        animator.move(body, 0, 0, -2);

        animator.endKeyframe();
        animator.resetKeyframe(3);

    }

    @Override
    public void prepareMobModel(EntityRattlesnake entity, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        GL11.glPushMatrix();
        try {
            if (((EntityRattlesnake) entity).isChild()) {
                head.setScale(1.75F, 1.75F, 1.75F);
                head.setShouldScaleChildren(true);
                GL11.glScalef(0.35F, 0.35F, 0.35F);
                GL11.glTranslatef(0, 2.75F, 0.125F);
            }
            body.render(scale);
        } finally {
            head.setScale(1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scaleFactor, Entity entity) {
        setupAnim((EntityRattlesnake) entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
    }

    private static float rad(float degrees) {
        return degrees * (float) Math.PI / 180;
    }

    @Override
    public void setupAnim(EntityRattlesnake entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        this.resetToDefaultPose();
        animate(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float walkSpeed = 1.0F;
        float walkDegree = 0.4F;
        AdvancedModelBox[] bodyParts = new AdvancedModelBox[] { neck1, neck2, body, tail1, tail2 };
        float curlProgress = entity.prevCurlProgress + (entity.curlProgress - entity.prevCurlProgress) * partialTick;
        progressPositionPrev(body, curlProgress, 0, 0, 3, 5F);
        progressRotationPrev(body, curlProgress, 0, rad(-90), 0, 5F);
        progressRotationPrev(tail1, curlProgress, rad(-10), rad(-70), 0, 5F);
        progressRotationPrev(neck1, curlProgress, rad(-20), rad(60), 0, 5F);
        progressRotationPrev(neck2, curlProgress, rad(-20), rad(60), 0, 5F);
        progressRotationPrev(head, curlProgress, rad(20), rad(-30), rad(10), 5F);
        if (entity.randomTongueTick > 0) {
            tongue.showModel = true;
        } else {
            tongue.showModel = false;
        }
        this.walk(tongue, 1, 0.5F, false, 1F, 0f, ageInTicks, 1);
        if (entity.isRattling()) {
            progressRotationPrev(tail2, curlProgress, rad(70), rad(-60), 0, 5F);
            this.walk(tail2, 18, 0.1F, false, 1F, 0.2F, ageInTicks, 1);
            this.swing(tail2, 18, 0.1F, false, 0f, 0f, ageInTicks, 1);
        } else {
            progressRotationPrev(tail2, curlProgress, rad(10), rad(-90), 0, 5F);
        }
        ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 2, neck2, head);
        this.chainSwing(bodyParts, walkSpeed, walkDegree, -5, limbSwing, limbSwingAmount);
        if (entity.isTraceSnake() && entity.ticksExisted <= 1200
            && !Integer.valueOf(entity.ticksExisted)
                .equals(traceTicks.get(entity))) {
            traceTicks.put(entity, entity.ticksExisted);
            entity.trace(
                "MODEL",
                "partial=" + partialTick
                    + " limb="
                    + limbSwingAmount
                    + " netHeadYaw="
                    + netHeadYaw
                    + " bodyYaw="
                    + body.rotateAngleY
                    + " headYaw="
                    + head.rotateAngleY
                    + " curl="
                    + curlProgress
                    + " animation="
                    + entity.getAnimationTick());
        }
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(body);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(body, tail1, tail2, neck1, neck2, head, tongue);
    }

    public void setRotationAngle(AdvancedModelBox AdvancedModelBox, float x, float y, float z) {
        AdvancedModelBox.rotateAngleX = x;
        AdvancedModelBox.rotateAngleY = y;
        AdvancedModelBox.rotateAngleZ = z;
    }
}
