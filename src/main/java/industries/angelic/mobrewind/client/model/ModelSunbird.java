/*
 * Derived from Alex's Mobs, Copyright (c) AlexModGuy and contributors.
 * SPDX-License-Identifier: LGPL-3.0-only
 * Modified for Minecraft 1.7.10 by the Mob Rewind contributors.
 */
package industries.angelic.mobrewind.client.model;

import java.util.Arrays;
import java.util.Collections;

import net.minecraft.entity.Entity;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;

import industries.angelic.mobrewind.MobRewind;
import industries.angelic.mobrewind.common.entity.EntitySunbird;

public final class ModelSunbird extends AdvancedEntityModel<EntitySunbird> {

    public final AdvancedModelBox root;
    public final AdvancedModelBox body;
    public final AdvancedModelBox neck;
    public final AdvancedModelBox head;
    public final AdvancedModelBox hair;
    public final AdvancedModelBox leftWing;
    public final AdvancedModelBox leftWing1;
    public final AdvancedModelBox leftWing2;
    public final AdvancedModelBox rightWing;
    public final AdvancedModelBox rightWing1;
    public final AdvancedModelBox rightWing2;
    public final AdvancedModelBox tail1;
    public final AdvancedModelBox tail2;
    public final AdvancedModelBox leftLeg;
    public final AdvancedModelBox leftFoot;
    public final AdvancedModelBox rightLeg;
    public final AdvancedModelBox rightFoot;
    private float partialTick;
    private int lastTraceEntity = -1;
    private int lastTraceTick = -1;

    public ModelSunbird() {
        textureWidth = 256;
        textureHeight = 256;
        texWidth = 256;
        texHeight = 256;

        root = box("root", 0, 24, 0);
        body = box("body", 0, -13, 0);
        root.addChild(body);
        body.setTextureOffset(106, 38)
            .addBox(-7, -5, -11, 14, 12, 23, 0, false);

        neck = box("neck", 0, -1, -12);
        body.addChild(neck);
        neck.setTextureOffset(0, 38)
            .addBox(-3, -3, -12, 6, 6, 13, 0, false);

        head = box("head", 0, 1, -13);
        neck.addChild(head);
        head.setTextureOffset(0, 0)
            .addBox(-4, -5, -7, 8, 8, 8, 0, false);
        head.setTextureOffset(12, 17)
            .addBox(-2, -2, -12, 4, 3, 5, 0, false);
        head.setTextureOffset(0, 0)
            .addBox(-1, 1, -12, 2, 1, 1, 0, false);

        hair = box("hair", 0, -5, 0);
        head.addChild(hair);
        hair.setTextureOffset(0, 17)
            .addBox(0, -8, -9, 0, 8, 11, 0, false);

        leftWing = box("left_wing", 8, -3, -8);
        body.addChild(leftWing);
        leftWing.setTextureOffset(0, 119)
            .addBox(-1, -3, -5.2F, 15, 5, 6, 0, false);
        leftWing1 = box("left_wing1", 0, -1, 0);
        leftWing.addChild(leftWing1);
        leftWing1.setTextureOffset(103, 80)
            .addBox(-1, 0, -8, 33, 0, 37, 0, false);
        leftWing2 = box("left_wing2", 32, 0, 0);
        leftWing1.addChild(leftWing2);
        leftWing2.setTextureOffset(0, 0)
            .addBox(0, 0, -8, 50, 0, 37, 0, false);

        rightWing = box("right_wing", -8, -3, -8);
        body.addChild(rightWing);
        rightWing.setTextureOffset(0, 119)
            .addBox(-14, -3, -5.2F, 15, 5, 6, 0, true);
        rightWing1 = box("right_wing1", 0, -1, 0);
        rightWing.addChild(rightWing1);
        rightWing1.setTextureOffset(103, 80)
            .addBox(-32, 0, -8, 33, 0, 37, 0, true);
        rightWing2 = box("right_wing2", -32, 0, 0);
        rightWing1.addChild(rightWing2);
        rightWing2.setTextureOffset(0, 0)
            .addBox(-50, 0, -8, 50, 0, 37, 0, true);

        tail1 = box("tail1", 0, -5, 12);
        body.addChild(tail1);
        tail1.setTextureOffset(0, 80)
            .addBox(-23, 0, 0, 32, 0, 38, 0, false);
        tail2 = box("tail2", -6, 0, 38);
        tail1.addChild(tail2);
        tail2.setTextureOffset(0, 38)
            .addBox(-16, 0, 0, 32, 0, 41, 0, false);

        leftLeg = box("left_leg", 3, 8, 8);
        body.addChild(leftLeg);
        leftLeg.setTextureOffset(0, 58)
            .addBox(-2, -1, -5, 5, 4, 8, 0, false);
        leftFoot = box("left_foot", 0.5F, 3, -2);
        leftLeg.addChild(leftFoot);
        setRotation(leftFoot, 0.0436F, 0, 0);
        leftFoot.setTextureOffset(22, 66)
            .addBox(-2, 0, -5, 4, 3, 5, 0, false);

        rightLeg = box("right_leg", -3, 8, 8);
        body.addChild(rightLeg);
        rightLeg.setTextureOffset(0, 58)
            .addBox(-3, -1, -5, 5, 4, 8, 0, true);
        rightFoot = box("right_foot", -0.5F, 3, -2);
        rightLeg.addChild(rightFoot);
        setRotation(rightFoot, 0.0436F, 0, 0);
        rightFoot.setTextureOffset(22, 66)
            .addBox(-2, 0, -5, 4, 3, 5, 0, true);
        updateDefaultPose();
    }

