/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntitySkunk;

/** Alex's Mobs' skunk model: it walks, and stands on its forepaws to spray. */
public class ModelSkunk extends AdvancedEntityModel<EntitySkunk> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox leftLeg;
    private final AdvancedModelBox rightLeg;
    private final AdvancedModelBox leftArm;
    private final AdvancedModelBox rightArm;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox head;

    public ModelSkunk() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -3.0F, 0.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-3.5F, -4.0F, -4.5F, 7.0F, 6.0F, 9.0F, 0.0F, false);
        leftLeg = new AdvancedModelBox(this, "leftLeg");
        leftLeg.setRotationPoint(4.0F, 2.0F, 4.0F);
        body.addChild(leftLeg);
        setRotationAngle(leftLeg, 0.0F, -0.7418F, 0.0F);
        leftLeg.setTextureOffset(0, 33)
            .addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 4.0F, 0.0F, false);
        rightLeg = new AdvancedModelBox(this, "rightLeg");
        rightLeg.setRotationPoint(-4.0F, 2.0F, 4.0F);
        body.addChild(rightLeg);
        setRotationAngle(rightLeg, 0.0F, 0.7418F, 0.0F);
        rightLeg.setTextureOffset(0, 33)
            .addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 4.0F, 0.0F, true);
        leftArm = new AdvancedModelBox(this, "leftArm");
        leftArm.setRotationPoint(3.5F, 2.0F, -3.0F);
        body.addChild(leftArm);
        setRotationAngle(leftArm, 0.0F, -0.5672F, 0.0F);
        leftArm.setTextureOffset(32, 31)
            .addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 4.0F, 0.0F, false);
        rightArm = new AdvancedModelBox(this, "rightArm");
        rightArm.setRotationPoint(-3.5F, 2.0F, -3.0F);
        body.addChild(rightArm);
        setRotationAngle(rightArm, 0.0F, 0.5672F, 0.0F);
        rightArm.setTextureOffset(32, 31)
            .addBox(-1.0F, -1.0F, -3.0F, 2.0F, 2.0F, 4.0F, 0.0F, true);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, -1.0F, 4.5F);
        body.addChild(tail);
        tail.setTextureOffset(0, 16)
            .addBox(-3.0F, -10.0F, 0.0F, 6.0F, 12.0F, 4.0F, 0.0F, false);
        tail.setTextureOffset(21, 16)
            .addBox(-3.0F, -10.0F, 4.0F, 6.0F, 7.0F, 5.0F, 0.0F, false);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, 0.0F, -5.5F);
        body.addChild(head);
        head.setTextureOffset(24, 0)
            .addBox(-3.0F, -2.0F, -3.0F, 6.0F, 4.0F, 4.0F, 0.0F, false);
        head.setTextureOffset(21, 29)
            .addBox(-2.0F, 0.0F, -6.0F, 4.0F, 2.0F, 3.0F, 0.0F, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, leftArm, rightArm, leftLeg, rightLeg, tail, head);
    }

    @Override
    public void setupAnim(EntitySkunk entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float idleSpeed = 0.1F;
        float idleDegree = 0.15F;
        float walkSpeed = 1.25F;
        float walkDegree = 0.5F;
        float partialTicks = ageInTicks - (float) entity.ticksExisted;
        float sprayProgress = entity.prevSprayProgress
            + (entity.sprayProgress - entity.prevSprayProgress) * partialTicks;
        float legsStill = Math.max(sprayProgress * 0.2F, limbSwingAmount);
        progressRotationPrev(leftArm, sprayProgress, rad(80.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightArm, sprayProgress, rad(80.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftLeg, sprayProgress, rad(100.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightLeg, sprayProgress, rad(100.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, sprayProgress, rad(30.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(body, sprayProgress, 0.0F, -2.4F, 0.0F, 5.0F);
        progressPositionPrev(tail, sprayProgress, 0.0F, -2.0F, -1.0F, 5.0F);
        walk(body, 0.5F, 0.2F, true, 4.0F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        swing(body, 0.5F, 0.2F, true, 1.5F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        walk(head, 0.5F, 0.2F, false, 4.0F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        swing(head, 0.5F, 0.2F, false, 1.5F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        walk(leftArm, 0.5F, 0.2F, false, 4.0F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        swing(leftArm, 0.5F, 0.2F, false, 1.5F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        walk(rightArm, 0.5F, 0.2F, false, 4.0F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        swing(rightArm, 0.5F, 0.2F, false, 1.5F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        walk(leftLeg, 0.5F, 0.2F, false, 4.0F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        swing(leftLeg, 0.5F, 0.2F, false, 1.5F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        walk(rightLeg, 0.5F, 0.2F, false, 4.0F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        swing(rightLeg, 0.5F, 0.2F, false, 1.5F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        flap(tail, 0.5F, 0.5F, false, 2.5F, 0.0F, ageInTicks, sprayProgress * 0.2F);
        walk(tail, idleSpeed, idleDegree, false, 1.0F, 0.0F, ageInTicks, 1.0F);
        progressRotationPrev(leftArm, Math.min(legsStill, 0.5F), 0.0F, rad(30.0), 0.0F, 0.5F);
        progressRotationPrev(rightArm, Math.min(legsStill, 0.5F), 0.0F, rad(-30.0), 0.0F, 0.5F);
        progressRotationPrev(leftLeg, Math.min(legsStill, 0.5F), 0.0F, rad(40.0), 0.0F, 0.5F);
        progressRotationPrev(rightLeg, Math.min(legsStill, 0.5F), 0.0F, rad(-40.0), 0.0F, 0.5F);
        progressPositionPrev(head, Math.min(legsStill, 0.5F), 0.0F, -1.0F, 0.0F, 0.5F);
        swing(body, walkSpeed, walkDegree * 0.5F, false, 3.0F, 0.0F, limbSwing, limbSwingAmount);
        swing(head, walkSpeed, walkDegree * 0.5F, true, 2.0F, 0.0F, limbSwing, limbSwingAmount);
        swing(tail, walkSpeed, walkDegree * 0.5F, false, 4.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(tail, walkSpeed, walkDegree * 0.2F, true, 2.0F, 0.3F, limbSwing, limbSwingAmount);
        walk(leftArm, walkSpeed, walkDegree * 1.2F, true, -2.5F, -0.2F, limbSwing, limbSwingAmount);
        walk(rightArm, walkSpeed, walkDegree * 1.2F, false, -2.5F, 0.2F, limbSwing, limbSwingAmount);
        walk(rightLeg, walkSpeed, walkDegree * 1.2F, true, -2.5F, -0.2F, limbSwing, limbSwingAmount);
        walk(leftLeg, walkSpeed, walkDegree * 1.2F, false, -2.5F, 0.2F, limbSwing, limbSwingAmount);
        flap(body, walkSpeed, walkSpeed * 0.3F, false, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        flap(rightLeg, walkSpeed, walkSpeed * 0.3F, true, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        flap(leftLeg, walkSpeed, walkSpeed * 0.3F, true, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        flap(rightArm, walkSpeed, walkSpeed * 0.3F, true, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        flap(leftArm, walkSpeed, walkSpeed * 0.3F, true, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        flap(head, walkSpeed, walkSpeed * 0.3F, true, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        flap(tail, walkSpeed, walkSpeed * 0.2F, true, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1.2F, head);
        float leftLegS = (float) (Math.sin((limbSwing * walkSpeed) - 2.5) * limbSwingAmount * walkDegree
            - (limbSwingAmount * walkDegree));
        float rightLegS = (float) (Math.sin(-((limbSwing * walkSpeed)) + 2.5) * limbSwingAmount * walkDegree
            - (limbSwingAmount * walkDegree));
        rightArm.rotationPointY += 3.0F * leftLegS;
        leftArm.rotationPointY += 3.0F * rightLegS;
        rightArm.rotationPointZ += 1.0F * leftLegS;
        leftArm.rotationPointZ += 1.0F * rightLegS;
        leftLeg.rotationPointY += 3.0F * leftLegS;
        rightLeg.rotationPointY += 3.0F * rightLegS;
        leftLeg.rotationPointZ += 1.0F * leftLegS;
        rightLeg.rotationPointZ += 1.0F * rightLegS;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntitySkunk) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                head.setScale(1.5F, 1.5F, 1.5F);
                GL11.glScalef(0.65F, 0.65F, 0.65F);
                GL11.glTranslatef(0.0F, 0.815F, 0.125F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
            if (isChild) head.setScale(1.0F, 1.0F, 1.0F);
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
