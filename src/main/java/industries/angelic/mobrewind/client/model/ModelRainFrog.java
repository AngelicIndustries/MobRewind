/* Derived from Alex's Mobs. Copyright (c) AlexModGuy and contributors. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.mobrewind.client.model;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

import org.lwjgl.opengl.GL11;

import com.github.alexthe666.citadel.client.model.AdvancedEntityModel;
import com.github.alexthe666.citadel.client.model.AdvancedModelBox;
import com.github.alexthe666.citadel.client.model.basic.BasicModelPart;
import com.google.common.collect.ImmutableList;

import industries.angelic.mobrewind.common.entity.EntityRainFrog;

/** Alex's Mobs' rain frog model: it hops, digs itself in, puffs up, blinks, snaps its tongue and dances. */
public class ModelRainFrog extends AdvancedEntityModel<EntityRainFrog> {

    private final AdvancedModelBox root;
    private final AdvancedModelBox body;
    private final AdvancedModelBox tongue;
    private final AdvancedModelBox left_arm;
    private final AdvancedModelBox right_arm;
    private final AdvancedModelBox left_leg;
    private final AdvancedModelBox right_leg;
    private final AdvancedModelBox left_eye;
    private final AdvancedModelBox right_eye;

    public ModelRainFrog() {
        texWidth = 64;
        texHeight = 64;
        root = new AdvancedModelBox(this, "root");
        root.setRotationPoint(0.0F, 24.0F, 0.0F);
        body = new AdvancedModelBox(this, "body");
        body.setRotationPoint(0.0F, -3.0F, -0.5F);
        root.addChild(body);
        body.setTextureOffset(0, 0)
            .addBox(-3.5F, -3.0F, -4.5F, 7.0F, 5.0F, 9.0F, 0.0F, false);
        tongue = new AdvancedModelBox(this, "tongue");
        tongue.setRotationPoint(0.0F, -1.0F, -4.5F);
        body.addChild(tongue);
        tongue.setTextureOffset(0, 0)
            .addBox(-1.0F, 0.0F, -2.0F, 2.0F, 0.0F, 2.0F, 0.0F, false);
        left_arm = new AdvancedModelBox(this, "left_arm");
        left_arm.setRotationPoint(3.5F, 0.0F, -3.0F);
        body.addChild(left_arm);
        left_arm.setTextureOffset(0, 15)
            .addBox(-3.0F, -0.01F, -2.0F, 4.0F, 3.0F, 4.0F, 0.0F, false);
        right_arm = new AdvancedModelBox(this, "right_arm");
        right_arm.setRotationPoint(-3.5F, 0.0F, -3.0F);
        body.addChild(right_arm);
        right_arm.setTextureOffset(0, 15)
            .addBox(-1.0F, -0.01F, -2.0F, 4.0F, 3.0F, 4.0F, 0.0F, true);
        left_leg = new AdvancedModelBox(this, "left_leg");
        left_leg.setRotationPoint(2.5F, 1.25F, 2.25F);
        body.addChild(left_leg);
        left_leg.setTextureOffset(15, 21)
            .addBox(-0.5F, -1.25F, -0.25F, 2.0F, 3.0F, 2.0F, 0.0F, false);
        left_leg.setTextureOffset(17, 15)
            .addBox(-0.5F, 1.749F, -2.25F, 4.0F, 0.0F, 4.0F, 0.0F, false);
        right_leg = new AdvancedModelBox(this, "right_leg");
        right_leg.setRotationPoint(-2.5F, 1.25F, 2.25F);
        body.addChild(right_leg);
        right_leg.setTextureOffset(15, 21)
            .addBox(-1.5F, -1.25F, -0.25F, 2.0F, 3.0F, 2.0F, 0.0F, true);
        right_leg.setTextureOffset(17, 15)
            .addBox(-3.5F, 1.749F, -2.25F, 4.0F, 0.0F, 4.0F, 0.0F, true);
        left_eye = new AdvancedModelBox(this, "left_eye");
        left_eye.setRotationPoint(1.5F, -3.0F, -2.5F);
        body.addChild(left_eye);
        left_eye.setTextureOffset(0, 23)
            .addBox(-1.0F, -1.0F, -2.0F, 2.0F, 1.0F, 3.0F, 0.0F, false);
        right_eye = new AdvancedModelBox(this, "right_eye");
        right_eye.setRotationPoint(-1.5F, -3.0F, -2.5F);
        body.addChild(right_eye);
        right_eye.setTextureOffset(0, 23)
            .addBox(-1.0F, -1.0F, -2.0F, 2.0F, 1.0F, 3.0F, 0.0F, true);
        updateDefaultPose();
    }