    @Override
    public void prepareMobModel(EntitySunbird sunbird, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
        root.render(scale);
    }

    @Override
    public void setupAnim(EntitySunbird sunbird, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float flySpeed = 0.2F;
        float flyDegree = 0.6F;
        flap(rightWing, flySpeed, flyDegree, false, 0, 0, ageInTicks, 1);
        flap(leftWing, flySpeed, flyDegree, true, 0, 0, ageInTicks, 1);
        flap(rightWing2, flySpeed, flyDegree, false, -1.2F, 0, ageInTicks, 1);
        flap(leftWing2, flySpeed, flyDegree, true, -1.2F, 0, ageInTicks, 1);
        swing(tail1, flySpeed, flyDegree * 0.1F, false, 1, 0, ageInTicks, 1);
        walk(tail1, flySpeed, flyDegree * 0.2F, false, 1, 0, limbSwing, limbSwingAmount);
        walk(leftLeg, flySpeed, flyDegree * 0.2F, false, 3, 0, limbSwing, limbSwingAmount);
        walk(rightLeg, flySpeed, flyDegree * 0.2F, false, 3, 0, limbSwing, limbSwingAmount);
        bob(body, flySpeed, flyDegree * 6, false, limbSwing, limbSwingAmount);
        ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1, neck, head);
        float pitch = sunbird.prevBirdPitch + (sunbird.birdPitch - sunbird.prevBirdPitch) * partialTick;
        body.rotateAngleX = pitch * (float) Math.PI / 180F;

        boolean hitTrace = sunbird.isHitTraceActive();
        if ((hitTrace || sunbird.isTraceSunbird() && sunbird.ticksExisted <= 1200)
            && (lastTraceEntity != sunbird.getEntityId() || lastTraceTick != sunbird.ticksExisted)) {
            lastTraceEntity = sunbird.getEntityId();
            lastTraceTick = sunbird.ticksExisted;
            MobRewind.LOG.info(
                (hitTrace ? "[SUNHIT17]" : "[SUNTRACE17]")
                    + " MODEL id={} name={} tick={} input=(limb={}/{},age={},netHeadYaw={},headPitch={},partial={}) entityYaw=(prev={},travel={},prevBody={},body={},prevHead={},head={}) birdPitch={}->{} bodyPos=({},{},{}) bodyRot=({},{},{}) neckRot=({},{},{}) headRot=({},{},{}) wings=({},{},{},{})",
                sunbird.getEntityId(),
                sunbird.getCustomNameTag(),
                sunbird.ticksExisted,
                limbSwing,
                limbSwingAmount,
                ageInTicks,
                netHeadYaw,
                headPitch,
                partialTick,
                sunbird.prevRotationYaw,
                sunbird.rotationYaw,
                sunbird.prevRenderYawOffset,
                sunbird.renderYawOffset,
                sunbird.prevRotationYawHead,
                sunbird.rotationYawHead,
                sunbird.prevBirdPitch,
                sunbird.birdPitch,
                body.rotationPointX,
                body.rotationPointY,
                body.rotationPointZ,
                body.rotateAngleX,
                body.rotateAngleY,
                body.rotateAngleZ,
                neck.rotateAngleX,
                neck.rotateAngleY,
                neck.rotateAngleZ,
                head.rotateAngleX,
                head.rotateAngleY,
                head.rotateAngleZ,
                leftWing.rotateAngleZ,
                leftWing2.rotateAngleZ,
                rightWing.rotateAngleZ,
                rightWing2.rotateAngleZ);
        }
        WingClearance.apply(sunbird, ageInTicks, 1, leftWing, rightWing);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
        float headPitch, float scaleFactor, Entity entity) {
        setupAnim((EntitySunbird) entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return Collections.<BasicModelPart>singletonList(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return Arrays.asList(
            root,
            body,
            neck,
            head,
            hair,
            leftWing,
            leftWing1,
            leftWing2,
            rightWing,
            rightWing1,
            rightWing2,
            tail1,
            tail2,
            leftLeg,
            leftFoot,
            rightLeg,
            rightFoot);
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
}
