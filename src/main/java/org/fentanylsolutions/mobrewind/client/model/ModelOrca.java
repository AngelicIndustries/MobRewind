/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package org.fentanylsolutions.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.Entity;

import org.fentanylsolutions.mobrewind.MobRewind;
import org.fentanylsolutions.mobrewind.common.entity.EntityOrca;
import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.ModelAnimator;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

public final class ModelOrca extends AdvancedEntityModel<EntityOrca> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox topFin;
    public final AdvancedModelBox leftFin;
    public final AdvancedModelBox rightFin;
    public final AdvancedModelBox tail1;
    public final AdvancedModelBox tail2;
    public final AdvancedModelBox tailEnd;
    public final AdvancedModelBox head;
    public final AdvancedModelBox jaw;

    private final ModelAnimator animator = ModelAnimator.create();
    private int lastTraceEntity = -1;
    private int lastTraceTick = -1;

    public ModelOrca() {
        // AdvancedModelBox reads Citadel's dimensions, not ModelBase's vanilla textureWidth/textureHeight fields.
        // Leaving these at their 64x32 defaults makes the mostly-transparent 256x256 Orca atlas look exploded.
        texWidth = 256;
        texHeight = 256;

        root = box("root", 0, 24, 0);

        body = box("body", 0, -1.3333F, -0.0833F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-9, -14.6667F, -16.9167F, 18, 16, 33, 0, false);

        topFin = box("fintop", 0, -14.6667F, -2.4167F);
        body.addChild(topFin);
        setRotation(topFin, -0.2182F, 0, 0);
        topFin.setTextureOffset(0, 0)
            .addBox(-1, -16, -1.5F, 2, 18, 8, 0, false);

        leftFin = box("fin_left", 8.5F, -0.1667F, -8.9167F);
        body.addChild(leftFin);
        setRotation(leftFin, -0.6109F, 1.2217F, 0);
        leftFin.setTextureOffset(0, 92)
            .addBox(-7.5F, -1.5F, -3, 12, 2, 17, 0, false);

        rightFin = box("fin_right", -8.5F, -0.1667F, -8.9167F);
        body.addChild(rightFin);
        setRotation(rightFin, -0.6109F, -1.2217F, 0);
        rightFin.setTextureOffset(0, 92)
            .addBox(-4.5F, -1.5F, -3, 12, 2, 17, 0, true);

        tail1 = box("tail1", 0, -5.9167F, 15.5833F);
        body.addChild(tail1);
        tail1.setTextureOffset(70, 0)
            .addBox(-7, -6.75F, 0.5F, 14, 13, 18, 0, false);

        tail2 = box("tail2", 0, 0.25F, 16.5F);
        tail1.addChild(tail2);
        tail2.setTextureOffset(43, 97)
            .addBox(-5, -4, 2, 10, 9, 16, 0, false);

        tailEnd = box("tailend", 0, 0.5F, 16.5F);
        tail2.addChild(tailEnd);
        tailEnd.setTextureOffset(0, 50)
            .addBox(-16, -1, -2.5F, 32, 2, 13, 0, false);

        head = box("head", 0, -5.6667F, -16.9167F);
        body.addChild(head);
        head.setTextureOffset(71, 71)
            .addBox(-8, -8, -17, 16, 8, 17, 0, false);
        head.setTextureOffset(96, 97)
            .addBox(-7, 0, -15, 14, 1, 15, 0, false);

        jaw = box("jaw", 0, 1, 0);
        head.addChild(jaw);
        jaw.setTextureOffset(73, 50)
            .addBox(-7, -2, -15, 14, 1, 18, 0, false);
        jaw.setTextureOffset(0, 66)
            .addBox(-8, -1, -16, 16, 6, 19, 0, false);
        updateDefaultPose();
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        if (((EntityOrca) entity).isChild()) {
            GL11.glPushMatrix();
            GL11.glScalef(0.35F, 0.35F, 0.35F);
            GL11.glTranslatef(0, 2.75F, 0.125F);
            root.render(scale);
            GL11.glPopMatrix();
        } else root.render(scale);
    }

    @Override
    public void setupAnim(EntityOrca orca, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch) {
        resetToDefaultPose();
        animate(orca);
        float swimSpeed = 0.2F;
        float swimDegree = 0.4F;
        AdvancedModelBox[] tail = { tail1, tail2, tailEnd };
        walk(body, swimSpeed, swimDegree * 0.2F, true, 0, 0, limbSwing, limbSwingAmount);
        bob(body, swimSpeed, swimDegree * 5, false, limbSwing, limbSwingAmount);
        chainWave(tail, swimSpeed, swimDegree, 0.2F, limbSwing, limbSwingAmount);
        swing(leftFin, swimSpeed, swimDegree * 0.2F, true, 0, 0, limbSwing, limbSwingAmount);
        swing(rightFin, swimSpeed, swimDegree * 0.2F, true, 0, 0, limbSwing, limbSwingAmount);
        flap(leftFin, swimSpeed, swimDegree * 1.4F, true, 3, 0, limbSwing, limbSwingAmount);
        flap(rightFin, swimSpeed, swimDegree * 1.4F, false, 3, 0, limbSwing, limbSwingAmount);
        body.rotateAngleX += headPitch * (float) Math.PI / 180;
        body.rotateAngleY += netHeadYaw * (float) Math.PI / 180;
        if (orca.motionX * orca.motionX + orca.motionZ * orca.motionZ > 1.0E-7D) {
            body.rotateAngleX += -0.05F + -0.05F * (float) Math.cos(ageInTicks * 0.3F);
            tail1.rotateAngleX += -0.1F * (float) Math.cos(ageInTicks * 0.3F);
            tailEnd.rotateAngleX += -0.2F * (float) Math.cos(ageInTicks * 0.3F);
        }
        if (orca.isTraceOrca() && orca.ticksExisted <= 1200
            && (lastTraceEntity != orca.getEntityId() || lastTraceTick != orca.ticksExisted)) {
            lastTraceEntity = orca.getEntityId();
            lastTraceTick = orca.ticksExisted;
            MobRewind.LOG.info(
                "[ORCATRACE17] MODEL id={} name={} tick={} input=(limb={}/{},age={},netHeadYaw={},headPitch={}) entityYaw=(prev={},travel={},body={},head={}) bodyRot=({},{},{}) bodyPos=({},{},{}) jawX={} tail=({},{},{})",
                orca.getEntityId(),
                orca.getCustomNameTag(),
                orca.ticksExisted,
                limbSwing,
                limbSwingAmount,
                ageInTicks,
                netHeadYaw,
                headPitch,
                orca.prevRotationYaw,
                orca.rotationYaw,
                orca.renderYawOffset,
                orca.rotationYawHead,
                body.rotateAngleX,
                body.rotateAngleY,
                body.rotateAngleZ,
                body.rotationPointX,
                body.rotationPointY,
                body.rotationPointZ,
                jaw.rotateAngleX,
                tail1.rotateAngleX,
                tail2.rotateAngleX,
                tailEnd.rotateAngleX);
        }
    }

    private void animate(EntityOrca orca) {
        animator.update(orca);
        animator.setAnimation(EntityOrca.ANIMATION_BITE);
        animator.startKeyframe(5);
        animator.move(body, 0, 0, -5);
        animator.rotate(head, rad(-25), 0, 0);
        animator.rotate(jaw, rad(60), 0, 0);
        animator.endKeyframe();
        animator.resetKeyframe(3);

        animator.setAnimation(EntityOrca.ANIMATION_TAILSWING);
        animator.startKeyframe(5);
        animator.move(body, 0, -6, 15);
        animator.rotate(body, rad(-140), 0, 0);
        animator.rotate(tail1, rad(-35), 0, 0);
        animator.rotate(tail2, rad(-35), 0, 0);
        animator.rotate(tailEnd, rad(-25), 0, 0);
        animator.endKeyframe();
        animator.setStaticKeyframe(3);
        animator.resetKeyframe(12);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scaleFactor, Entity entity) {
        setupAnim((EntityOrca) entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.<BasicModelPart>singletonList(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays.asList(root, body, topFin, leftFin, rightFin, tail1, tail2, tailEnd, head, jaw);
    }

    private AdvancedModelBox box(String name, float x, float y, float z) {
        AdvancedModelBox box = new AdvancedModelBox(this, name);
        box.setRotationPoint(x, y, z);
        return box;
    }

    private static void setRotation(AdvancedModelBox box, float x, float y, float z) {
        box.rotateAngleX = x;
        box.rotateAngleY = y;
        box.rotateAngleZ = z;
    }

    private static float rad(float degrees) {
        return degrees * (float) Math.PI / 180;
    }
}
