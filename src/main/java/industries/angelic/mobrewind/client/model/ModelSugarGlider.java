/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntitySugarGlider;

/** Alex's Mobs' sugar glider model: walking, gliding with its membranes spread, foraging and sitting. */
public class ModelSugarGlider extends AdvancedEntityModel<EntitySugarGlider> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox leftArm;
    private final AdvancedModelBox rightArm;
    private final AdvancedModelBox leftLeg;
    private final AdvancedModelBox rightLeg;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox head;
    private final AdvancedModelBox leftEar;
    private final AdvancedModelBox rightEar;

    public ModelSugarGlider() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -2.0F, -1.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-2.0F, -1.0F, -3.0F, 4.0F, 3.0F, 7.0F, 0.0F, false);
        leftArm = new AdvancedModelBox(this, "leftArm");
        leftArm.setRotationPoint(1.0F, 1.0F, -3.0F);
        body.addChild(leftArm);
        setRotationAngle(leftArm, 0.0F, 0.0F, 0.20944F);
        leftArm.setTextureOffset(12, 11)
            .addBox(-1.0F, 0.0F, -2.0F, 6.0F, 0.0F, 6.0F, 0.0F, false);
        rightArm = new AdvancedModelBox(this, "rightArm");
        rightArm.setRotationPoint(-1.0F, 1.0F, -3.0F);
        body.addChild(rightArm);
        setRotationAngle(rightArm, 0.0F, 0.0F, -0.20944F);
        rightArm.setTextureOffset(12, 11)
            .addBox(-5.0F, 0.0F, -2.0F, 6.0F, 0.0F, 6.0F, 0.0F, true);
        leftLeg = new AdvancedModelBox(this, "leftLeg");
        leftLeg.setRotationPoint(1.0F, 1.0F, 3.0F);
        body.addChild(leftLeg);
        setRotationAngle(leftLeg, 0.0F, 0.0F, 0.20944F);
        leftLeg.setTextureOffset(15, 0)
            .addBox(-1.0F, 0.0F, -2.0F, 6.0F, 0.0F, 5.0F, 0.0F, false);
        rightLeg = new AdvancedModelBox(this, "rightLeg");
        rightLeg.setRotationPoint(-1.0F, 1.0F, 3.0F);
        body.addChild(rightLeg);
        setRotationAngle(rightLeg, 0.0F, 0.0F, -0.20944F);
        rightLeg.setTextureOffset(15, 0)
            .addBox(-5.0F, 0.0F, -2.0F, 6.0F, 0.0F, 5.0F, 0.0F, true);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, 0.0F, 4.0F);
        body.addChild(tail);
        tail.setTextureOffset(0, 11)
            .addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 8.0F, 0.0F, false);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, 0.0F, -3.0F);
        body.addChild(head);
        head.setTextureOffset(17, 18)
            .addBox(-2.5F, -2.0F, -4.0F, 5.0F, 4.0F, 4.0F, 0.0F, false);
        head.setTextureOffset(0, 22)
            .addBox(-1.5F, 0.0F, -5.0F, 3.0F, 2.0F, 1.0F, 0.0F, false);
        leftEar = new AdvancedModelBox(this, "leftEar");
        leftEar.setRotationPoint(2.2F, -1.6F, -2.9F);
        head.addChild(leftEar);
        setRotationAngle(leftEar, 0.0F, -0.6109F, 0.0F);
        leftEar.setTextureOffset(0, 0)
            .addBox(0.0F, -2.0F, 0.0F, 2.0F, 2.0F, 1.0F, 0.0F, false);
        rightEar = new AdvancedModelBox(this, "rightEar");
        rightEar.setRotationPoint(-2.2F, -1.6F, -2.9F);
        head.addChild(rightEar);
        setRotationAngle(rightEar, 0.0F, 0.6109F, 0.0F);
        rightEar.setTextureOffset(0, 0)
            .addBox(-2.0F, -2.0F, 0.0F, 2.0F, 2.0F, 1.0F, 0.0F, true);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, head, leftArm, rightArm, leftEar, rightEar, tail, leftLeg, rightLeg);
    }

    @Override
    public void setupAnim(EntitySugarGlider entityIn, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float idleSpeed = 0.1F;
        float idleDegree = 0.25F;
        float walkSpeed = 0.9F;
        float walkDegree = 0.5F;
        float glideSpeed = 1.3F;
        float glideDegree = 0.6F;
        float partialTick = ageInTicks - (float) entityIn.ticksExisted;
        float glideProgress = entityIn.prevGlideProgress
            + (entityIn.glideProgress - entityIn.prevGlideProgress) * partialTick;
        float sitProgress = entityIn.prevSitProgress + (entityIn.sitProgress - entityIn.prevSitProgress) * partialTick;
        float forageProgress = entityIn.prevForageProgress
            + (entityIn.forageProgress - entityIn.prevForageProgress) * partialTick;
        float glideSwingAmount = glideProgress * 0.2F;
        float walkSwingAmount = (1.0F - glideSwingAmount) * limbSwingAmount;
        progressRotationPrev(body, glideProgress, rad(-15.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, glideProgress, rad(12.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, glideProgress, rad(12.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftArm, glideProgress, 0.0F, 0.0F, rad(-20.0), 5.0F);
        progressRotationPrev(leftLeg, glideProgress, 0.0F, 0.0F, rad(-20.0), 5.0F);
        progressRotationPrev(rightArm, glideProgress, 0.0F, 0.0F, rad(20.0), 5.0F);
        progressRotationPrev(rightLeg, glideProgress, 0.0F, 0.0F, rad(20.0), 5.0F);
        progressPositionPrev(body, glideProgress, 0.0F, -2.0F, 2.0F, 5.0F);
        progressPositionPrev(leftArm, glideProgress, 2.0F, 0.0F, 0.0F, 5.0F);
        progressPositionPrev(rightArm, glideProgress, -2.0F, 0.0F, 0.0F, 5.0F);
        progressPositionPrev(leftLeg, glideProgress, 2.0F, 0.0F, 0.0F, 5.0F);
        progressPositionPrev(rightLeg, glideProgress, -2.0F, 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, forageProgress, rad(35.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, forageProgress, rad(10.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(head, forageProgress, 0.0F, -1.0F, 1.0F, 5.0F);
        progressRotationPrev(body, sitProgress, rad(-170.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, sitProgress, rad(-50.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, sitProgress, rad(150.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftArm, sitProgress, 0.0F, 0.0F, rad(20.0), 5.0F);
        progressRotationPrev(leftLeg, sitProgress, 0.0F, 0.0F, rad(20.0), 5.0F);
        progressRotationPrev(rightArm, sitProgress, 0.0F, 0.0F, rad(-20.0), 5.0F);
        progressRotationPrev(rightLeg, sitProgress, 0.0F, 0.0F, rad(-20.0), 5.0F);
        progressPositionPrev(body, sitProgress, 0.0F, 1.0F, 1.0F, 5.0F);
        progressPositionPrev(head, sitProgress, 0.0F, 2.0F, -2.0F, 5.0F);
        flap(rightEar, idleSpeed, idleDegree, false, 0.0F, -0.05F, ageInTicks, 1.0F);
        flap(leftEar, idleSpeed, idleDegree, true, 0.0F, -0.05F, ageInTicks, 1.0F);
        swing(leftArm, walkSpeed, walkDegree, false, 1.5F, -0.2F, limbSwing, walkSwingAmount);
        swing(leftLeg, walkSpeed, walkDegree, true, 1.5F, -0.2F, limbSwing, walkSwingAmount);
        swing(rightArm, walkSpeed, walkDegree, false, 1.5F, -0.2F, limbSwing, walkSwingAmount);
        swing(rightLeg, walkSpeed, walkDegree, true, 1.5F, -0.2F, limbSwing, walkSwingAmount);
        swing(tail, walkSpeed, walkDegree, true, 0.0F, 0.0F, limbSwing, walkSwingAmount);
        bob(head, walkSpeed * 0.5F, walkDegree, true, limbSwing, walkSwingAmount);
        flap(leftArm, glideSpeed, glideDegree * 0.1F, true, 0.0F, -0.05F, ageInTicks, glideSwingAmount);
        flap(leftLeg, glideSpeed, glideDegree * 0.1F, true, 0.0F, -0.05F, ageInTicks, glideSwingAmount);
        flap(rightArm, glideSpeed, glideDegree * 0.1F, false, 0.0F, 0.05F, ageInTicks, glideSwingAmount);
        flap(rightLeg, glideSpeed, glideDegree * 0.1F, false, 0.0F, 0.05F, ageInTicks, glideSwingAmount);
        swing(head, glideSpeed * 0.2F, glideDegree * 0.4F, false, 0.0F, 0.0F, ageInTicks, glideSwingAmount);
        swing(body, glideSpeed * 0.2F, glideDegree * 0.4F, true, 1.0F, 0.0F, ageInTicks, glideSwingAmount);
        swing(tail, glideSpeed * 0.2F, glideDegree, true, -1.0F, 0.0F, ageInTicks, glideSwingAmount);
        bob(head, 1.0F, 0.6F, false, ageInTicks, forageProgress * 0.2F);
        swing(head, 0.5F, 0.6F, true, -1.0F, 0.0F, ageInTicks, forageProgress * 0.2F);
        if (forageProgress == 0.0F) {
            ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1.2F, head);
        }
        if (glideProgress > 0) WingClearance.apply(entityIn, ageInTicks, 1, leftArm, rightArm, leftLeg, rightLeg);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntitySugarGlider) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                float f = 1.35F;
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
