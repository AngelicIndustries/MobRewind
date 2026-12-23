/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityBlueJay;

/** Alex's Mobs' blue jay model: it hops, flies with its wings beating, raises its crest and pecks. */
public class ModelBlueJay extends AdvancedEntityModel<EntityBlueJay> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox leftLeg;
    private final AdvancedModelBox rightLeg;
    private final AdvancedModelBox tail;
    private final AdvancedModelBox leftWing;
    private final AdvancedModelBox rightWing;
    private final AdvancedModelBox head;
    private final AdvancedModelBox crest;

    public ModelBlueJay() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -3.2F, 0.0F);
        root.addChild(body);
        setRotateAngle(body, -0.1309F, 0.0F, 0.0F);
        body.setTextureOffset(0, 0)
            .addBox(-2.0F, -4.0F, -4.0F, 4.0F, 4.0F, 7.0F, 0.0F, false);
        leftLeg = new AdvancedModelBox(this, "leftLeg");
        leftLeg.setRotationPoint(1.5F, 0.0F, 1.0F);
        body.addChild(leftLeg);
        setRotateAngle(leftLeg, 0.1309F, 0.0F, 0.0F);
        leftLeg.setTextureOffset(26, 10)
            .addBox(-1.5F, 0.0F, -2.0F, 3.0F, 3.0F, 2.0F, 0.0F, false);
        rightLeg = new AdvancedModelBox(this, "rightLeg");
        rightLeg.setRotationPoint(-1.5F, 0.0F, 1.0F);
        body.addChild(rightLeg);
        setRotateAngle(rightLeg, 0.1309F, 0.0F, 0.0F);
        rightLeg.setTextureOffset(26, 10)
            .addBox(-1.5F, 0.0F, -2.0F, 3.0F, 3.0F, 2.0F, 0.0F, true);
        tail = new AdvancedModelBox(this, "tail");
        tail.setRotationPoint(0.0F, -3.0F, 3.0F);
        body.addChild(tail);
        tail.setTextureOffset(0, 22)
            .addBox(-1.5F, 0.0F, 0.0F, 3.0F, 1.0F, 7.0F, 0.0F, false);
        leftWing = new AdvancedModelBox(this, "leftWing");
        leftWing.setRotationPoint(2.0F, -3.0F, -2.0F);
        body.addChild(leftWing);
        leftWing.setTextureOffset(15, 14)
            .addBox(0.0F, -1.0F, -1.0F, 1.0F, 3.0F, 8.0F, 0.0F, false);
        rightWing = new AdvancedModelBox(this, "rightWing");
        rightWing.setRotationPoint(-2.0F, -3.0F, -2.0F);
        body.addChild(rightWing);
        rightWing.setTextureOffset(15, 14)
            .addBox(-1.0F, -1.0F, -1.0F, 1.0F, 3.0F, 8.0F, 0.0F, true);
        head = new AdvancedModelBox(this, "head");
        head.setRotationPoint(0.0F, -3.0F, -4.0F);
        body.addChild(head);
        setRotateAngle(head, 0.2182F, 0.0F, 0.0F);
        head.setTextureOffset(23, 0)
            .addBox(-2.5F, -3.0F, -3.0F, 5.0F, 4.0F, 5.0F, 0.0F, false);
        head.setTextureOffset(26, 16)
            .addBox(-1.0F, -1.0F, -6.0F, 2.0F, 2.0F, 3.0F, 0.0F, false);
        crest = new AdvancedModelBox(this, "crest");
        crest.setRotationPoint(0.0F, -2.0F, -1.0F);
        head.addChild(crest);
        setRotateAngle(crest, 0.3491F, 0.0F, 0.0F);
        crest.setTextureOffset(0, 12)
            .addBox(-2.5F, -1.0F, 0.0F, 5.0F, 3.0F, 6.0F, -0.01F, false);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, crest, head, tail, leftLeg, rightLeg, leftWing, rightWing);
    }

    @Override
    public void setupAnim(EntityBlueJay entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float flapSpeed = 0.6F;
        float flapDegree = 0.2F;
        float walkSpeed = 0.95F;
        float walkDegree = 0.6F;
        float idleSpeed = 0.1F;
        float idleDegree = 0.1F;
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float flyProgress = entity.prevFlyProgress + (entity.flyProgress - entity.prevFlyProgress) * partialTick;
        float flapAmount = flyProgress * 0.2F
            * (entity.prevFlapAmount + (entity.flapAmount - entity.prevFlapAmount) * partialTick);
        float crestAmount = entity.prevCrestAmount + (entity.crestAmount - entity.prevCrestAmount) * partialTick;
        float biteProgress = entity.prevAttackProgress
            + (entity.attackProgress - entity.prevAttackProgress) * partialTick;
        float birdPitch = entity.prevBirdPitch + (entity.birdPitch - entity.prevBirdPitch) * partialTick;
        progressRotationPrev(rightWing, flyProgress, rad(-20.0), 0.0F, rad(20.0), 5.0F);
        progressRotationPrev(leftWing, flyProgress, rad(-20.0), 0.0F, rad(-20.0), 5.0F);
        progressRotationPrev(body, flyProgress, rad(10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(leftLeg, flyProgress, rad(40.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(rightLeg, flyProgress, rad(40.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(head, flyProgress, 0.0F, 1.0F, -1.0F, 5.0F);
        progressPositionPrev(body, flyProgress, 0.0F, 1.0F, 0.0F, 5.0F);
        progressPositionPrev(rightWing, flyProgress, 0.0F, 1.0F, 1.0F, 5.0F);
        progressPositionPrev(leftWing, flyProgress, 0.0F, 1.0F, 1.0F, 5.0F);
        progressPositionPrev(rightLeg, flyProgress, 0.0F, -2.0F, 0.0F, 5.0F);
        progressPositionPrev(leftLeg, flyProgress, 0.0F, -2.0F, 0.0F, 5.0F);
        progressRotationPrev(rightWing, flapAmount, rad(-70.0), 0.0F, rad(70.0), 1.0F);
        progressRotationPrev(leftWing, flapAmount, rad(-70.0), 0.0F, rad(-70.0), 1.0F);
        progressRotationPrev(crest, crestAmount, rad(20.0), 0.0F, 0.0F, 1.0F);
        progressRotationPrev(head, biteProgress, rad(60.0), 0.0F, 0.0F, 5.0F);
        leftWing.setScale(1.0F + flyProgress * 0.1F, 1.0F + flyProgress * 0.1F, 1.0F + flyProgress * 0.1F);
        rightWing.setScale(1.0F + flyProgress * 0.1F, 1.0F + flyProgress * 0.1F, 1.0F + flyProgress * 0.1F);
        flap(leftWing, flapSpeed, flapDegree * 5.0F, true, -1.0F, 0.0F, ageInTicks, flapAmount);
        flap(rightWing, flapSpeed, flapDegree * 5.0F, false, -1.0F, 0.0F, ageInTicks, flapAmount);
        swing(leftWing, flapSpeed, flapDegree * 2.0F, false, 0.0F, 0.0F, ageInTicks, flapAmount);
        swing(rightWing, flapSpeed, flapDegree * 2.0F, false, 0.0F, 0.0F, ageInTicks, flapAmount);
        walk(leftWing, flapSpeed, flapDegree * 2.0F, false, 1.0F, 0.0F, ageInTicks, flapAmount);
        walk(rightWing, flapSpeed, flapDegree * 2.0F, false, 1.0F, 0.0F, ageInTicks, flapAmount);
        walk(tail, flapSpeed, flapDegree * 0.3F, false, -3.0F, -0.1F, ageInTicks, flapAmount);
        bob(body, flapSpeed, flapDegree * 10.0F, false, ageInTicks, flapAmount);
        bob(head, flapSpeed, flapDegree * -6.0F, false, ageInTicks, flapAmount);
        if (flyProgress <= 0.0F) {
            bob(body, walkSpeed * 1.0F, walkDegree * 1.3F, true, limbSwing, limbSwingAmount);
            walk(rightLeg, walkSpeed, walkDegree * 1.85F, false, 0.0F, 0.2F, limbSwing, limbSwingAmount);
            walk(leftLeg, walkSpeed, walkDegree * 1.85F, true, 0.0F, 0.2F, limbSwing, limbSwingAmount);
            walk(head, walkSpeed, walkDegree * 0.2F, false, 2.0F, -0.01F, limbSwing, limbSwingAmount);
            walk(tail, walkSpeed, walkDegree * 0.5F, false, 1.0F, 0.0F, limbSwing, limbSwingAmount);
        }

        walk(tail, idleSpeed, idleDegree, false, 1.0F, 0.0F, ageInTicks, 1.0F);
        walk(crest, idleSpeed, idleDegree, false, 2.0F, 0.0F, ageInTicks, 1.0F);
        bob(head, idleSpeed, idleDegree * 1.5F, true, ageInTicks, 1.0F);
        ModelLookAngles.faceTarget(this, netHeadYaw, headPitch, 1.3F, head);
        body.rotateAngleX += birdPitch * flyProgress * 0.2F * ((float) Math.PI / 180F);
        if (entity.getFeedTime() > 0) {
            flap(head, 0.4F, 0.4F, false, 1.0F, 0.0F, ageInTicks, 1.0F);
        }

        if (entity.getSingTime() > 0) {
            flap(head, 0.4F, 0.4F, false, 1.0F, 0.0F, ageInTicks, 1.0F);
            walk(crest, 0.4F, 0.3F, false, 1.0F, 0.1F, ageInTicks, 1.0F);
            swing(head, 0.4F, 0.4F, false, 2.0F, 0.0F, ageInTicks, 1.0F);
            head.rotationPointZ += (float) Math.sin(ageInTicks * -0.4 - 1.0);
        }
        if (flyProgress > 0) WingClearance.apply(entity, ageInTicks, .9F, leftWing, rightWing);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityBlueJay) entity, limbSwing, limbAmount, age, yaw, pitch);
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