    @Override
    public Iterable<BasicModelPart> parts() {
        return ImmutableList.of(root);
    }

    @Override
    public Iterable<AdvancedModelBox> getAllParts() {
        return ImmutableList.of(root, body, right_eye, left_eye, right_arm, left_arm, right_leg, left_leg, tongue);
    }

    @Override
    public void setupAnim(EntityRainFrog entity, float limbSwing, float limbSwingAmount, float ageInTicks,
        float netHeadYaw, float headPitch) {
        resetToDefaultPose();
        float walkSpeed = isChild ? 1.0F : 2.3F;
        float walkDegree = 1.0F;
        float digSpeed = 0.8F;
        float digDegree = 0.5F;
        float danceSpeed = 0.8F;
        float danceDegree = 0.5F;
        float partialTick = ageInTicks - (float) entity.ticksExisted;
        float burrowProgress = entity.prevBurrowProgress
            + (entity.burrowProgress - entity.prevBurrowProgress) * partialTick;
        float danceProgress = entity.prevDanceProgress
            + (entity.danceProgress - entity.prevDanceProgress) * partialTick;
        float attackProgress = entity.prevAttackProgress
            + (entity.attackProgress - entity.prevAttackProgress) * partialTick;
        float stanceProgress = entity.prevStanceProgress
            + (entity.stanceProgress - entity.prevStanceProgress) * partialTick;
        float blinkAmount = Math.max(0.0F, ((float) Math.sin((ageInTicks * 0.1F)) - 0.5F) * 2.0F)
            * (5.0F - stanceProgress)
            * 0.2F;
        float digAmount = MathHelper.clamp_float((float) Math.sin(burrowProgress * Math.PI / 5.0), 0.0F, 1.0F);
        progressPositionPrev(right_eye, blinkAmount, 0.0F, 0.9F, 0.1F, 1.0F);
        progressPositionPrev(left_eye, blinkAmount, 0.0F, 0.9F, 0.1F, 1.0F);
        progressPositionPrev(body, danceProgress, 0.0F, -2.0F, 0.0F, 5.0F);
        progressPositionPrev(right_leg, danceProgress, 0.0F, 0.7F, 0.0F, 5.0F);
        progressPositionPrev(left_leg, danceProgress, 0.0F, 0.7F, 0.0F, 5.0F);
        progressPositionPrev(body, burrowProgress, 0.0F, 5.0F, 0.0F, 5.0F);
        progressPositionPrev(tongue, 5.0F - attackProgress, 0.0F, 0.0F, 3.0F, 5.0F);
        progressPositionPrev(body, attackProgress, 0.0F, 0.0F, -2.0F, 5.0F);
        progressRotationPrev(body, attackProgress, rad(-10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_leg, attackProgress, rad(10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_leg, attackProgress, rad(10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(left_arm, attackProgress, rad(10.0), 0.0F, 0.0F, 5.0F);
        progressRotationPrev(right_arm, attackProgress, rad(10.0), 0.0F, 0.0F, 5.0F);
        progressPositionPrev(left_leg, attackProgress, 0.0F, -1.0F, 0.0F, 5.0F);
        progressPositionPrev(right_leg, attackProgress, 0.0F, -1.0F, 0.0F, 5.0F);
        progressPositionPrev(body, stanceProgress, 0.0F, -2.0F, 0.0F, 5.0F);
        progressPositionPrev(left_leg, stanceProgress, 0.0F, 2.0F, 0.0F, 5.0F);
        progressPositionPrev(right_leg, stanceProgress, 0.0F, 2.0F, 0.0F, 5.0F);
        progressPositionPrev(left_arm, stanceProgress, 0.0F, 2.0F, 0.0F, 5.0F);
        progressPositionPrev(right_arm, stanceProgress, 0.0F, 2.0F, 0.0F, 5.0F);
        progressPositionPrev(left_eye, stanceProgress, 0.0F, -1.0F, 0.0F, 5.0F);
        progressPositionPrev(right_eye, stanceProgress, 0.0F, -1.0F, 0.0F, 5.0F);
        body.setScale(1.0F + stanceProgress * 0.025F, 1.0F + stanceProgress * 0.075F, 1.0F + stanceProgress * 0.025F);
        swing(body, digSpeed, digDegree * 0.5F, false, 3.0F, 0.0F, ageInTicks, digAmount);
        walk(right_arm, digSpeed, digDegree, false, -1.5F, -0.2F, ageInTicks, digAmount);
        walk(left_arm, digSpeed, digDegree, false, -1.5F, -0.2F, ageInTicks, digAmount);
        walk(right_leg, digSpeed, digDegree, false, -1.5F, 0.2F, ageInTicks, digAmount);
        walk(left_leg, digSpeed, digDegree, false, -1.5F, 0.2F, ageInTicks, digAmount);
        flap(body, walkSpeed, walkDegree * 0.35F, false, 0.0F, 0.0F, limbSwing, limbSwingAmount);
        swing(body, walkSpeed, walkDegree * 0.35F, false, 1.0F, 0.0F, limbSwing, limbSwingAmount);
        walk(left_arm, walkSpeed, walkDegree * 1.2F, false, -2.5F, -0.2F, limbSwing, limbSwingAmount);
        walk(right_arm, walkSpeed, walkDegree * 1.2F, true, -2.5F, 0.2F, limbSwing, limbSwingAmount);
        walk(right_leg, walkSpeed, walkDegree, false, -2.5F, 0.3F, limbSwing, limbSwingAmount);
        walk(left_leg, walkSpeed, walkDegree, true, -2.5F, -0.3F, limbSwing, limbSwingAmount);
        float leftLegS = (float) (Math.sin((limbSwing * walkSpeed) - 2.5) * limbSwingAmount * walkDegree
            - (limbSwingAmount * walkDegree));
        float rightLegS = (float) (Math.sin(-((limbSwing * walkSpeed)) + 2.5) * limbSwingAmount * walkDegree
            - (limbSwingAmount * walkDegree));
        left_leg.rotationPointY += 1.5F * leftLegS;
        right_leg.rotationPointY += 1.5F * rightLegS;
        left_leg.rotationPointZ -= 2.0F * leftLegS;
        right_leg.rotationPointZ -= 2.0F * rightLegS;
        right_arm.rotationPointY += 1.5F * leftLegS;
        left_arm.rotationPointY += 1.5F * rightLegS;
        right_arm.rotationPointZ += 1.0F * leftLegS;
        left_arm.rotationPointZ += 1.0F * rightLegS;
        swing(body, danceSpeed, danceDegree * 0.5F, false, 1.0F, 0.0F, ageInTicks, danceProgress * 0.2F);
        walk(body, danceSpeed, danceDegree * 0.5F, false, 3.0F, -0.4F, ageInTicks, danceProgress * 0.2F);
        flap(right_arm, danceSpeed, danceDegree, false, 0.0F, 0.3F, ageInTicks, danceProgress * 0.2F);
        flap(left_arm, danceSpeed, danceDegree, true, 0.0F, 0.3F, ageInTicks, danceProgress * 0.2F);
        left_leg.rotateAngleX -= 1.0F * body.rotateAngleX;
        left_leg.rotateAngleY -= 1.0F * body.rotateAngleY;
        left_leg.rotateAngleZ -= 1.0F * body.rotateAngleZ;
        right_leg.rotateAngleX -= 1.0F * body.rotateAngleX;
        right_leg.rotateAngleY -= 1.0F * body.rotateAngleY;
        right_leg.rotateAngleZ -= 1.0F * body.rotateAngleZ;
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbAmount, float age, float yaw, float pitch,
        float scale) {
        setupAnim((EntityRainFrog) entity, limbSwing, limbAmount, age, yaw, pitch);
        GL11.glPushMatrix();
        try {
            if (isChild) {
                right_eye.setScale(1.25F, 1.25F, 1.25F);
                left_eye.setScale(1.25F, 1.25F, 1.25F);
                right_eye.setShouldScaleChildren(true);
                left_eye.setShouldScaleChildren(true);
                GL11.glScalef(0.5F, 0.5F, 0.5F);
                GL11.glTranslatef(0.0F, 1.5F, 0.125F);
            }
            root.render(scale);
        } finally {
            GL11.glPopMatrix();
            right_eye.setScale(1.0F, 1.0F, 1.0F);
            left_eye.setScale(1.0F, 1.0F, 1.0F);
        }
    }

    private static float rad(double degrees) {
        return (float) Math.toRadians(degrees);
    }
}
