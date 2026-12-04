/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityManedWolf;

/** Alex's Mobs' maned wolf model: long legs, twitching ears, a dance and a stench-shaking shudder. */
public class ModelManedWolf extends AdvancedEntityModel<EntityManedWolf> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox neck;
    private final AdvancedModelBox head_pivot;
    private final AdvancedModelBox head;
    private final AdvancedModelBox left_ear_pivot;
    private final AdvancedModelBox right_ear_pivot;
    private final AdvancedModelBox left_ear;
    private final AdvancedModelBox right_ear;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox left_arm;
    private final AdvancedModelBox right_arm;
    private final AdvancedModelBox left_leg;
    private final AdvancedModelBox right_leg;

    public ModelManedWolf() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -17.0F, 2.0F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-3.0F, -4.0F, -10.0F, 6.0F, 8.0F, 17.0F, 0.0F, false);
        body.setTextureOffset(0, 26)
            .addBox(-3.5F, -4.4F, -10.1F, 7.0F, 5.0F, 8.0F, 0.0F, false);
        neck = new AdvancedModelBox(this, "neck");
        neck.setRotationPoint(0.0F, -1.0F, -9.0F);
        body.addChild(neck);
        setRotationAngle(neck, -0.6545F, 0.0F, 0.0F);
        neck.setTextureOffset(30, 0)
            .addBox(-2.5F, -3.0F, -6.0F, 5.0F, 5.0F, 7.0F, 0.0F, false);
        neck.setTextureOffset(42, 39)
            .addBox(-1.5F, -6.0F, -5.0F, 3.0F, 3.0F, 6.0F, 0.0F, false);
        head_pivot = new AdvancedModelBox(this, "head_pivot");
        head_pivot.setRotationPoint(0.0F, -0.8F, -6.0F);
        neck.addChild(head_pivot);
        setRotationAngle(head_pivot, 0.6545F, 0.0F, 0.0F);
        head = new AdvancedModelBox(this, "head");
        head_pivot.addChild(head);
        head.setTextureOffset(0, 40)
            .addBox(-3.0F, -2.0F, -4.0F, 6.0F, 5.0F, 5.0F, 0.0F, false);
        head.setTextureOffset(44, 22)
            .addBox(-1.5F, 0.0F, -8.0F, 3.0F, 3.0F, 4.0F, 0.0F, false);
        left_ear_pivot = new AdvancedModelBox(this, "left_ear_pivot");
        left_ear_pivot.setRotationPoint(2.0F, -2.0F, -1.6F);
        head.addChild(left_ear_pivot);
        right_ear_pivot = new AdvancedModelBox(this, "right_ear_pivot");
        right_ear_pivot.setRotationPoint(-2.0F, -2.0F, -1.6F);
        head.addChild(right_ear_pivot);
        left_ear = new AdvancedModelBox(this, "left_ear");
        left_ear_pivot.addChild(left_ear);
        setRotationAngle(left_ear, -0.0479F, -0.2129F, 0.2233F);
        left_ear.setTextureOffset(47, 13)
            .addBox(-1.0F, -5.0F, -0.4F, 3.0F, 6.0F, 1.0F, 0.0F, false);
        right_ear = new AdvancedModelBox(this, "right_ear");
        right_ear_pivot.addChild(right_ear);
        setRotationAngle(right_ear, -0.0479F, 0.2129F, -0.2233F);
        right_ear.setTextureOffset(47, 13)
            .addBox(-2.0F, -5.0F, -0.4F, 3.0F, 6.0F, 1.0F, 0.0F, true);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, -2.0F, 7.0F);
        body.addChild(tail);
        tail.setTextureOffset(31, 26)
            .addBox(-2.0F, -1.0F, -1.0F, 4.0F, 14.0F, 4.0F, 0.0F, false);
        left_arm = new AdvancedModelBox(this, "left_arm");
        left_arm.setRotationPoint(1.8F, 5.0F, -8.0F);
        body.addChild(left_arm);
        left_arm.setTextureOffset(0, 0)
            .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 13.0F, 2.0F, 0.0F, false);
        right_arm = new AdvancedModelBox(this, "right_arm");
        right_arm.setRotationPoint(-1.8F, 5.0F, -8.0F);
        body.addChild(right_arm);
        right_arm.setTextureOffset(0, 0)
            .addBox(-1.0F, -1.0F, -1.0F, 2.0F, 13.0F, 2.0F, 0.0F, true);
        left_leg = new AdvancedModelBox(this, "left_leg");
        left_leg.setRotationPoint(2.0F, 3.0F, 5.0F);
        body.addChild(left_leg);
        left_leg.setTextureOffset(23, 42)
            .addBox(-0.8F, -2.0F, -0.9F, 2.0F, 16.0F, 3.0F, 0.0F, false);
        right_leg = new AdvancedModelBox(this, "right_leg");
        right_leg.setRotationPoint(-2.0F, 3.0F, 5.0F);
        body.addChild(right_leg);
        right_leg.setTextureOffset(23, 42)
            .addBox(-1.2F, -2.0F, -0.9F, 2.0F, 16.0F, 3.0F, 0.0F, true);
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
            head_pivot,
            head,
            neck,
            tail,
            left_ear,
            right_ear,
            left_arm,
            right_arm,
            left_leg,
            right_leg,
            right_ear_pivot,
            left_ear_pivot);
    }

    @Override
    public void setupAnim(EntityManedWolf entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float walkSpeed = 0.5F;
        float walkDegree = 0.8F;
        float idleSpeed = 0.1F;
        float idleDegree = 0.2F;
        float shakeSpeed = 0.9F;
        float shakeDegree = 0.4F;
        float partialTick = ageInTicks - entity.ticksExisted;
        float runProgress = 10.0F * Math.min(limbSwingAmount, 0.5F);
        float danceProgress = entity.prevDanceProgress
            + (entity.danceProgress - entity.prevDanceProgress) * partialTick;
        float shakeProgress = entity.prevShakeProgress
            + (entity.shakeProgress - entity.prevShakeProgress) * partialTick;
        float earPitch = entity.prevEarPitch + (entity.earPitch - entity.prevEarPitch) * partialTick;
        float earYaw = entity.prevEarYaw + (entity.earYaw - entity.prevEarYaw) * partialTick;
        left_ear_pivot.rotateAngleX += earPitch * ((float) Math.PI / 180F);
        left_ear_pivot.rotateAngleY += earYaw * ((float) Math.PI / 180F);
        right_ear_pivot.rotateAngleX += earPitch * ((float) Math.PI / 180F);
        right_ear_pivot.rotateAngleY -= earYaw * ((float) Math.PI / 180F);
        head.rotateAngleY += ModelLookAngles.yaw(netHeadYaw) * 0.5F * ((float) Math.PI / 180F);
        progressRotationPrev(tail, runProgress, rad(35.0F), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(neck, runProgress, rad(40.0F), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, runProgress, rad(-40.0F), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(body, danceProgress, rad(-40.0F), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_arm, danceProgress, rad(20.0F), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_arm, danceProgress, rad(20.0F), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_leg, danceProgress, rad(-30.0F), 0.0F, rad(-15.0F), 5.0F);
        progressRotationPrev(right_leg, danceProgress, rad(-30.0F), 0.0F, rad(15.0F), 5.0F);
        progressRotationPrev(head, danceProgress, rad(-20.0F), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, danceProgress, rad(20.0F), rad(20.0F), 0.0F, 5.0F);
        progressPositionPrev(body, danceProgress, 0.0F, 6.0F, 0.0F, 5.0F);
        progressPositionPrev(left_arm, danceProgress, 0.0F, -2.0F, 1.0F, 5.0F);
        progressPositionPrev(right_arm, danceProgress, 0.0F, -2.0F, 1.0F, 5.0F);
        progressRotationPrev(neck, shakeProgress, rad(30.0F), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(head, shakeProgress, rad(-30.0F), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(tail, shakeProgress, rad(20.0F), 0.0F, 0.0F, 5.0F);
        swing(body, 0.25F, 0.5F, false, 0.0F, 0.0F, ageInTicks, danceProgress * 0.2F);
        walk(body, 0.5F, 0.3F, false, 0.0F, 0.0F, ageInTicks, danceProgress * 0.2F);
        walk(left_leg, 0.5F, -0.3F, false, 0.0F, 0.0F, ageInTicks, danceProgress * 0.2F);
        walk(right_leg, 0.5F, -0.3F, false, 0.0F, 0.0F, ageInTicks, danceProgress * 0.2F);
        walk(left_arm, 0.5F, -0.6F, false, 0.0F, 0.0F, ageInTicks, danceProgress * 0.2F);
        walk(right_arm, 0.5F, -0.6F, false, 0.0F, 0.0F, ageInTicks, danceProgress * 0.2F);
        walk(neck, 0.5F, 0.3F, false, 0.0F, 0.0F, ageInTicks, danceProgress * 0.2F);
        flap(neck, 0.25F, 0.9F, false, 0.0F, 0.0F, ageInTicks, danceProgress * 0.2F);
        swing(head, 0.25F, 0.9F, true, 0.0F, 0.0F, ageInTicks, danceProgress * 0.2F);
        flap(tail, 0.25F, 0.9F, true, 1.0F, 0.0F, ageInTicks, danceProgress * 0.2F);
        float f1 = 0.2F * danceProgress * (float) (-Math.abs(Math.sin(ageInTicks * 0.5F * 0.5F) * 8.0D));
        float f2 = 0.2F * danceProgress * 6.0F * MathHelper.cos(ageInTicks * 0.5F) * 0.3F * danceProgress * 0.2F;
        body.rotationPointY += f1;
        body.rotationPointZ -= f2;
        right_leg.rotationPointY += 0.25F * f2;
        left_leg.rotationPointY += 0.25F * f2;
        right_leg.rotateAngleX -= (float) Math.toRadians(f1 * 5.0F);
        left_leg.rotateAngleX -= (float) Math.toRadians(f1 * 5.0F);
        right_arm.rotationPointY += f2;
        left_arm.rotationPointY += f2;
        right_arm.rotationPointZ -= -f2 + 0.25F * f1;
        left_arm.rotationPointZ -= -f2 + 0.25F * f1;
        flap(tail, idleSpeed, idleDegree * 0.2F, false, 1.0F, 0.0F, ageInTicks, 1.0F);
        walk(head, idleSpeed, idleDegree * 0.2F, true, 2.0F, 0.0F, ageInTicks, 1.0F);
        walk(neck, idleSpeed, idleDegree * 0.2F, false, 2.0F, 0.0F, ageInTicks, 1.0F);
        walk(right_leg, walkSpeed, walkDegree * 1.1F, true, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_leg, walkSpeed, walkDegree * 1.1F, false, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        bob(body, walkSpeed, walkDegree, true, limbSwing, limbSwingAmount);
        walk(right_arm, walkSpeed, walkDegree * -1.1F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        bob(right_arm, walkSpeed, walkDegree, false, limbSwing, limbSwingAmount);
        bob(left_arm, -walkSpeed, walkDegree, false, limbSwing, limbSwingAmount);
        walk(left_arm, walkSpeed, walkDegree * -1.1F, true, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(neck, walkSpeed, walkDegree * 0.2F, false, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(head, walkSpeed, walkDegree * 0.2F, true, -1.0F, 0.0F, limbSwing, limbSwingAmount);
        if (danceProgress <= 0.0F) ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1.0F, neck, head);
        flap(body, shakeSpeed, shakeDegree, false, 0.0F, 0.0F, ageInTicks, shakeProgress * 0.2F);
        flap(neck, shakeSpeed, shakeDegree, false, 1.0F, 0.0F, ageInTicks, shakeProgress * 0.2F);
        flap(head, shakeSpeed, shakeDegree, true, 2.0F, 0.0F, ageInTicks, shakeProgress * 0.2F);
        flap(tail, shakeSpeed, shakeDegree, true, 2.0F, 0.0F, ageInTicks, shakeProgress * 0.2F);
        swing(body, shakeSpeed, shakeDegree * 0.5F, false, 1.0F, 0.0F, ageInTicks, shakeProgress * 0.2F);
        flap(left_leg, shakeSpeed, shakeDegree, true, 0.0F, 0.0F, ageInTicks, shakeProgress * 0.2F);
        flap(right_leg, shakeSpeed, shakeDegree, true, 0.0F, 0.0F, ageInTicks, shakeProgress * 0.2F);
        flap(left_arm, shakeSpeed, shakeDegree, true, 0.0F, 0.0F, ageInTicks, shakeProgress * 0.2F);
        flap(right_arm, shakeSpeed, shakeDegree, true, 0.0F, 0.0F, ageInTicks, shakeProgress * 0.2F);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityManedWolf) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                float feet = 0.8F;
                head.setScale(1.35F, 1.35F, 1.35F);
                head.setShouldScaleChildren(true);
                left_arm.setScale(1.0F, feet, 1.0F);
                right_arm.setScale(1.0F, feet, 1.0F);
                left_leg.setScale(1.0F, feet, 1.0F);
                right_leg.setScale(1.0F, feet, 1.0F);
                GL11.glScalef(0.65F, 0.65F, 0.65F);
                GL11.glTranslatef(0.0F, 1.0F, 0.125F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
            head.setScale(1.0F, 1.0F, 1.0F);
            left_arm.setScale(1.0F, 1.0F, 1.0F);
            right_arm.setScale(1.0F, 1.0F, 1.0F);
            left_leg.setScale(1.0F, 1.0F, 1.0F);
            right_leg.setScale(1.0F, 1.0F, 1.0F);
        }
    }

    private static float rad(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    private static void setRotationAngle(AdvancedModelBox box, float x, float y, float z) {
        box.rotateAngleX = x;
        box.rotateAngleY = y;
        box.rotateAngleZ = z;
    }
}
